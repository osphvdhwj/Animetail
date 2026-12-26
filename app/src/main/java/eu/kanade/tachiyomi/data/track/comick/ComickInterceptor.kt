package eu.kanade.tachiyomi.data.track.comick

import eu.kanade.tachiyomi.data.track.comick.dto.ComickOAuth
import eu.kanade.tachiyomi.network.parseAs
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.Response

class ComickInterceptor(
    private val comick: Comick,
    private val json: Json,
) : Interceptor {

    @Volatile
    private var oauth: ComickOAuth? = comick.restoreToken()

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        var currentAuth = oauth ?: throw java.io.IOException("Not authenticated with Comick")

        if (currentAuth.isExpired()) {
            currentAuth = synchronized(this) {
                val latest = oauth ?: throw java.io.IOException("Not authenticated with Comick")
                if (!latest.isExpired()) return@synchronized latest

                chain.proceed(ComickApi.refreshTokenRequest(latest.refreshToken)).use { response ->
                    if (!response.isSuccessful) {
                        throw java.io.IOException("Comick token refresh failed: HTTP ${response.code}")
                    }
                    with(json) { response.parseAs<ComickOAuth>() }.also(::setAuth)
                }
            }
        }

        return originalRequest.newBuilder()
            .addHeader("Authorization", "Bearer ${currentAuth.accessToken}")
            .build()
            .let(chain::proceed)
    }

    fun setAuth(oauth: ComickOAuth?) {
        synchronized(this) {
            this.oauth = oauth
            comick.saveToken(oauth)
        }
    }
}
