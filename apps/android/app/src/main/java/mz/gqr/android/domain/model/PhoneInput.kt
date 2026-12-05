package mz.gqr.android.domain.model

/** Structural international validation; national numbering validation uses Android's numbering metadata. */
object PhoneInput {
    fun normalize(raw: String): String? {
        val trimmed = raw.trim()
        if (!Regex("^\\+?[0-9() .-]+$").matches(trimmed)) return null
        val digits = trimmed.filter { it in '0'..'9' }
        if (digits.isEmpty() || digits.length > 15) return null
        if (trimmed.startsWith("+") && (digits.startsWith("0") || digits.length < 2)) return null
        return if (trimmed.startsWith("+")) "+$digits" else digits
    }
}
