package mz.gqr.android

import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mz.gqr.android.data.remote.*
import mz.gqr.android.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class QrGatewayTest {
    private val input = QrInput(QrType.TEXT, "Olá")
    private val svg = """<svg xmlns="http://www.w3.org/2000/svg" width="128" height="128"><rect width="128" height="128"/></svg>"""

    @Test fun acceptsOnlyConfiguredSchemes() {
        assertNotNull(HttpQrGateway.validatedBase("http://127.0.0.1:8080", true))
        assertNotNull(HttpQrGateway.validatedBase("http://192.168.1.25:8080", true))
        assertNull(HttpQrGateway.validatedBase("http://example.com", true))
        assertNull(HttpQrGateway.validatedBase("http://127.0.0.1:8080", false))
        assertNotNull(HttpQrGateway.validatedBase("https://example.com", false))
        assertNull(HttpQrGateway.validatedBase("https://example.com/path", false))
    }

    @Test fun validatesFileContents() {
        val stream = ByteArrayOutputStream()
        ImageIO.write(BufferedImage(128, 128, BufferedImage.TYPE_INT_RGB), "png", stream)
        val png = stream.toByteArray()
        assertTrue(HttpQrGateway.validImage(QrFormat.PNG, png))
        assertFalse(HttpQrGateway.validImage(QrFormat.PNG, png.copyOf(40)))
        assertTrue(HttpQrGateway.validImage(QrFormat.SVG, svg.toByteArray()))
        assertFalse(HttpQrGateway.validImage(QrFormat.SVG, "<html/>".toByteArray()))
    }

    @Test fun exportSvgReturnsActualBytes() = runTest {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse.Builder().code(200).addHeader("Content-Type", "image/svg+xml").body(svg).build())
            val client = HttpQrGateway(server.url("/").toString(), true)
            val result = client.render(input, QrFormat.SVG, false)
            assertArrayEquals(svg.toByteArray(), result.bytes)
            assertEquals("/v1/qr/generate", server.takeRequest().url.encodedPath)
        }
    }

    @Test fun handlesHttpAndWrongMime() = runTest {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse.Builder().code(429).body("quota").build())
            server.enqueue(MockResponse.Builder().code(200).addHeader("Content-Type", "text/html").body("wrong").build())
            val client = HttpQrGateway(server.url("/").toString(), true)
            assertTrue(expectFailure { client.render(input, QrFormat.PNG, true) }.contains("Limite"))
            assertTrue(expectFailure { client.render(input, QrFormat.PNG, true) }.contains("Formato"))
        }
    }

    private suspend fun expectFailure(block: suspend () -> Unit): String {
        try { block() } catch (e: GatewayException) { return e.message.orEmpty() }
        throw AssertionError("Expected GatewayException")
    }
}
