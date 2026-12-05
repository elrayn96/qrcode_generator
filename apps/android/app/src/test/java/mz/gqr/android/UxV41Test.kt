package mz.gqr.android

import kotlinx.serialization.json.*
import mz.gqr.android.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class UxV41Test {
    private fun data(input: QrInput) = Json.parseToJsonElement(input.payload(QrFormat.PNG, true))
        .jsonObject.getValue("data").jsonObject

    @Test fun contactPhoneIsOptionalAndInternational() {
        val base = QrInput(QrType.CONTACT, "Ana", mapOf("organization" to "Gen QR", "email" to "ana@example.com"))
        assertFalse(data(base).containsKey("phone"))
        for ((country, national, wire) in listOf(
            Triple("MZ", "841234567", "+258841234567"),
            Triple("PT", "912345678", "+351912345678"))) {
            for (number in listOf(national, wire)) {
                val input = base.copy(fields = base.fields + mapOf("country" to country, "phone" to number))
                assertNull(input.error())
                assertEquals(wire, data(input).getValue("phone").jsonPrimitive.content)
                assertEquals("Ana", data(input).getValue("name").jsonPrimitive.content)
                assertEquals("Gen QR", data(input).getValue("organization").jsonPrimitive.content)
                assertEquals("ana@example.com", data(input).getValue("email").jsonPrimitive.content)
            }
        }
        assertNotNull(base.copy(fields = mapOf("phone" to "84")).error())
    }

    @Test fun longMessagesSurviveWithoutTruncationAndStyleDoesNotChangeContent() {
        val styles = listOf(QrStyle(), QrStyle(foreground = "#37136D"),
            QrStyle(gradientEnd = "#6D28D9"), QrStyle(frameColor = "#37136D"),
            QrStyle(correction = "H", logoBase64 = "YWJj"))
        for (length in listOf(20, 50, 100, 250, 500, 1000)) {
            val message = "á🙂\n" + "a".repeat(length - 3)
            assertEquals(length, message.codePointCount(0, message.length))
            val sms = QrInput(QrType.SMS, "+258841234567", mapOf("message" to message))
            val email = QrInput(QrType.EMAIL, "ana@example.com", mapOf("subject" to "Olá", "body" to message))
            for (style in styles) {
                assertEquals(message, data(sms.copy(style = style)).getValue("message").jsonPrimitive.content)
                assertEquals(message, data(email.copy(style = style)).getValue("body").jsonPrimitive.content)
                assertEquals(data(email), data(email.copy(style = style)))
            }
        }
        assertNotNull(QrInput(QrType.SMS, "+258841234567", mapOf("message" to "a".repeat(1025))).error())
        assertNotNull(QrInput(QrType.EMAIL, "ana@example.com", mapOf("body" to "a".repeat(2049))).error())
    }
}
