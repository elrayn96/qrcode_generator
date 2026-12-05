package mz.gqr.android.data.local

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import mz.gqr.android.data.remote.QrImage
import mz.gqr.android.domain.model.QrFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Serializable
data class ExportFile(val uri: String, val name: String, val format: QrFormat, val size: Int, val date: Long, val destination: String)

object QrExports {
    fun name(format: QrFormat, now: Long = System.currentTimeMillis()): String =
        "GenQR_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date(now))}_${UUID.randomUUID().toString().take(8)}.${format.extension}"

    @androidx.annotation.RequiresApi(29)
    suspend fun save(context: Context, image: QrImage, size: Int): ExportFile = withContext(Dispatchers.IO) {
        require(Build.VERSION.SDK_INT >= 29)
        val resolver = context.contentResolver
        val name = name(image.format)
        val path = if (image.format == QrFormat.PNG) "${Environment.DIRECTORY_PICTURES}/Gen QR" else "${Environment.DIRECTORY_DOWNLOADS}/Gen QR"
        val collection = if (image.format == QrFormat.PNG) MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            else MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, image.format.mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, path)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }) ?: error("Não foi possível criar o ficheiro.")
        var published = false
        try {
            writeAndVerify(context, uri, image)
            check(resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null) == 1)
            published = true
            ExportFile(uri.toString(), name, image.format, size, System.currentTimeMillis(), path)
        } finally {
            if (!published) runCatching { resolver.delete(uri, null, null) }
        }
    }

    fun writeAndVerify(context: Context, uri: Uri, image: QrImage) {
        val resolver = context.contentResolver
        resolver.openOutputStream(uri, "wt")?.use { it.write(image.bytes) } ?: error("Não foi possível escrever o ficheiro.")
        resolver.openInputStream(uri)?.use { stream ->
            val buffer = ByteArray(8192)
            var offset = 0
            while (true) {
                val count = stream.read(buffer)
                if (count == -1) break
                require(offset + count <= image.bytes.size)
                for (index in 0 until count) require(buffer[index] == image.bytes[offset + index])
                offset += count
            }
            require(offset == image.bytes.size)
        } ?: error("Não foi possível verificar o ficheiro.")
    }
    fun open(context: Context, file: ExportFile) {
        val uri = Uri.parse(file.uri)
        context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, file.format.mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }
    fun share(context: Context, file: ExportFile) {
        val uri = Uri.parse(file.uri)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = file.format.mime; putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = android.content.ClipData.newRawUri("Gen QR", uri)
        }
        context.startActivity(Intent.createChooser(intent, "Partilhar código QR"))
    }
}
