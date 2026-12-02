package mz.gqr.android.domain.model

import java.net.URI
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

enum class QrType(val title: String, val wireType: String, val supported: Boolean = false) {
    LINK("Link", "url", true), TEXT("Texto", "text", true),
    WIFI("Wi-Fi", "wifi"), CONTACT("Contacto", "vcard"), EMAIL("Email", "email"),
    SMS("SMS", "sms"), PHONE("Telefone", "phone"), LOCATION("Localização", "geo")
}

enum class QrFormat(val extension: String, val mime: String) {
    PNG("png", "image/png"), SVG("svg", "image/svg+xml")
}

data class QrInput(val type: QrType = QrType.LINK, val value: String = "") {
    val normalized: String get() = if (type == QrType.LINK) value.trim() else value
    fun error(): String? {
        if (!type.supported) return "Este tipo ainda não está disponível."
        val content = normalized
        if (content.isBlank()) return if (type == QrType.LINK) "Introduz um endereço HTTP ou HTTPS." else "Introduz o texto."
        if (content.codePointCount(0, content.length) > 2048) return "Limite de 2048 caracteres."
        if (type == QrType.LINK) {
            val uri = runCatching { URI(content) }.getOrNull()
            if (uri == null || !(uri.scheme == "http" || uri.scheme == "https") ||
                uri.host.isNullOrBlank() || uri.rawUserInfo != null) {
                return "Introduz um endereço válido, começando por http:// ou https://."
            }
        }
        return null
    }
    fun payload(format: QrFormat, preview: Boolean): String {
        require(error() == null)
        return buildJsonObject {
            put("type", type.wireType)
            putJsonObject("data") { put(if (type == QrType.LINK) "url" else "text", normalized) }
            putJsonObject("output") {
                put("format", format.extension)
                put("size", if (preview) 384 else 1024)
                put("margin", 4)
            }
            putJsonObject("options") { put("errorCorrection", "M") }
        }.toString()
    }
}
