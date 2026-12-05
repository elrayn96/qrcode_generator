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

    @Test fun independentlyDecodesBrandedGradient() = runBlocking {
        requireGateway()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val logo = context.resources.openRawResource(R.drawable.genqr_brand_symbol).use {
            android.util.Base64.encodeToString(it.readBytes(), android.util.Base64.NO_WRAP)
        }
        val input = QrInput(QrType.TEXT, "Gen QR · leitura de teste",
            style = QrStyle(foreground = "#37136D", gradientEnd = "#6D28D9", correction = "H", logoBase64 = logo))
        val result = HttpQrGateway(BuildConfig.GATEWAY_URL, BuildConfig.DEBUG).render(input, QrFormat.PNG, false)
        assertEquals(input.value, decode(result.bytes))
    }
}
