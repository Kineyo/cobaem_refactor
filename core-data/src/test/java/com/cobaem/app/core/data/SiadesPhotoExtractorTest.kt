package com.cobaem.app.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SiadesPhotoExtractorTest {

    @Test
    fun extractsImgCircleClassBeforeSrc() {
        val b64 = "AAAA" + "B".repeat(20)
        val html = """
            <html><body>
            <img class="img-circle" src="data:image/jpg;base64,$b64" alt="" width="40px">
            </body></html>
        """.trimIndent()
        val result = SiadesPhotoExtractor.extractFromDashboardHtml(html)
        assertNotNull(result)
        assertEquals("jpeg", result!!.mimeType)
        assertEquals(b64, result.base64Data)
    }

    @Test
    fun extractsImgCircleSrcBeforeClassWithSingleQuotes() {
        val b64 = "CCCC" + "D".repeat(20)
        val html = """<img src='data:image/png;base64,$b64' class='avatar img-circle rounded'>"""
        val result = SiadesPhotoExtractor.extractFromDashboardHtml(html)
        assertNotNull(result)
        assertEquals("png", result!!.mimeType)
        assertEquals(b64, result.base64Data)
    }

    @Test
    fun fallsBackToLargeImgBase64WhenNoImgCircle() {
        val largeB64 = "A".repeat(1200)
        val html = """
            <img src="data:image/png;base64,TINYICON">
            <img src="data:image/jpeg;base64,$largeB64" width="60px">
        """.trimIndent()
        val result = SiadesPhotoExtractor.extractFromDashboardHtml(html)
        assertNotNull(result)
        assertEquals("jpeg", result!!.mimeType)
        assertEquals(largeB64, result.base64Data)
    }

    @Test
    fun ignoresStyleBackgroundImagesAndTinyIcons() {
        val hugeCssB64 = "Z".repeat(5000)
        val html = """
            <html><head>
            <style>.bg { background: url(data:image/png;base64,$hugeCssB64); }</style>
            </head><body>
            <img src="data:image/png;base64,SMALL">
            </body></html>
        """.trimIndent()
        assertNull(SiadesPhotoExtractor.extractFromDashboardHtml(html))
    }

    @Test
    fun validatesImageMagicBytes() {
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0, 0, 0, 0, 0, 0, 0, 0)
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0)
        val webp = "RIFF0000WEBP".toByteArray(Charsets.US_ASCII)
        val html = "<html>no!</html>".toByteArray(Charsets.US_ASCII)

        assertTrue(SiadesPhotoExtractor.isSupportedImageBytes(jpeg))
        assertTrue(SiadesPhotoExtractor.isSupportedImageBytes(png))
        assertTrue(SiadesPhotoExtractor.isSupportedImageBytes(webp))
        assertFalse(SiadesPhotoExtractor.isSupportedImageBytes(html))
        assertFalse(SiadesPhotoExtractor.isSupportedImageBytes(byteArrayOf(1, 2, 3)))
    }
}
