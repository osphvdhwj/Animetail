package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoMetadataPolicyResolutionTest { @Test fun formatsResolution() { assertEquals("1920 × 1080",LocalVideoMetadataPolicy.formatResolution(1920,1080)) } @Test fun unknownWhenEitherDimensionMissing() { assertEquals("Unknown",LocalVideoMetadataPolicy.formatResolution(0,1080)) } }