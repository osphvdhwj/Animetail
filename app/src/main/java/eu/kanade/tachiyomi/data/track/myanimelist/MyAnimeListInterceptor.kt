package eu.kanade.tachiyomi.data.track.myanimelist

import eu.kanade.tachiyomi.data.track.myanimelist.dto.MALOAuth
import eu.kanade.tachiyomi.network.parseAs
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class MyAnimeListInterceptor(
    private val myanimelist: MyAnimeList,
    private val json: Json,
) : Interceptor {

    @Volatile
    private var oauth: MALOAuth? = myanimelist.loadOAuth()
    private val tokenExpired get() = myanimelist.getIfAuthExpired()

    override fun intercept(chain: Interceptor.Chain): Response {
        if (tokenExpired) {
            throw MALTokenExpired()
        }
        val originalRequest = chain.request()

        var currentOAuth = synchronized(this) { oauth }
            ?: throw IOException("MAL: User is not authenticated")
        if (currentOAuth.isExpired()) {
            currentOAuth = refreshToken(chain)
        }

        // Add the authorization header to the original request
        val authRequest = originalRequest.newBuilder()
            .addHeader("Authorization", "Bearer ${currentOAuth.accessToken}")
            // // .header("User-Agent", "Animetail v${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})")
            .build()

        return chain.proceed(authRequest)
    }

    /**
     * Called when the user authenticates with MyAnimeList for the first time. Sets the refresh token
     * and the oauth object.
     */
    fun setAuth(oauth: MALOAuth?) {
        synchronized(this) {
            this.oauth = oauth
            myanimelist.saveOAuth(oauth)
        }
    }

    private fun refreshToken(chain: Interceptor.Chain): MALOAuth = synchronized(this) {
        if (tokenExpired) throw MALTokenExpired()
        val currentOAuth = oauth
            ?: throw IOException("MAL: User is not authenticated")
        currentOAuth.takeUnless { it.isExpired() }?.let { return@synchronized it }

        val refreshedOAuth = try {
            chain.proceed(MyAnimeListApi.refreshTokenRequest(currentOAuth)).use { response ->
                if (response.code == 401) {
                    myanimelist.setAuthExpired()
                    throw MALTokenExpired()
                }
                if (!response.isSuccessful) {
                    throw MALTokenRefreshFailed()
                }
                with(json) { response.parseAs<MALOAuth>() }
            }
        } catch (e: MALTokenExpired) {
            throw e
        } catch (e: Exception) {
            throw MALTokenRefreshFailed(e)
        }

        setAuth(refreshedOAuth)
        refreshedOAuth
    }
}

class MALTitleNotApproved : IOException("MAL: This title can't be added because it is waiting for approval.")
class MALTokenRefreshFailed(cause: Throwable? = null) : IOException("MAL: Failed to refresh account token", cause)
class MALTokenExpired : IOException("MAL: Login has expired")
