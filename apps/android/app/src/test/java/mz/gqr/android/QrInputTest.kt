package mz.gqr.android

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mz.gqr.android.data.remote.HttpQrGateway
import mz.gqr.android.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class QrInputTest {
    @Test fun parsesActualGatewayTemplates() {
        val templates = HttpQrGateway.parseTemplates("""[{"id":"classic","name":"Clássico","style":{"modules":{"shape":"square","color":"#000000"},"background":{"color":"#FFFFFF"}}},{"id":"rounded","name":"Arredondado","style":{"modules":{"shape":"rounded","color":"#183A59"},"background":{"color":"#FFFFFF"}}}]""")
        assertEquals(2, templates.size)
        assertEquals("rounded", templates[1].style.shape)
        assertEquals("#183A59", templates[1].style.foreground)
    }
    @Test fun validatesLinkAndText() {
        assertNull(QrInput(QrType.LINK, " https://example.com/path ").error())
        assertNotNull(QrInput(QrType.LINK, "example.com").error())
        assertNotNull(QrInput(QrType.LINK, "https://").error())
        assertNotNull(QrInput(QrType.LINK, "ftp://example.com").error())
        assertNotNull(QrInput(QrType.TEXT, " ").error())
        assertNull(QrInput(QrType.TEXT, "Olá, Maputo!").error())
        assertNotNull(QrInput(QrType.TEXT, "a".repeat(2049)).error())
        assertNotNull(QrInput(QrType.WIFI, "rede").error())
    }

    @Test fun payloadMatchesContract() {
        val link = Json.parseToJsonElement(QrInput(QrType.LINK, "https://example.com").payload(QrFormat.PNG, true)).jsonObject
        assertEquals("url", link.getValue("type").jsonPrimitive.content)
        assertEquals("https://example.com", link.getValue("data").jsonObject.getValue("url").jsonPrimitive.content)
        val output = link.getValue("output").jsonObject
        assertEquals("png", output.getValue("format").jsonPrimitive.content)
        assertEquals("384", output.getValue("size").jsonPrimitive.content)
        val text = Json.parseToJsonElement(QrInput(QrType.TEXT, "Olá\nMundo").payload(QrFormat.SVG, false)).jsonObject
        assertEquals("text", text.getValue("type").jsonPrimitive.content)
        assertEquals("Olá\nMundo", text.getValue("data").jsonObject.getValue("text").jsonPrimitive.content)
        assertEquals("svg", text.getValue("output").jsonObject.getValue("format").jsonPrimitive.content)
        assertEquals("1024", text.getValue("output").jsonObject.getValue("size").jsonPrimitive.content)
    }

    @Test fun wifiOpenOmitsPasswordAndGeoUsesNumbers() {
        val wifi = QrInput(QrType.WIFI, "Rede", mapOf("security" to "nopass", "password" to "old"))
        assertNull(wifi.error())
        val data = Json.parseToJsonElement(wifi.payload(QrFormat.PNG, true)).jsonObject.getValue("data").jsonObject
        assertFalse(data.containsKey("password"))
        assertEquals("nopass", data.getValue("security").jsonPrimitive.content)
        val geo = QrInput(QrType.LOCATION, "-25.9", mapOf("longitude" to "32.6"))
        assertNull(geo.error())
        val coordinates = Json.parseToJsonElement(geo.payload(QrFormat.SVG, false)).jsonObject.getValue("data").jsonObject
        assertFalse(coordinates.getValue("latitude").jsonPrimitive.isString)
        assertNotNull(geo.copy(value = "91").error())
    }

    @Test fun allTypesAndStyleMapToContract() {
        val inputs = listOf(
            QrInput(QrType.LINK, "https://example.com"),
            QrInput(QrType.TEXT, "Olá"),
            QrInput(QrType.WIFI, "Rede", mapOf("password" to "test1234")),
            QrInput(QrType.CONTACT, "Pessoa", mapOf("email" to "person@example.com")),
            QrInput(QrType.EMAIL, "person@example.com"),
            QrInput(QrType.SMS, "+258840000000", mapOf("message" to "Olá")),
            QrInput(QrType.PHONE, "+258840000000"),
            QrInput(QrType.LOCATION, "-25.9", mapOf("longitude" to "32.6"))
        )
        for (input in inputs) {
            assertNull(input.error())
            val json = Json.parseToJsonElement(input.copy(style = QrStyle(shape = "dots", correction = "H")).payload(QrFormat.PNG, true)).jsonObject
            assertEquals(input.type.wireType, json.getValue("type").jsonPrimitive.content)
            assertEquals("dots", json.getValue("style").jsonObject.getValue("modules").jsonObject.getValue("shape").jsonPrimitive.content)
        }
    }
}
