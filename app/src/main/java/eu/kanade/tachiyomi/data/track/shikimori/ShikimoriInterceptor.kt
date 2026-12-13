package eu.kanade.tachiyomi.data.track.shikimori

import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.data.track.shikimori.dto.SMOAuth
import eu.kanade.tachiyomi.data.track.shikimori.dto.isExpired
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.Response
import uy.kohesive.injekt.injectLazy

class ShikimoriInterceptor(private val shikimori: Shikimori) : Interceptor {

    private val json: Json by injectLazy()

    /**
     * OAuth object used for authenticated requests.
     */
    private var oauth: SMOAuth? = shikimori.restoreToken()

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        var currentAuth = oauth ?: throw java.io.IOException("Not authenticated with Shikimori")

        if (currentAuth.isExpired()) {
            val refreshToken = currentAuth.refreshToken
                ?: throw java.io.IOException("Shikimori refresh token is unavailable")

            val refreshedAuth = chain.proceed(ShikimoriApi.refreshTokenRequest(refreshToken)).use { response ->
                if (!response.isSuccessful) {
                    throw java.io.IOException("Shikimori token refresh failed: HTTP ${response.code}")
                }

                val body = response.body.string()
                try {
                    json.decodeFromString<SMOAuth>(body)
                } catch (e: Exception) {
                    throw java.io.IOException("Shikimori returned an invalid refreshed token", e)
                }
            }

            newAuth(refreshedAuth)
            currentAuth = refreshedAuth
        }

        val authRequest = originalRequest.newBuilder()
            .header("Authorization", "Bearer ${currentAuth.accessToken}")
            .header("User-Agent", "Animetail v${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})")
            .build()

        return chain.proceed(authRequest)
    }

    fun newAuth(oauth: SMOAuth?) {
        this.oauth = oauth
        shikimori.saveToken(oauth)
    }
}
