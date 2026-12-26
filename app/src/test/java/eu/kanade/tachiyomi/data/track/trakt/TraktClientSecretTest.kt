package eu.kanade.tachiyomi.data.track.trakt

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TraktClientSecretTest {

    @Test
    fun `blank build configuration does not enable OAuth credentials`() {
        assertNull(resolveTraktClientSecret(""))
        assertNull(resolveTraktClientSecret("   "))
    }

    @Test
    fun `configured build secret is passed through unchanged`() {
        assertEquals("local-test-secret", resolveTraktClientSecret("local-test-secret"))
    }
}
