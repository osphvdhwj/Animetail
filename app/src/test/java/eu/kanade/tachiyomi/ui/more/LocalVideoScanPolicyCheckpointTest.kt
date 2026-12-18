package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalVideoScanPolicyCheckpointTest { @Test fun yieldsAtFirstBatch() { assertTrue(LocalVideoScanPolicy.shouldYield(128)) } }