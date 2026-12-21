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

    private var oauth: MangaBakaOAuth? = mangaBaka.restoreToken()

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        var currentAuth = oauth ?: throw Exception("Not authenticated with MangaBaka")

        if (currentAuth.isExpired()) {
            // A failed refresh may be transient (offline/server error). Preserve the
            // stored refresh token and fail this request so the sync can retry.
            val response = chain.proceed(MangaBakaApi.refreshTokenRequest(currentAuth.refreshToken))
            response.use {
                if (!it.isSuccessful) {
                    throw IOException("MangaBaka: Token refresh failed; retry when online")
                }
                currentAuth = json.decodeFromString(it.body.string())
                setAuth(currentAuth)
            }
        }

        return originalRequest.newBuilder()
            .addHeader("Authorization", "Bearer ${currentAuth.accessToken}")
            .build()
            .let(chain::proceed)
    }

    fun setAuth(oauth: MangaBakaOAuth?) {
        this.oauth = oauth

        mangaBaka.saveToken(oauth)
    }
}
