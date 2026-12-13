package eu.kanade.tachiyomi.ui.setting.track

import android.net.Uri
import androidx.lifecycle.lifecycleScope
import tachiyomi.core.common.util.lang.launchIO

class TrackLoginActivity : BaseOAuthLoginActivity() {

    override fun handleResult(data: Uri?) {
        when (data?.host) {
            "anilist-auth" -> handleAnilist(data)
            "bangumi-auth" -> handleBangumi(data)
            "mangabaka-auth" -> handleMangaBaka(data)
            "myanimelist-auth" -> handleMyAnimeList(data)
            "shikimori-auth" -> handleShikimori(data)
            "simkl-auth" -> handleSimkl(data)
            "trakt-auth" -> handleTrakt(data)
            "tmdb-auth" -> handleTmdb(data)
            "hikka-auth" -> handleHikka(data)
            // Do not leave the loading redirect activity open for an unknown or malformed callback.
            else -> returnToSettings()
        }
    }

    private fun handleAnilist(data: Uri) {
        val regex = "(?:access_token=)(.*?)(?:&)".toRegex()
        val matchResult = regex.find(data.fragment.toString())
        if (matchResult?.groups?.get(1) != null) {
            lifecycleScope.launchIO {
                trackerManager.aniList.login(matchResult.groups[1]!!.value)
                returnToSettings()
            }
        } else {
            // A missing authorization value usually means the user cancelled or denied access.
            // Preserve any previously connected account and return to Settings.
            returnToSettings()
        }
    }

    private fun handleBangumi(data: Uri) {
        val code = data.getQueryParameter("code")
        if (code != null) {
            lifecycleScope.launchIO {
                trackerManager.bangumi.login(code)
                returnToSettings()
            }
        } else {
            // A missing authorization value usually means the user cancelled or denied access.
            // Preserve any previously connected account and return to Settings.
            returnToSettings()
        }
    }

    private fun handleMangaBaka(data: Uri) {
        val code = data.getQueryParameter("code")
        val state = data.getQueryParameter("state")
        if (code != null && state != null) {
            if (!trackerManager.mangaBaka.verifyOAuthState(state)) {
                // Reject the callback without changing any existing account credentials.
                // Always finish the redirect activity so an invalid state cannot strand the user here.
                returnToSettings()
                return
            }
            lifecycleScope.launchIO {
                trackerManager.mangaBaka.login(code)
                returnToSettings()
            }
        } else {
            // A cancelled or denied authorization must not disconnect an existing account.
            returnToSettings()
        }
    }

    private fun handleMyAnimeList(data: Uri) {
        val code = data.getQueryParameter("code")
        if (code != null) {
            lifecycleScope.launchIO {
                trackerManager.myAnimeList.login(code)
                returnToSettings()
            }
        } else {
            // A missing authorization value usually means the user cancelled or denied access.
            // Preserve any previously connected account and return to Settings.
            returnToSettings()
        }
    }

    private fun handleShikimori(data: Uri) {
        val code = data.getQueryParameter("code")
        if (code != null) {
            lifecycleScope.launchIO {
                trackerManager.shikimori.login(code)
                returnToSettings()
            }
        } else {
            // A missing authorization value usually means the user cancelled or denied access.
            // Preserve any previously connected account and return to Settings.
            returnToSettings()
        }
    }

    private fun handleSimkl(data: Uri?) {
        val code = data?.getQueryParameter("code")
        if (code != null) {
            lifecycleScope.launchIO {
                trackerManager.simkl.login(code)
                returnToSettings()
            }
        } else {
            // A missing authorization value usually means the user cancelled or denied access.
            // Preserve any previously connected account and return to Settings.
            returnToSettings()
        }
    }

    private fun handleTrakt(data: Uri) {
        val code = data.getQueryParameter("code") ?: data.fragment?.let { frag ->
            val regex = "(?:code=)([^&]+)".toRegex()
            regex.find(frag)?.groups?.get(1)?.value
        }

        if (code != null) {
            lifecycleScope.launchIO {
                try {
                    trackerManager.trakt.login(code)
                } finally {
                    returnToSettings()
                }
            }
        } else {
            // A missing authorization value usually means the user cancelled or denied access.
            // Preserve any previously connected account and return to Settings.
            returnToSettings()
        }
    }

    private fun handleTmdb(data: Uri) {
        val requestToken = data.getQueryParameter("request_token")
        if (requestToken != null) {
            lifecycleScope.launchIO {
                trackerManager.tmdb.login(requestToken, "")
                returnToSettings()
            }
        } else {
            // A missing authorization value usually means the user cancelled or denied access.
            // Preserve any previously connected account and return to Settings.
            returnToSettings()
        }
    }

    private fun handleHikka(data: Uri) {
        val reference = data.getQueryParameter("reference")
        if (reference != null) {
            lifecycleScope.launchIO {
                trackerManager.hikka.login(reference)
                returnToSettings()
            }
        } else {
            // A missing authorization value usually means the user cancelled or denied access.
            // Preserve any previously connected account and return to Settings.
            returnToSettings()
        }
    }
}
