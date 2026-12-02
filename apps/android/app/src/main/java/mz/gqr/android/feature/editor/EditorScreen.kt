package mz.gqr.android.feature.editor

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mz.gqr.android.R
import mz.gqr.android.core.designsystem.GqrIcon
import mz.gqr.android.data.remote.QrImage
import mz.gqr.android.domain.model.QrFormat
import mz.gqr.android.domain.model.QrType

private fun QrType.icon(): Int = when (this) {
    QrType.LINK -> R.drawable.ic_link
    QrType.TEXT -> R.drawable.ic_text
    QrType.WIFI -> R.drawable.ic_wifi
    QrType.CONTACT -> R.drawable.ic_contact
    QrType.EMAIL -> R.drawable.ic_email
    QrType.SMS -> R.drawable.ic_sms
    QrType.PHONE -> R.drawable.ic_phone
    QrType.LOCATION -> R.drawable.ic_location
}

@Composable
fun EditorScreen(editor: EditorViewModel, onBack: () -> Unit) {
    val state by editor.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saveMessage by remember { mutableStateOf<String?>(null) }
    var saveError by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var savedFile by remember { mutableStateOf<Pair<Uri, QrFormat>?>(null) }
    fun save(uri: Uri?) {
        val image = editor.takeSave()
        if (uri == null || image == null) return
        saving = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = context.contentResolver
                    resolver.openOutputStream(uri, "wt")?.use { it.write(image.bytes) }
                        ?: error("Não foi possível abrir o ficheiro.")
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
            }
            saving = false
            saveError = result.isFailure
            saveMessage = if (result.isSuccess) "Ficheiro ${image.format.extension.uppercase()} guardado e verificado."
                else "Não foi possível guardar e verificar o ficheiro. Tenta novamente."
            savedFile = if (result.isSuccess) uri to image.format else null
        }
    }
    val pngPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png"), ::save)
    val svgPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/svg+xml"), ::save)
    val decoded by produceState<Pair<QrImage, android.graphics.Bitmap?>?>(null, state.preview) {
        value = null
        val image = state.preview ?: return@produceState
        value = image to withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(image.bytes, 0, image.bytes.size) }
    }
    val bitmap = decoded?.takeIf { it.first === state.preview }?.second
    val validation = state.input.error()
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { GqrIcon(R.drawable.ic_back, description = "Voltar") }
            Column(Modifier.weight(1f)) {
                Text("Criar código QR", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Escolhe o conteúdo e personaliza a tua criação.", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text("Tipo de QR", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        QrType.entries.chunked(2).forEach { group ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                group.forEach { type ->
                    FilterChip(
                        selected = state.input.type == type, onClick = { editor.selectType(type) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        label = { Text(type.title) },
                        leadingIcon = { GqrIcon(type.icon(), Modifier.size(20.dp)) }
                    )
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Conteúdo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (state.input.type.supported) {
                    OutlinedTextField(
                        value = state.input.value, onValueChange = editor::update,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (state.input.type == QrType.LINK) "Endereço do site" else "Texto do QR") },
                        singleLine = state.input.type == QrType.LINK,
                        minLines = if (state.input.type == QrType.TEXT) 3 else 1,
                        isError = state.input.value.isNotEmpty() && validation != null,
                        supportingText = { Text(validation ?: "Conteúdo válido") }
                    )
                } else {
                    Text("Este tipo ainda não está disponível.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    GqrIcon(R.drawable.ic_preview, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Pré-visualização", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.widthIn(max = 280.dp).fillMaxWidth().aspectRatio(1f)
                    .background(Color.White, RoundedCornerShape(12.dp)).padding(12.dp),
                    contentAlignment = Alignment.Center) {
                    val current = bitmap
                    when {
                        state.loading -> CircularProgressIndicator()
                        current != null && state.preview != null -> Image(current.asImageBitmap(), "Código QR gerado pelo Gateway",
                            Modifier.fillMaxSize())
                        state.preview != null && decoded?.first === state.preview ->
                            Text("Não foi possível apresentar a imagem.", color = mz.gqr.android.core.designsystem.QrOnWhite)
                        else -> Text("Sem pré-visualização", color = mz.gqr.android.core.designsystem.QrOnWhite)
                    }
                }
                Button(onClick = { editor.refresh() }, enabled = validation == null && !state.loading && !state.exporting,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    GqrIcon(R.drawable.ic_generate, Modifier.size(20.dp), tint = LocalContentColor.current)
                    Spacer(Modifier.width(8.dp))
                    Text("Actualizar QR")
                }
            }
        }
        state.error?.let { StatusMessage(it, true) }
        Text("Exportar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QrFormat.entries.forEach { format ->
                OutlinedButton(onClick = { editor.generate(format) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    enabled = state.preview != null && bitmap != null && !state.loading && !state.exporting && !saving) {
                    GqrIcon(R.drawable.ic_generate, Modifier.size(18.dp), tint = LocalContentColor.current)
                    Spacer(Modifier.width(4.dp))
                    Text(format.extension.uppercase())
                }
            }
        }
        if (state.exporting || saving) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.export?.let { image ->
            Button(onClick = {
                if (editor.beginSave() != null) {
                    saveMessage = null
                    savedFile = null
                    val name = "gen-qr.${image.format.extension}"
                    if (image.format == QrFormat.PNG) pngPicker.launch(name) else svgPicker.launch(name)
                }
            }, enabled = !saving, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                GqrIcon(R.drawable.ic_download, Modifier.size(20.dp), tint = LocalContentColor.current)
                Spacer(Modifier.width(8.dp))
                Text("Guardar ${image.format.extension.uppercase()}")
            }
        }
        saveMessage?.let { StatusMessage(it, saveError) }
        savedFile?.let { (uri, format) ->
            OutlinedButton(onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = format.mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData = android.content.ClipData.newRawUri("Gen QR", uri)
                }
                context.startActivity(Intent.createChooser(intent, "Partilhar código QR"))
            }) {
                GqrIcon(R.drawable.ic_share, Modifier.size(20.dp), tint = LocalContentColor.current)
                Spacer(Modifier.width(8.dp))
                Text("Partilhar ficheiro guardado")
            }
        }
        Text("Nesta iteração: Link e Texto, tamanho de exportação 1024 px, margem 4 e correcção M. Personalização avançada pendente.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun StatusMessage(message: String, error: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val tint = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        GqrIcon(if (error) R.drawable.ic_error else R.drawable.ic_success, Modifier.size(22.dp), tint = tint)
        Text(message, color = tint, style = MaterialTheme.typography.bodyMedium)
    }
}
