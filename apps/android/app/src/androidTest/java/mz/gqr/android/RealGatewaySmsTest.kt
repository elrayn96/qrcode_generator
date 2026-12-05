package mz.gqr.android

import android.graphics.BitmapFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.runBlocking
import mz.gqr.android.data.remote.HttpQrGateway
import mz.gqr.android.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

class RealGatewaySmsTest {
    private fun requireGateway() {
        assumeTrue("Requer Gateway real e argumento gqrRealGateway=true",
            InstrumentationRegistry.getArguments().getString("gqrRealGateway") == "true")
    }
    private fun decode(bytes: ByteArray): String {
        val bitmap = requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(bitmap.width, bitmap.height, pixels)))).text
            .also { bitmap.recycle() }
    }
    @Test fun independentlyDecodesRealSmsQr() = runBlocking {
        requireGateway()
        val message = "Olá, José!\nCafé: 100% & mais."
        val phone = "+258840000000"
        val input = QrInput(QrType.SMS, phone, mapOf("message" to message))
        val result = HttpQrGateway(BuildConfig.GATEWAY_URL, BuildConfig.DEBUG).render(input, QrFormat.PNG, false)
        assertEquals("SMSTO:$phone:$message", decode(result.bytes))
    }
    @Test fun independentlyDecodesLongSms() = runBlocking {
        requireGateway()
        val gateway = HttpQrGateway(BuildConfig.GATEWAY_URL, BuildConfig.DEBUG)
        val phone = "+258841234567"
        for (length in listOf(20, 50, 100, 250, 500, 1000)) {
            val message = "á🙂\n" + "a".repeat(length - 3)
            val input = QrInput(QrType.SMS, phone, mapOf("message" to message))
            assertEquals("SMSTO:$phone:$message", decode(gateway.render(input, QrFormat.PNG, false).bytes))
        }
    }

    @Test fun independentlyDecodesEmailWithStyles() = runBlocking {
        requireGateway()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val brand = mz.gqr.android.core.designsystem.brandLogoBase64(context)
        val logoBitmap = android.graphics.Bitmap.createBitmap(32, 32, android.graphics.Bitmap.Config.ARGB_8888)
        logoBitmap.eraseColor(android.graphics.Color.rgb(55, 19, 109))
        val ownLogo = java.io.ByteArrayOutputStream().use {
            check(logoBitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
            android.util.Base64.encodeToString(it.toByteArray(), android.util.Base64.NO_WRAP)
        }
        logoBitmap.recycle()
        val styles = listOf(QrStyle(), QrStyle(foreground = "#37136D"),
            QrStyle(gradientEnd = "#6D28D9"), QrStyle(frameColor = "#37136D"),
            QrStyle(correction = "H", logoBase64 = brand),
            QrStyle(correction = "H", logoBase64 = ownLogo),
            QrStyle(correction = "L"), QrStyle(correction = "Q"), QrStyle(correction = "H"))
        val gateway = HttpQrGateway(BuildConfig.GATEWAY_URL, BuildConfig.DEBUG)
        val message = "á🙂\n" + "a".repeat(97)
        val encoded = java.net.URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        for (style in styles) {
            val input = QrInput(QrType.EMAIL, "ana@example.com", mapOf("body" to message), style)
            val qr = gateway.render(input, QrFormat.PNG, false)
            assertEquals("mailto:ana@example.com?body=$encoded", decode(qr.bytes))
        }
    }

    @Test fun independentlyDecodesBrandedGradient() = runBlocking {
        requireGateway()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val logo = mz.gqr.android.core.designsystem.brandLogoBase64(context)
        val input = QrInput(QrType.TEXT, "Gen QR · leitura de teste",
            style = QrStyle(foreground = "#37136D", gradientEnd = "#6D28D9", correction = "H", logoBase64 = logo))
        val result = HttpQrGateway(BuildConfig.GATEWAY_URL, BuildConfig.DEBUG).render(input, QrFormat.PNG, false)
        assertEquals(input.value, decode(result.bytes))
    }
}
