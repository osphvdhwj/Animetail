package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.jupiter.api.Test

class LocalMediaBrowserSharingAcceptsUniqueUrisTest {
    @Test fun verifiesPolicy() {
        LocalMediaBrowserSharing.validateSources(
            listOf(Uri.parse("content://provider/document/1"), Uri.parse("content://provider/document/2")),
        )
    }
}
