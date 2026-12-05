package mz.gqr.android.domain.model

import com.google.i18n.phonenumbers.PhoneNumberUtil
import com.google.i18n.phonenumbers.ShortNumberInfo
import java.net.IDN

data class ValidatedPhone(val national: String, val region: String, val wire: String?, val message: String?)

object ContactValidation {
    fun phone(raw: String, region: String, special: Boolean = false): ValidatedPhone {
        val value = raw.trim()
        fun invalid(message: String) = ValidatedPhone(raw, region, null, message)
        if (value.isEmpty()) return invalid("Introduz um número de telefone.")
        if (!Regex("^\\+?[0-9() .-]+$").matches(value) || value.length > 40)
            return invalid("Utiliza apenas números e separadores telefónicos.")
        val util = PhoneNumberUtil.getInstance()
        val parsed = runCatching { util.parse(value, region) }.getOrNull()
            ?: return invalid("Número incompleto ou inválido.")
        if (special && !value.startsWith("+")) {
            return if (ShortNumberInfo.getInstance().isValidShortNumberForRegion(parsed, region))
                ValidatedPhone(raw, region, value.filter(Char::isDigit), null)
            else invalid("Número curto não reconhecido neste país.")
        }
        val resolved = util.getRegionCodeForNumber(parsed)
        val possible = util.isPossibleNumberWithReason(parsed)
        if (possible != PhoneNumberUtil.ValidationResult.IS_POSSIBLE && possible != PhoneNumberUtil.ValidationResult.IS_POSSIBLE_LOCAL_ONLY)
            return invalid(if (possible == PhoneNumberUtil.ValidationResult.TOO_SHORT) "Número incompleto." else "Comprimento inválido para o país.")
        if (!util.isValidNumber(parsed)) return invalid("Número inválido para o indicativo seleccionado.")
        if (!value.startsWith("+") && !util.isValidNumberForRegion(parsed, region))
            return invalid("Confirma o país seleccionado.")
        val national = util.getNationalSignificantNumber(parsed)
        return ValidatedPhone(if (value.startsWith("+")) national else raw,
            resolved?.takeIf { it != "001" } ?: region, util.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164), null)
    }

    fun email(raw: String): String? {
        if (raw.length > 254 || raw.any { it.isWhitespace() || it.isISOControl() }) return null
        val split = raw.split('@')
        if (split.size != 2) return null
        val local = split[0]
        if (local.isEmpty() || local.length > 64 || local.startsWith('.') || local.endsWith('.') || ".." in local ||
            !Regex("[A-Za-z0-9!#\\$%&'*+/=?^_`{|}~.-]+").matches(local)) return null
        val domain = runCatching { IDN.toASCII(split[1], IDN.USE_STD3_ASCII_RULES) }.getOrNull() ?: return null
        val labels = domain.split('.')
        if (labels.size < 2 || labels.any { it.isEmpty() || it.length > 63 || it.startsWith('-') || it.endsWith('-') } ||
            labels.last().all(Char::isDigit)) return null
        return "$local@$domain".takeIf { it.length <= 254 }
    }
}
