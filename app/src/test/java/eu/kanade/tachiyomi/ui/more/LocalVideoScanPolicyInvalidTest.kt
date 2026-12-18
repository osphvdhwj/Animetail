package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertFalse
import org.junit.Test
class LocalVideoScanPolicyInvalidTest { @Test fun ignoresNonPositiveCounts() { assertFalse(LocalVideoScanPolicy.shouldYield(0)); assertFalse(LocalVideoScanPolicy.shouldYield(-128)) } }