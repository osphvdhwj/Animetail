package eu.kanade.tachiyomi.data.track.bangumi

import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.data.track.bangumi.dto.BGMOAuth
import eu.kanade.tachiyomi.data.track.bangumi.dto.isExpired
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.Response
import uy.kohesive.injekt.injectLazy

class BangumiInterceptor(private val bangumi: Bangumi) : Interceptor {

    private val json: Json by injectLazy()

    /**
     * OAuth object used for authenticated requests.
     */
    private var oauth: BGMOAuth? = bangumi.restoreToken()

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        var currAuth: BGMOAuth = oauth
            ?: throw java.io.IOException("Not authenticated with Bangumi")

        if (currAuth.isExpired()) {
            val refreshToken = currAuth.refreshToken
                .takeIf { it.isNotBlank() }
                ?: throw java.io.IOException("Bangumi refresh token is unavailable")

            val refreshedAuth = chain.proceed(BangumiApi.refreshTokenRequest(refreshToken)).use { response ->
                if (!response.isSuccessful) {
                    throw java.io.IOException("Bangumi token refresh failed: HTTP ${response.code}")
                }

                try {
                    json.decodeFromString<BGMOAuth>(response.body.string())
                } catch (e: Exception) {
                    throw java.io.IOException("Bangumi returned an invalid refreshed token", e)
                }
            }

            newAuth(refreshedAuth)
            currAuth = oauth
                ?: throw java.io.IOException("Bangumi refreshed token was not saved")
        }

        return originalRequest.newBuilder()
            .header(
                "User-Agent",
                "Animetailapp/Animetail/v${BuildConfig.VERSION_NAME} (Android) (https://github.com/Animetailapp/Animetail)",
            )
            .header("Authorization", "Bearer ${currAuth.accessToken}")
            .build()
            .let(chain::proceed)
    }

    fun newAuth(oauth: BGMOAuth?) {
        this.oauth = if (oauth == null) {
            null
        } else {
            BGMOAuth(
                oauth.accessToken,
                oauth.tokenType,
                System.currentTimeMillis() / 1000,
                oauth.expiresIn,
                oauth.refreshToken,
                oauth.userId ?: this.oauth?.userId,
            )
        }

        bangumi.saveToken(oauth)
    }
}
