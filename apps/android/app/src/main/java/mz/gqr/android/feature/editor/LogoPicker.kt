package mz.gqr.android.feature.editor

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mz.gqr.android.R
import mz.gqr.android.domain.model.QrStyle
import mz.gqr.android.domain.model.QrFormat
import mz.gqr.android.data.remote.HttpQrGateway
import java.io.ByteArrayOutputStream

internal data class SelectedLogo(val mime: String, val base64: String, val name: String)

internal suspend fun readLogo(context: Context, uri: Uri): SelectedLogo = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val limit = 512 * 1024
    val bytes = resolver.openInputStream(uri)?.use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count == -1) break
            require(output.size() + count <= limit) { "Imagem superior a 512 KiB." }
            output.write(buffer, 0, count)
        }
        output.toByteArray()
    } ?: error("Imagem indisponível.")
    val png = bytes.size >= 20 && bytes.take(8).map { it.toInt() and 255 } == listOf(137,80,78,71,13,10,26,10) &&
        bytes.takeLast(12).map { it.toInt() and 255 } == listOf(0,0,0,0,73,69,78,68,174,66,96,130)
    val jpeg = bytes.size >= 4 && bytes[0] == 0xff.toByte() && bytes[1] == 0xd8.toByte() &&
        bytes[bytes.lastIndex-1] == 0xff.toByte() && bytes.last() == 0xd9.toByte()
    require(png || jpeg) { "Selecciona PNG ou JPEG íntegro." }
    if (png) {
        require(HttpQrGateway.validImage(QrFormat.PNG, bytes)) { "PNG danificado." }
        val data = java.nio.ByteBuffer.wrap(bytes)
        data.position(8)
        while (data.remaining() >= 12) {
            val length = data.int
            val type = data.int
            require(type != 0x6163544c) { "Imagens animadas não são suportadas." }
            data.position(data.position() + length + 4)
        }
    }
    val mime = if (png) "image/png" else "image/jpeg"
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    require(bounds.outMimeType == mime && bounds.outWidth in 1..2048 && bounds.outHeight in 1..2048) { "Formato ou dimensões inválidos (máximo 2048 px)." }
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: error("Imagem ilegível.")
    decoded.recycle()
    val name = runCatching { resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    } }.getOrNull() ?: if (png) "imagem.png" else "imagem.jpg"
    SelectedLogo(mime, Base64.encodeToString(bytes, Base64.NO_WRAP), name.take(120))
}

@Composable
internal fun LogoControls(style: QrStyle, change: (QrStyle) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestStyle by rememberUpdatedState(style)
    val latestChange by rememberUpdatedState(change)
    var loading by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            loading = true
            problem = null
            try {
                val logo = readLogo(context, uri)
                latestChange(latestStyle.copy(logoBase64 = logo.base64, logoMime = logo.mime, logoName = logo.name, correction = "H"))
            } catch (e: CancellationException) { throw e }
            catch (e: IllegalArgumentException) { problem = e.message?.takeIf { it.length < 160 } ?: "Imagem inválida." }
            catch (_: Exception) { problem = "Não foi possível ler a imagem." }
            finally { loading = false }
        }
    }
    val thumbnail by produceState<android.graphics.Bitmap?>(null, style.logoBase64) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                val bytes = Base64.decode(style.logoBase64.orEmpty(), Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = 4 })
            }.getOrNull()
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        thumbnail?.let { Image(it.asImageBitmap(), "Logótipo escolhido", Modifier.size(52.dp)) }
        Column(Modifier.weight(1f)) {
            Text(style.logoName ?: if (style.logoBase64 != null) "Logótipo seleccionado" else "Sem logótipo")
            Text("PNG/JPEG · 512 KiB · até 2048 px", style = MaterialTheme.typography.bodySmall)
        }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !loading) {
            Text(if (style.logoBase64 == null) "Escolher" else "Substituir")
        }
        TextButton(onClick = {
            val logo = context.resources.openRawResource(R.drawable.genqr_brand_symbol).use { Base64.encodeToString(it.readBytes(), Base64.NO_WRAP) }
            change(style.copy(logoBase64 = logo, logoMime = "image/png", logoName = "Gen QR", correction = "H"))
        }, enabled = !loading) { Text("Gen QR") }
        TextButton(onClick = { change(style.copy(logoBase64 = null, logoName = null, logoMime = "image/png")) },
            enabled = style.logoBase64 != null && !loading) { Text("Remover") }
    }
    if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
    problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}
