package mz.gqr.android

import kotlinx.serialization.json.*
import mz.gqr.android.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class UxV3Test {
    @Test fun smartLinks() {
        assertEquals("https://google.com", SmartLink.normalize("google.com"))
        assertEquals("https://github.com/elrayn96", SmartLink.normalize("github.com/elrayn96"))
        assertEquals("https://example.com:8443/a?x=1#b", SmartLink.normalize("example.com:8443/a?x=1#b"))
        assertEquals("http://localhost:8080/a", SmartLink.normalize("http://localhost:8080/a"))
        assertEquals("https://xn--caf-dma.example", SmartLink.normalize("café.example"))
        assertNull(SmartLink.normalize("texto aleatório"))
        assertNull(SmartLink.normalize("localhost"))
        assertNull(SmartLink.normalize("javascript:alert(1)"))
        assertNull(SmartLink.normalize("https://user@example.com"))
        assertNull(SmartLink.normalize("https://example.com:99999"))
    }
    @Test fun radialGradientIndependentEyesAndFrame() {
        val style = QrStyle(gradientEnd = "#581C87", gradientMiddle = "#075985", gradientType = "radial",
            eyeShape = "rounded", innerEyeShape = "dots", eyeColor = "#183A59", innerEyeColor = "#37136D",
            frameColor = "#172554", frameLabel = "Gen QR", framePosition = "top")
        val input = QrInput(QrType.TEXT, "Gen QR", style = style)
        val parsed = Json.parseToJsonElement(input.payload(QrFormat.PNG, false)).jsonObject.getValue("style").jsonObject
        val gradient = parsed.getValue("modules").jsonObject.getValue("gradient").jsonObject
        assertEquals("radial", gradient.getValue("type").jsonPrimitive.content)
        assertEquals(3, gradient.getValue("stops").jsonArray.size)
        assertFalse(gradient.containsKey("angle"))
        assertEquals("dots", parsed.getValue("eyes").jsonObject.getValue("inner").jsonObject.getValue("shape").jsonPrimitive.content)
        assertEquals("Gen QR", parsed.getValue("frame").jsonObject.getValue("label").jsonPrimitive.content)
    }
}
