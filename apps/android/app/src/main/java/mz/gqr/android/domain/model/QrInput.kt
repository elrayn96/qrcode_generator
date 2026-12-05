package mz.gqr.android.domain.model

import java.net.URI
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.Serializable

@Serializable
enum class QrType(val title: String, val wireType: String, val supported: Boolean = false) {
    LINK("Link", "url", true), TEXT("Texto", "text", true),
    WIFI("Wi-Fi", "wifi", true), CONTACT("Contacto", "vcard", true), EMAIL("Email", "email", true),
    SMS("SMS", "sms", true), PHONE("Telefone", "phone", true), LOCATION("Localização", "geo", true)
}

@Serializable
enum class QrFormat(val extension: String, val mime: String) {
    PNG("png", "image/png"), SVG("svg", "image/svg+xml")
}

@Serializable
data class QrStyle(val foreground: String = "#000000", val background: String = "#FFFFFF",
    val shape: String = "square", val size: Int = 1024, val margin: Int = 4, val correction: String = "M",
    val gradientEnd: String? = null, val gradientAngle: Int = 45,
    val eyeShape: String? = null, val eyeColor: String? = null, val logoBase64: String? = null,
    val gradientType: String = "linear", val gradientMiddle: String? = null,
    val innerEyeShape: String? = null, val innerEyeColor: String? = null,
    val logoScale: Double = 0.15, val logoPadding: Int = 1,
    val frameColor: String? = null, val frameLabel: String = "", val frameTextColor: String = "#FFFFFF",
    val framePosition: String = "bottom", val framePadding: Int = 4,
    val logoMime: String = "image/png", val logoName: String? = null,
    val extraGradientColors: List<String> = emptyList(), val gradientEnabled: Boolean? = null) {
    fun usesGradient(): Boolean = gradientEnabled ?: (gradientEnd != null)
    fun gradientColors(): List<String> = listOf(foreground) + listOfNotNull(gradientMiddle) + extraGradientColors + listOfNotNull(gradientEnd)
    fun error(): String? = if (!Regex("#[0-9a-fA-F]{6}").matches(foreground) ||
        !Regex("#[0-9a-fA-F]{6}").matches(background) || foreground.equals(background, true) ||
        shape !in listOf("square", "rounded", "dots") || size !in 128..2048 ||
        margin !in 4..32 || correction !in listOf("L", "M", "Q", "H") ||
        (usesGradient() && (gradientEnd == null || !Regex("#[0-9a-fA-F]{6}").matches(gradientEnd) || gradientEnd.equals(background, true))) ||
        gradientAngle !in 0..360 || (eyeShape != null && eyeShape !in listOf("square", "rounded", "dots")) ||
        (eyeColor != null && (!Regex("#[0-9a-fA-F]{6}").matches(eyeColor) || eyeColor.equals(background, true))) ||
        gradientType !in listOf("linear", "radial") ||
        extraGradientColors.size > 6 || (usesGradient() && (gradientColors().size !in 2..8 ||
            gradientColors().any { !Regex("#[0-9a-fA-F]{6}").matches(it) })) ||
        (gradientMiddle != null && !Regex("#[0-9a-fA-F]{6}").matches(gradientMiddle)) ||
        (innerEyeShape != null && innerEyeShape !in listOf("square","rounded","dots")) ||
        (innerEyeColor != null && (!Regex("#[0-9a-fA-F]{6}").matches(innerEyeColor) || innerEyeColor.equals(background, true))) ||
        logoScale !in 0.05..0.2 || logoPadding !in 0..4 ||
        (frameColor != null && (!Regex("#[0-9a-fA-F]{6}").matches(frameColor) || !Regex("#[0-9a-fA-F]{6}").matches(frameTextColor) ||
            frameLabel.codePointCount(0, frameLabel.length) > 80 || framePosition !in listOf("top","bottom") || framePadding !in 0..16)) ||
        (logoBase64 != null && (correction != "H" || logoBase64.length !in 1..699052 || logoMime !in listOf("image/png", "image/jpeg")))) "Verifica as opções de estilo." else null
}

data class QrInput(val type: QrType = QrType.LINK, val value: String = "",
    val fields: Map<String, String> = emptyMap(), val style: QrStyle = QrStyle()) {
    fun field(key: String) = fields[key].orEmpty()
    val security: String get() = fields["security"] ?: "WPA"
    val normalized: String get() = if (type == QrType.LINK) SmartLink.normalize(value).orEmpty() else value
    val phoneValue: String get() = if (type == QrType.CONTACT) field("phone") else value
    val phoneWire: String? get() = ContactValidation.phone(phoneValue, field("country").ifBlank { "MZ" },
        type != QrType.CONTACT && field("special") == "true").wire
    fun error(): String? {
        style.error()?.let { return it }
        fun valid(s: String, max: Int, required: Boolean = false) =
            (!required || s.isNotBlank()) && s.codePointCount(0, s.length) <= max
        fun email(s: String) = ContactValidation.email(s) != null
        when (type) {
            QrType.WIFI -> return if (!valid(value, 32, true) || security !in listOf("WPA", "WEP", "nopass") ||
                (security != "nopass" && !valid(field("password"), 128, true))) "Introduz a rede e uma palavra-passe válida." else null
            QrType.CONTACT -> return when {
                !valid(value, 256, true) -> "Introduz o nome do contacto (até 256 caracteres)."
                field("phone").isNotEmpty() && phoneWire == null -> "Introduz um número de telemóvel válido ou deixa o campo vazio."
                field("email").isNotEmpty() && (!valid(field("email"), 254) || !email(field("email"))) -> "Introduz um email válido ou deixa o campo vazio."
                !valid(field("organization"), 256) -> "A organização admite até 256 caracteres."
                else -> null
            }
            QrType.EMAIL -> return when {
                !valid(value, 254, true) || !email(value) -> "Introduz um endereço de email válido."
                !valid(field("subject"), 256) -> "O assunto admite até 256 caracteres."
                !valid(field("body"), 2048) -> "A mensagem admite até 2048 caracteres."
                else -> null
            }
            QrType.SMS -> return when {
                phoneWire == null -> "Introduz um número de telefone válido."
                !valid(field("message"), 1024) -> "A mensagem admite até 1024 caracteres."
                else -> null
            }
            QrType.PHONE -> return if (phoneWire == null) "Introduz um número de telefone válido." else null
            QrType.LOCATION -> {
                val lat = value.toDoubleOrNull()
                val lon = field("longitude").toDoubleOrNull()
                return if (lat == null || lon == null || !lat.isFinite() || !lon.isFinite() ||
                    lat !in -90.0..90.0 || lon !in -180.0..180.0) "Introduz coordenadas válidas (latitude e longitude)." else null
            }
            else -> Unit
        }
        if (type == QrType.LINK && SmartLink.normalize(value) == null) return "Introduz um domínio ou endereço válido."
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
                    QrType.CONTACT -> { put("name", value); phoneWire?.let { put("phone", it) }; ContactValidation.email(field("email"))?.let { put("email", it) }; optional("organization") }
                    QrType.EMAIL -> { put("address", ContactValidation.email(value)!!); optional("subject"); optional("body") }
                    QrType.SMS -> { put("phone", phoneWire!!); optional("message") }
                    QrType.PHONE -> put("phone", phoneWire!!)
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
                putJsonObject("modules") {
                    put("shape", style.shape)
                    if (!style.usesGradient()) put("color", style.foreground) else putJsonObject("gradient") {
                        put("type", style.gradientType); if (style.gradientType == "linear") put("angle", style.gradientAngle)
                        putJsonArray("stops") {
                            val colors = style.gradientColors()
                            colors.forEachIndexed { index, color ->
                                addJsonObject { put("position", index.toDouble() / (colors.size - 1)); put("color", color) }
                            }
                        }
                    }
                }
                if (style.eyeShape != null || style.eyeColor != null || style.innerEyeShape != null || style.innerEyeColor != null) putJsonObject("eyes") {
                    putJsonObject("outer") {
                        style.eyeShape?.let { put("shape", it) }; style.eyeColor?.let { put("color", it) }
                    }
                    putJsonObject("inner") {
                        (style.innerEyeShape ?: style.eyeShape)?.let { put("shape", it) }
                        (style.innerEyeColor ?: style.eyeColor)?.let { put("color", it) }
                    }
                }
                putJsonObject("background") { put("color", style.background) }
                style.logoBase64?.let { logo ->
                    putJsonObject("logo") { put("mediaType", style.logoMime); put("base64", logo); put("scale", style.logoScale); put("padding", style.logoPadding) }
                }
                style.frameColor?.let { color ->
                    putJsonObject("frame") {
                        put("color", color); put("position", style.framePosition); put("padding", style.framePadding)
                        put("textColor", style.frameTextColor); if (style.frameLabel.isNotBlank()) put("label", style.frameLabel)
                    }
                }
            }
        }.toString()
    }
}
