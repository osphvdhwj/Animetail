package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoMetadataPolicyInvalidTest { @Test fun negativeDimensionsBecomeUnknown() { assertEquals("Unknown",LocalVideoMetadataPolicy.formatResolution(-1,1080)) } }