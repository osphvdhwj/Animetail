package eu.kanade.tachiyomi.data.track.bangumi

import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.data.track.bangumi.dto.BGMOAuth
import eu.kanade.tachiyomi.network.parseAs
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.Response

internal class BangumiOAuthState(
    initialAuth: BGMOAuth?,
    private val persist: (BGMOAuth?) -> Unit,
) {
    private val lock = Any()
    private var oauth: BGMOAuth? = initialAuth

    fun currentOrRefresh(refresh: (BGMOAuth) -> BGMOAuth): BGMOAuth = synchronized(lock) {
        val current = oauth
            ?: throw java.io.IOException("Not authenticated with Bangumi")

        if (!current.isExpired()) {
            return@synchronized current
        }

        updateAuth(refresh(current))
        oauth ?: throw java.io.IOException("Bangumi refreshed token was not saved")
    }

    fun setAuth(auth: BGMOAuth?) {
        synchronized(lock) {
            updateAuth(auth)
        }
    }

    private fun updateAuth(auth: BGMOAuth?) {
        val updatedAuth = auth?.copy(createdAt = System.currentTimeMillis() / 1000)
        oauth = updatedAuth
        persist(updatedAuth)
    }
}

class BangumiInterceptor(
    private val bangumi: Bangumi,
    private val json: Json,
) : Interceptor {

    /**
     * OAuth object used for authenticated requests. Refresh and replacement are serialized so
     * concurrent requests cannot exchange the same rotating refresh token more than once.
     */
    private val authState = BangumiOAuthState(bangumi.restoreToken(), bangumi::saveToken)

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        val currAuth = authState.currentOrRefresh { expiredAuth ->
            val refreshToken = expiredAuth.refreshToken.orEmpty()
                .takeIf { it.isNotBlank() }
                ?: throw java.io.IOException("Bangumi refresh token is unavailable")

            chain.proceed(BangumiApi.refreshTokenRequest(refreshToken)).use { response ->
                if (!response.isSuccessful) {
                    throw java.io.IOException("Bangumi token refresh failed: HTTP ${response.code}")
                }

                try {
                    json.decodeFromString<BGMOAuth>(response.body.string())
                } catch (e: Exception) {
                    throw java.io.IOException("Bangumi returned an invalid refreshed token", e)
                }
            }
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
        authState.setAuth(oauth)
    }
}
