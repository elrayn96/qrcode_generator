package mz.gqr.android

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mz.gqr.android.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class QrInputTest {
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
}
