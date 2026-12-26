package eu.kanade.tachiyomi.ui.deeplink.anime

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import eu.kanade.tachiyomi.ui.deeplink.DeepLinkScreenType
import eu.kanade.tachiyomi.ui.deeplink.resolveDeepLinkScreenType
import eu.kanade.tachiyomi.ui.main.MainActivity

class DeepLinkAnimeActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        forwardIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        forwardIntent(intent)
    }

    private fun forwardIntent(intent: Intent) {
        intent.apply {
            flags = flags or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(
                MainActivity.INTENT_SEARCH_TYPE,
                resolveDeepLinkScreenType(getStringExtra(MainActivity.INTENT_SEARCH_TYPE)).name,
            )
            setClass(applicationContext, MainActivity::class.java)
        }
        startActivity(intent)
        finish()
    }
}
