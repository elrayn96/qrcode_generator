package mz.gqr.android

import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import mz.gqr.android.data.local.QrExports
import mz.gqr.android.data.remote.QrImage
import mz.gqr.android.domain.model.QrFormat
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class MediaStoreExportTest {
    @Test fun savesAndVerifiesPngAndSvg() = runBlocking {
        assumeTrue(Build.VERSION.SDK_INT >= 29)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // Disposable fixture images for storage verification only, not generated QR.
        val png = ByteArrayOutputStream().also { out ->
            Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, out)
        }.toByteArray()
        val svg = """<svg xmlns="http://www.w3.org/2000/svg" width="32" height="32"><rect width="32" height="32"/></svg>""".toByteArray()
        for ((format, bytes) in listOf(QrFormat.PNG to png, QrFormat.SVG to svg)) {
            val record = QrExports.save(context, QrImage(format, bytes), 32)
            val uri = Uri.parse(record.uri)
            try {
                assertArrayEquals(bytes, context.contentResolver.openInputStream(uri)!!.use { it.readBytes() })
                assertEquals(format.mime, context.contentResolver.getType(uri))
            } finally { context.contentResolver.delete(uri, null, null) }
        }
    }
}
