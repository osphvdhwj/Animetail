package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoMetadataPolicyRatioTest { @Test fun reducesRatio() { assertEquals("16:9",LocalVideoMetadataPolicy.aspectRatio(1920,1080)) } @Test fun squareRatio() { assertEquals("1:1",LocalVideoMetadataPolicy.aspectRatio(720,720)) } }