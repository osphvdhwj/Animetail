package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoMetadataPolicyRatioUnknownTest { @Test fun missingDimensionsHaveUnknownRatio() { assertEquals("Unknown",LocalVideoMetadataPolicy.aspectRatio(0,0)) } }