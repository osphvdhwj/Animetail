package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoMetadataPolicyZeroTest { @Test fun zeroWidthIsUnknown() { assertEquals("Unknown",LocalVideoMetadataPolicy.formatResolution(0,0)) } }