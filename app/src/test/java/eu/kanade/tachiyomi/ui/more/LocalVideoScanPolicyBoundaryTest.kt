package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalVideoScanPolicyBoundaryTest { @Test fun yieldsOnlyAtBatchBoundaries() { assertFalse(LocalVideoScanPolicy.shouldYield(127)); assertTrue(LocalVideoScanPolicy.shouldYield(256)) } }