package eu.kanade.tachiyomi.data.track.hikka

import eu.kanade.tachiyomi.data.track.hikka.dto.HKAuthTokenInfo
import eu.kanade.tachiyomi.data.track.hikka.dto.HKOAuth
import eu.kanade.tachiyomi.network.parseAs
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import uy.kohesive.injekt.injectLazy

class HikkaInterceptor(
    private val hikka: Hikka,
    private val json: Json,
) : Interceptor {
    @Volatile
    private var oauth: HKOAuth? = hikka.loadOAuth()

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        var currAuth = oauth ?: throw IOException("Hikka: You are not authorized")

        if (currAuth.isExpired()) {
            currAuth = synchronized(this) {
                val latest = oauth ?: throw IOException("Hikka: You are not authorized")
                if (!latest.isExpired()) return@synchronized latest

                chain.proceed(HikkaApi.refreshTokenRequest(latest.accessToken)).use { response ->
                    if (!response.isSuccessful) {
                        // A failed validation request may be caused by a temporary outage.
                        // Keep the saved token so the user can retry without signing in again.
                        throw IOException("Hikka: Token refresh failed; retry when online")
                    }
                }

                val authTokenInfo = chain.proceed(HikkaApi.authTokenInfo(latest.accessToken)).use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Hikka: Auth token info failed")
                    }
                    json.decodeFromString<HKAuthTokenInfo>(response.body.string())
                }
                HKOAuth(latest.accessToken, authTokenInfo.expiration, authTokenInfo.created).also(::setAuth)
            }
        }

        val authRequest = originalRequest.newBuilder()
            .header("auth", currAuth.accessToken)
            .addHeader("accept", "application/json")
            .build()

        return chain.proceed(authRequest)
    }

    fun setAuth(oauth: HKOAuth?) {
        synchronized(this) {
            this.oauth = oauth
            hikka.saveOAuth(oauth)
        }
    }
}
