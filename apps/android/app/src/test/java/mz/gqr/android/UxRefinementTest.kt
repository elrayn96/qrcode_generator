package mz.gqr.android

import kotlinx.serialization.json.*
import mz.gqr.android.domain.model.*
import mz.gqr.android.feature.editor.MapOrigin
import mz.gqr.android.feature.editor.MapPoint
import org.junit.Assert.*
import org.junit.Test

class UxRefinementTest {
    @Test fun normalizedPhoneAndSmsBody() {
        assertEquals("+258840000000", PhoneInput.normalize("+258 84 000-0000"))
        assertNull(PhoneInput.normalize("abc"))
        assertNull(PhoneInput.normalize("++258"))
        assertNull(PhoneInput.normalize("+0"))
        assertEquals("112", PhoneInput.normalize("112"))
        val message = "Olá, José!\nTexto: café & 100%"
        val sms = QrInput(QrType.SMS, "84 000 0000", mapOf("phoneWire" to "+258840000000", "message" to message))
        val data = Json.parseToJsonElement(sms.payload(QrFormat.PNG, true)).jsonObject.getValue("data").jsonObject
        assertEquals("+258840000000", data.getValue("phone").jsonPrimitive.content)
        assertEquals(message, data.getValue("message").jsonPrimitive.content)
        assertNotNull(sms.copy(fields = sms.fields + ("phoneWire" to "")).error())
    }
    @Test fun mapOriginAndCoordinates() {
        assertTrue(MapPoint(-25.9, 32.6).valid)
        assertFalse(MapPoint(Double.NaN, 32.6).valid)
        assertFalse(MapPoint(91.0, 0.0).valid)
        assertFalse(MapPoint(0.0, -181.0).valid)
        assertEquals("map.js", MapOrigin.asset("/map/map.js"))
        assertNull(MapOrigin.asset("/map/../map.js"))
        assertNull(MapOrigin.asset("/map/other.js"))
        assertTrue(MapOrigin.tile("/13/3500/890.png"))
        assertFalse(MapOrigin.tile("/13/3500/890.js"))
    }
    @Test fun gradientsAndLogoHaveExactContractFields() {
        val input = QrInput(QrType.TEXT, "Gen QR",
            style = QrStyle(gradientEnd = "#6D28D9", eyeColor = "#183A59", eyeShape = "rounded",
                correction = "H", logoBase64 = "YWJj"))
        val root = Json.parseToJsonElement(input.payload(QrFormat.PNG, false)).jsonObject
        val style = root.getValue("style").jsonObject
        val modules = style.getValue("modules").jsonObject
        assertFalse(modules.containsKey("color"))
        assertEquals(2, modules.getValue("gradient").jsonObject.getValue("stops").jsonArray.size)
        assertEquals("image/png", style.getValue("logo").jsonObject.getValue("mediaType").jsonPrimitive.content)
        assertEquals("H", root.getValue("options").jsonObject.getValue("errorCorrection").jsonPrimitive.content)
        assertNotNull(input.copy(style = input.style.copy(correction = "M")).error())
    }
}
