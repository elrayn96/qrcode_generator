package mz.gqr.android

import kotlinx.serialization.json.*
import mz.gqr.android.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class UxV4Test {
    @Test fun internationalNumbersAndEmail() {
        val phone = ContactValidation.phone("+258 84 123 4567", "PT")
        assertEquals("MZ", phone.region)
        assertEquals("841234567", phone.national)
        assertEquals("+258841234567", phone.wire)
        assertEquals("+351912345678", ContactValidation.phone("912345678", "PT").wire)
        assertEquals("GB", ContactValidation.phone("+442079460123", "MZ").region)
        assertNull(ContactValidation.phone("84#123", "MZ").wire)
        assertNull(ContactValidation.phone("84", "MZ").wire)
        assertEquals("ana+qr@example.com", ContactValidation.email("ana+qr@example.com"))
        assertEquals("ana@xn--caf-dma.example", ContactValidation.email("ana@café.example"))
        for (bad in listOf("ana@","ana..x@example.com","ana @example.com","a@-example.com","a@localhost","a@x..com"))
            assertNull(bad, ContactValidation.email(bad))
    }
    @Test fun gradientLimitsAndOrder() {
        val middle = listOf("#111111","#222222","#333333","#444444","#555555","#666666")
        val style = QrStyle(gradientEnd = "#777777", extraGradientColors = middle)
        val input = QrInput(QrType.TEXT, "V4", style = style)
        assertNull(input.error())
        val modules = Json.parseToJsonElement(input.payload(QrFormat.PNG,true)).jsonObject
            .getValue("style").jsonObject.getValue("modules").jsonObject
        val stops = modules.getValue("gradient").jsonObject.getValue("stops").jsonArray
        assertEquals(8, stops.size)
        assertEquals("#111111", stops[1].jsonObject.getValue("color").jsonPrimitive.content)
        assertEquals("1.0", stops.last().jsonObject.getValue("position").jsonPrimitive.content)
        assertNotNull(input.copy(style = style.copy(extraGradientColors = middle + "#888888")).error())
        val solid = input.copy(style = style.copy(gradientEnabled = false))
        assertFalse(solid.payload(QrFormat.PNG,true).contains("\"gradient\""))
        assertEquals(8, solid.style.gradientColors().size)
    }
    @Test fun jpegMediaTypeAndIntegerPaddingContract() {
        val style = QrStyle(logoBase64 = "YWJj", logoMime = "image/jpeg", correction = "H", logoPadding = 1)
        val payload = QrInput(QrType.TEXT,"Teste",style = style).payload(QrFormat.PNG,false)
        val logo = Json.parseToJsonElement(payload).jsonObject.getValue("style").jsonObject.getValue("logo").jsonObject
        assertEquals("image/jpeg", logo.getValue("mediaType").jsonPrimitive.content)
        assertEquals(1, logo.getValue("padding").jsonPrimitive.int)
    }
}
