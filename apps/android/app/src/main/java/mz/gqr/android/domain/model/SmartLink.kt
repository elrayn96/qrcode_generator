package mz.gqr.android.domain.model

import java.net.IDN
import java.net.URI

/** Only HTTP(S); explicit local/IP URLs allowed, inferred links require a dotted DNS name. */
object SmartLink {
    fun normalize(raw: String): String? {
        val text = raw.trim()
        if (text.isEmpty() || text.any { it.isWhitespace() || it.isISOControl() || it == '\\' }) return null
        val explicit = Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(text)
        if (!explicit && (text.contains("://") || Regex("^[A-Za-z][A-Za-z0-9+.-]*:(?![0-9]+(?:[/?#]|$))").containsMatchIn(text))) return null
        val candidate = if (explicit) text else "https://$text"
        val uri = runCatching { URI(candidate) }.getOrNull() ?: return null
        if (uri.rawUserInfo != null || uri.rawAuthority?.contains('@') == true) return null
        val authority = uri.rawAuthority ?: return null
        val host = uri.host ?: authority.substringBeforeLast(':', authority)
        val ipv6 = explicit && uri.host?.startsWith("[") == true && uri.host?.endsWith("]") == true
        val ascii = if (ipv6) host else runCatching { IDN.toASCII(host, IDN.USE_STD3_ASCII_RULES) }.getOrNull() ?: return null
        val labels = ascii.trimEnd('.').split('.')
        if (!explicit && (labels.size < 2 || labels.last().all(Char::isDigit))) return null
        if (!ipv6 && labels.any { it.isEmpty() || it.length > 63 || it.startsWith('-') || it.endsWith('-') }) return null
        val portText = authority.removePrefix(host)
        if (portText.isNotEmpty() && (!portText.startsWith(':') || (portText.drop(1).toIntOrNull() ?: 0) !in 1..65535)) return null
        val normalized = uri.scheme.lowercase() + "://" + ascii + portText + (uri.rawPath ?: "") +
            (uri.rawQuery?.let { "?$it" } ?: "") + (uri.rawFragment?.let { "#$it" } ?: "")
        return normalized.takeIf { it.codePointCount(0, it.length) <= 2048 }
    }
}
