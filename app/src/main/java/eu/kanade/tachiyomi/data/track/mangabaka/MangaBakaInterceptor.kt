package eu.kanade.tachiyomi.data.track.mangabaka

import eu.kanade.tachiyomi.data.track.mangabaka.dto.MangaBakaOAuth
import eu.kanade.tachiyomi.network.parseAs
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import uy.kohesive.injekt.injectLazy

class MangaBakaInterceptor(
    private val mangaBaka: MangaBaka,
    private val json: Json,
) : Interceptor {

    @Volatile
    private var oauth: MangaBakaOAuth? = mangaBaka.restoreToken()

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        var currentAuth = oauth ?: throw IOException("Not authenticated with MangaBaka")

        if (currentAuth.isExpired()) {
            currentAuth = synchronized(this) {
                val latest = oauth ?: throw IOException("Not authenticated with MangaBaka")
                if (!latest.isExpired()) return@synchronized latest

                // A failed refresh may be transient (offline/server error). Preserve the
                // stored refresh token and fail this request so the sync can retry.
                chain.proceed(MangaBakaApi.refreshTokenRequest(latest.refreshToken)).use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("MangaBaka: Token refresh failed; retry when online")
                    }
                    json.decodeFromString<MangaBakaOAuth>(response.body.string()).also(::setAuth)
                }
            }
        }

        return originalRequest.newBuilder()
            .addHeader("Authorization", "Bearer ${currentAuth.accessToken}")
            .build()
            .let(chain::proceed)
    }

    fun setAuth(oauth: MangaBakaOAuth?) {
        synchronized(this) {
            this.oauth = oauth
            mangaBaka.saveToken(oauth)
        }
    }
}
