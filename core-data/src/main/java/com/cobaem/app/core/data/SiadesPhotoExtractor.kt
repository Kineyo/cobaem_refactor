package com.cobaem.app.core.data

data class ExtractedEmbeddedPhoto(
    val mimeType: String,
    val base64Data: String
)

/**
 * Extrae la foto oficial embebida en el HTML del dashboard de SIADES.
 * SIADES ya no sirve /fotos/alumnos/{matricula}.jpg (responde HTTP 404);
 * en su lugar incrusta el retrato del alumno en:
 *   <img class="img-circle" src="data:image/jpg;base64,...">
 */
object SiadesPhotoExtractor {
    private const val MIN_FALLBACK_BASE64_LENGTH = 1000

    private val IMG_TAG_REGEX = Regex(
        pattern = "<img\\b[^>]*>",
        option = RegexOption.IGNORE_CASE
    )
    private val CLASS_ATTR_REGEX = Regex(
        pattern = """\bclass\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""",
        option = RegexOption.IGNORE_CASE
    )
    private val SRC_ATTR_REGEX = Regex(
        pattern = """\bsrc\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""",
        option = RegexOption.IGNORE_CASE
    )
    private val DATA_IMAGE_REGEX = Regex(
        pattern = """^data:image/(jpe?g|png|webp);base64,(.+)$""",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    fun extractFromDashboardHtml(html: String): ExtractedEmbeddedPhoto? {
        if (html.isBlank()) return null

        var fallback: ExtractedEmbeddedPhoto? = null
        for (match in IMG_TAG_REGEX.findAll(html)) {
            val tag = match.value
            val srcMatch = SRC_ATTR_REGEX.find(tag) ?: continue
            val srcValue = (srcMatch.groupValues[1].ifEmpty {
                srcMatch.groupValues[2].ifEmpty { srcMatch.groupValues[3] }
            }).trim()
            val dataMatch = DATA_IMAGE_REGEX.matchEntire(srcValue) ?: continue
            val rawMime = dataMatch.groupValues[1].lowercase()
            val mimeType = if (rawMime == "jpg") "jpeg" else rawMime
            val base64Data = dataMatch.groupValues[2].filterNot { it.isWhitespace() }
            if (base64Data.isEmpty()) continue

            val classMatch = CLASS_ATTR_REGEX.find(tag)
            val classValue = classMatch?.let {
                it.groupValues[1].ifEmpty {
                    it.groupValues[2].ifEmpty { it.groupValues[3] }
                }
            }.orEmpty()
            val isCircle = classValue.split(Regex("\\s+"))
                .any { it.equals("img-circle", ignoreCase = true) }

            val candidate = ExtractedEmbeddedPhoto(mimeType = mimeType, base64Data = base64Data)
            if (isCircle) {
                return candidate
            }
            if (fallback == null && base64Data.length >= MIN_FALLBACK_BASE64_LENGTH) {
                fallback = candidate
            }
        }
        return fallback
    }

    /**
     * Valida firmas mágicas de JPEG, PNG o WebP para no guardar archivos corruptos.
     */
    fun isSupportedImageBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        val isJpeg = (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8 &&
            (bytes[2].toInt() and 0xFF) == 0xFF
        val isPng = (bytes[0].toInt() and 0xFF) == 0x89 &&
            bytes[1].toInt() == 0x50 &&
            bytes[2].toInt() == 0x4E &&
            bytes[3].toInt() == 0x47
        val isWebp = bytes[0].toInt() == 0x52 && // R
            bytes[1].toInt() == 0x49 && // I
            bytes[2].toInt() == 0x46 && // F
            bytes[3].toInt() == 0x46 && // F
            bytes[8].toInt() == 0x57 && // W
            bytes[9].toInt() == 0x45 && // E
            bytes[10].toInt() == 0x42 && // B
            bytes[11].toInt() == 0x50 // P
        return isJpeg || isPng || isWebp
    }
}
