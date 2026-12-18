package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoMetadataPolicyPortraitTest { @Test fun formatsPortraitResolution() { assertEquals("1080 × 1920",LocalVideoMetadataPolicy.formatResolution(1080,1920)) } }