package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoMetadataPolicyNormalizationTest { @Test fun keepsPositiveDimension() { assertEquals(720,LocalVideoMetadataPolicy.normalizeDimension(720)) } }