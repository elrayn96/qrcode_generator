package mz.gqr.android.domain.model

import java.net.URI
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

enum class QrType(val title: String, val wireType: String, val supported: Boolean = false) {
    LINK("Link", "url", true), TEXT("Texto", "text", true),
    WIFI("Wi-Fi", "wifi", true), CONTACT("Contacto", "vcard", true), EMAIL("Email", "email", true),
    SMS("SMS", "sms", true), PHONE("Telefone", "phone", true), LOCATION("Localização", "geo", true)
}

enum class QrFormat(val extension: String, val mime: String) {
    PNG("png", "image/png"), SVG("svg", "image/svg+xml")
}

data class QrStyle(val foreground: String = "#000000", val background: String = "#FFFFFF",
    val shape: String = "square", val size: Int = 1024, val margin: Int = 4, val correction: String = "M") {
    fun error(): String? = if (!Regex("#[0-9a-fA-F]{6}").matches(foreground) ||
        !Regex("#[0-9a-fA-F]{6}").matches(background) || foreground.equals(background, true) ||
        shape !in listOf("square", "rounded", "dots") || size !in 128..2048 ||
        margin !in 4..32 || correction !in listOf("L", "M", "Q", "H")) "Verifica as opções de estilo." else null
}

data class QrInput(val type: QrType = QrType.LINK, val value: String = "",
    val fields: Map<String, String> = emptyMap(), val style: QrStyle = QrStyle()) {
    fun field(key: String) = fields[key].orEmpty()
    val security: String get() = fields["security"] ?: "WPA"
    val normalized: String get() = if (type == QrType.LINK) value.trim() else value
    fun error(): String? {
        style.error()?.let { return it }
        fun valid(s: String, max: Int, required: Boolean = false) =
            (!required || s.isNotBlank()) && s.codePointCount(0, s.length) <= max
        fun email(s: String) = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(s)
        fun phone(s: String) = valid(s, 40, true) && Regex("^[+0-9() .-]+$").matches(s) && s.any(Char::isDigit)
        when (type) {
            QrType.WIFI -> return if (!valid(value, 32, true) || security !in listOf("WPA", "WEP", "nopass") ||
                (security != "nopass" && !valid(field("password"), 128, true))) "Introduz a rede e uma palavra-passe válida." else null
            QrType.CONTACT -> return if (!valid(value, 256, true) || !valid(field("organization"), 256) ||
                (field("phone").isNotEmpty() && !phone(field("phone"))) ||
                (field("email").isNotEmpty() && (!valid(field("email"), 254) || !email(field("email"))))) "Verifica os dados do contacto." else null
            QrType.EMAIL -> return if (!valid(value, 254, true) || !email(value) || !valid(field("subject"), 256) ||
                !valid(field("body"), 2048)) "Verifica o endereço e os campos de email." else null
            QrType.SMS -> return if (!phone(value) || !valid(field("message"), 1024)) "Verifica o número e a mensagem." else null
            QrType.PHONE -> return if (!phone(value)) "Introduz um número de telefone válido." else null
            QrType.LOCATION -> {
                val lat = value.toDoubleOrNull()
                val lon = field("longitude").toDoubleOrNull()
                return if (lat == null || lon == null || !lat.isFinite() || !lon.isFinite() ||
                    lat !in -90.0..90.0 || lon !in -180.0..180.0) "Introduz coordenadas válidas (latitude e longitude)." else null
            }
            else -> Unit
        }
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
            putJsonObject("data") {
                fun optional(key: String) { field(key).takeIf { it.isNotEmpty() }?.let { put(key, it) } }
                when (type) {
                    QrType.LINK -> put("url", normalized)
                    QrType.TEXT -> put("text", normalized)
                    QrType.WIFI -> {
                        put("ssid", value); put("security", security)
                        if (security != "nopass") put("password", field("password"))
                        put("hidden", field("hidden") == "true")
                    }
                    QrType.CONTACT -> { put("name", value); optional("phone"); optional("email"); optional("organization") }
                    QrType.EMAIL -> { put("address", value); optional("subject"); optional("body") }
                    QrType.SMS -> { put("phone", value); optional("message") }
                    QrType.PHONE -> put("phone", value)
                    QrType.LOCATION -> { put("latitude", value.toDouble()); put("longitude", field("longitude").toDouble()) }
                }
            }
            putJsonObject("output") {
                put("format", format.extension)
                put("size", if (preview) style.size.coerceAtMost(384) else style.size)
                put("margin", style.margin)
            }
            putJsonObject("options") { put("errorCorrection", style.correction) }
            putJsonObject("style") {
                putJsonObject("modules") { put("color", style.foreground); put("shape", style.shape) }
                putJsonObject("background") { put("color", style.background) }
            }
        }.toString()
    }
}
