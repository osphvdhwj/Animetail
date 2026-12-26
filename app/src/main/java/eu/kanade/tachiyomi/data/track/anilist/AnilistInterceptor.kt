package eu.kanade.tachiyomi.data.track.anilist

import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.data.track.anilist.dto.ALOAuth
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class AnilistInterceptor(val anilist: Anilist, private var token: String?) : Interceptor {

    /**
     * OAuth object used for authenticated requests.
     */
    private var oauth: ALOAuth? = null

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        val currentOAuth = synchronized(this) {
            if (token.isNullOrEmpty()) {
                throw IOException("Not authenticated with Anilist")
            }
            oauth ?: anilist.loadOAuth()?.also { oauth = it }
        } ?: throw IOException("No authentication token")

        // AniList access tokens cannot be refreshed here. Keep the saved OAuth
        // credentials so a temporary expiry or API issue does not erase the account.
        if (currentOAuth.isExpired()) {
            throw IOException("AniList access token expired; reauthorization is required")
        }

        // Add the authorization header to the original request.
        val authRequest = originalRequest.newBuilder()
            .addHeader("Authorization", "Bearer ${currentOAuth.accessToken}")
            .header("User-Agent", "Animetail v${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})")
            .build()

        return chain.proceed(authRequest)
    }

    /**
     * Called when the user authenticates with Anilist for the first time. Sets the refresh token
     * and the oauth object.
     */
    fun setAuth(oauth: ALOAuth?) {
        synchronized(this) {
            token = oauth?.accessToken
            this.oauth = oauth
            anilist.saveOAuth(oauth)
        }
    }
}
