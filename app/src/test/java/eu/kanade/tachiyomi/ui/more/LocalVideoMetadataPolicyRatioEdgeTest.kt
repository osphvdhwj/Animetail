package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoMetadataPolicyRatioEdgeTest { @Test fun reducesLargeRatio() { assertEquals("4:3",LocalVideoMetadataPolicy.aspectRatio(1440,1080)) } }