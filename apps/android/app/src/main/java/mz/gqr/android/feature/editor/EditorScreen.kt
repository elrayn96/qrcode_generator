package mz.gqr.android.feature.editor

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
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
import mz.gqr.android.domain.model.QrInput
import mz.gqr.android.data.local.ExportFile
import mz.gqr.android.data.local.QrExports

private data class ExportSnapshot(val input: QrInput, val id: String, val file: ExportFile, val thumbnail: String?)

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
fun EditorScreen(editor: EditorViewModel, onBack: () -> Unit, preferredFormat: QrFormat = QrFormat.PNG,
    historyEnabled: Boolean = false, onAddHistory: suspend (QrInput, String, ExportFile, String?) -> Unit = { _, _, _, _ -> }) {
    val state by editor.state.collectAsStateWithLifecycle()
    val automaticExport by editor.automaticExport.collectAsStateWithLifecycle()
    val savingAutomatic by editor.saving.collectAsStateWithLifecycle()
    val automaticFailure by editor.saveFailure.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saveMessage by remember { mutableStateOf<String?>(null) }
    var saveError by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var savedFile by remember { mutableStateOf<ExportFile?>(null) }
    var historyConfirm by remember { mutableStateOf<ExportSnapshot?>(null) }
    var expandedPreview by remember { mutableStateOf(false) }
    var newConfirm by remember { mutableStateOf(false) }
    var pendingLegacy by remember { mutableStateOf<Pair<QrInput, String>?>(null) }
    fun saved(file: ExportFile, input: QrInput, id: String, thumb: String?) {
        savedFile = file
        saveMessage = "Guardado em ${file.destination}: ${file.name}"
        saveError = false
        if (historyEnabled && input.type in listOf(QrType.LINK, QrType.TEXT)) {
            historyConfirm = ExportSnapshot(input, id, file, thumb)
        }
    }
    fun snapshotThumb(image: QrImage?): String? = image?.bytes?.let { bytes ->
        runCatching {
            val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
            val small = android.graphics.Bitmap.createScaledBitmap(original, 120, 120, false)
            val out = java.io.ByteArrayOutputStream()
            small.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            if (small !== original) small.recycle()
            original.recycle()
            android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
        }.getOrNull()
    }
    fun save(uri: Uri?) {
        val image = editor.takeSave()
        if (uri == null || image == null) return
        val snapshot = pendingLegacy ?: return
        val thumb = snapshotThumb(state.preview)
        saving = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    QrExports.writeAndVerify(context, uri, image)
                }
            }
            saving = false
            saveError = result.isFailure
            saveMessage = if (result.isSuccess) "Ficheiro ${image.format.extension.uppercase()} guardado e verificado."
                else "Não foi possível guardar e verificar o ficheiro. Tenta novamente."
            if (result.isSuccess) saved(ExportFile(uri.toString(), "GenQR.${image.format.extension}", image.format,
                snapshot.first.style.size, System.currentTimeMillis(), "localização escolhida"), snapshot.first, snapshot.second, thumb)
        }
    }
    val pngPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png"), ::save)
    val svgPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/svg+xml"), ::save)
    LaunchedEffect(state.export) {
                    if (Build.VERSION.SDK_INT >= 29) editor.saveAutomatically(context)
    }
    LaunchedEffect(automaticExport) {
        automaticExport?.let { result ->
            val thumb = withContext(Dispatchers.Default) { snapshotThumb(result.preview) }
            saved(result.file, result.input, result.id, thumb)
            editor.acknowledgeExport()
        }
    }
    LaunchedEffect(automaticFailure) {
        if (automaticFailure) {
            saveMessage = "Não foi possível guardar o ficheiro. Verifica o espaço disponível."
            saveError = true
            editor.acknowledgeFailure()
        }
    }
    val decoded by produceState<Pair<QrImage, android.graphics.Bitmap?>?>(null, state.preview) {
        value = null
        val image = state.preview ?: return@produceState
        value = image to withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(image.bytes, 0, image.bytes.size) }
    }
    val bitmap = decoded?.takeIf { it.first === state.preview }?.second
    val validation = state.input.error()
    Column(
        Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { GqrIcon(R.drawable.ic_back, description = "Voltar") }
            Column(Modifier.weight(1f)) {
                Text("Criar código QR", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Escolhe o conteúdo e personaliza a tua criação.", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = { newConfirm = true }, enabled = !saving && !savingAutomatic && !state.exporting) { Text("Novo") }
        }
        if (newConfirm) AlertDialog(onDismissRequest = { newConfirm = false }, title = { Text("Criar novo QR?") },
            text = { Text("Os rascunhos actuais serão substituídos. Os ficheiros guardados permanecem.") },
            dismissButton = { TextButton({ newConfirm = false }) { Text("Cancelar") } },
            confirmButton = { TextButton({ newConfirm = false; editor.newQr(); savedFile = null; saveMessage = null }) { Text("Começar") } })
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(18.dp)) {
            val keyboard = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(if (keyboard) 64.dp else 96.dp).background(Color.White, RoundedCornerShape(10.dp)).padding(6.dp),
                    contentAlignment = Alignment.Center) {
                    when {
                        state.loading -> CircularProgressIndicator(Modifier.size(28.dp))
                        bitmap != null -> Image(bitmap.asImageBitmap(), "Código QR", Modifier.fillMaxSize())
                        else -> GqrIcon(R.drawable.ic_qr_code, Modifier.size(44.dp), tint = mz.gqr.android.core.designsystem.QrOnWhite)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Pré-visualização", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(if (bitmap != null) "Pronto a exportar" else "Introduz conteúdo válido", style = MaterialTheme.typography.bodySmall)
                    Row {
                        IconButton(onClick = { editor.refresh() }, enabled = validation == null && !state.loading && !state.exporting && !saving) {
                            GqrIcon(R.drawable.ic_generate, description = "Actualizar QR")
                        }
                        IconButton(onClick = { expandedPreview = true }, enabled = bitmap != null) {
                            GqrIcon(R.drawable.ic_preview, description = "Expandir QR")
                        }
                    }
                }
            }
        }
        if (expandedPreview && bitmap != null) AlertDialog(onDismissRequest = { expandedPreview = false },
            title = { Text("Pré-visualização") },
            text = { Image(bitmap.asImageBitmap(), "Código QR ampliado", Modifier.fillMaxWidth().aspectRatio(1f).background(Color.White)) },
            confirmButton = { TextButton({ expandedPreview = false }) { Text("Fechar") } })
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.error?.let { StatusMessage(it, true) }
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
                ContentFields(state.input, editor)
                if (validation != null && (state.input.value.isNotBlank() || state.input.fields.any { (key, value) ->
                        key in setOf("password", "phone", "email", "message", "body", "subject", "longitude") && value.isNotBlank()
                    })) Text(validation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
        StyleControls(state.input.style, editor::updateStyle)
        Text("Exportar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(preferredFormat, QrFormat.entries.first { it != preferredFormat }).forEach { format ->
                OutlinedButton(onClick = { editor.generate(format) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    enabled = state.preview != null && bitmap != null && !state.loading && !state.exporting && !saving && !savingAutomatic) {
                    GqrIcon(R.drawable.ic_generate, Modifier.size(18.dp), tint = LocalContentColor.current)
                    Spacer(Modifier.width(4.dp))
                    Text(format.extension.uppercase())
                }
            }
        }
        if (state.exporting || saving || savingAutomatic) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (Build.VERSION.SDK_INT < 29) state.export?.let { image ->
            Button(onClick = {
                if (editor.beginSave() != null) {
                    pendingLegacy = state.input to editor.logicalId
                    saveMessage = null
                    savedFile = null
                    val name = QrExports.name(image.format)
                    if (image.format == QrFormat.PNG) pngPicker.launch(name) else svgPicker.launch(name)
                }
            }, enabled = !saving, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                GqrIcon(R.drawable.ic_download, Modifier.size(20.dp), tint = LocalContentColor.current)
                Spacer(Modifier.width(8.dp))
                Text("Guardar ${image.format.extension.uppercase()}")
            }
        }
        historyConfirm?.let { snapshot ->
            AlertDialog(onDismissRequest = { historyConfirm = null }, title = { Text("Guardar no histórico?") },
                text = { Text("O texto ou link, estilo e eventual logótipo ficarão neste dispositivo. Não guardes dados privados, senhas ou links confidenciais.") },
                dismissButton = { TextButton({ historyConfirm = null }) { Text("Cancelar") } },
                confirmButton = { TextButton({
                    historyConfirm = null
                    scope.launch {
                        try { onAddHistory(snapshot.input, snapshot.id, snapshot.file, snapshot.thumbnail); saveMessage = "Conteúdo guardado no histórico."; saveError = false }
                        catch (e: kotlinx.coroutines.CancellationException) { throw e }
                        catch (_: Exception) { saveMessage = "Não foi possível guardar o histórico."; saveError = true }
                    }
                }) { Text("Guardar") } })
        }
        saveMessage?.let { StatusMessage(it, saveError) }
        savedFile?.let { file ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    try { QrExports.open(context, file) } catch (_: Exception) { saveMessage = "Não foi possível abrir o ficheiro."; saveError = true }
                }) { Text("Abrir") }
            OutlinedButton(onClick = {
                try { QrExports.share(context, file) } catch (_: Exception) { saveMessage = "Não foi possível partilhar o ficheiro."; saveError = true }
            }) {
                GqrIcon(R.drawable.ic_share, Modifier.size(20.dp), tint = LocalContentColor.current)
                Spacer(Modifier.width(8.dp))
                Text("Partilhar ficheiro guardado")
            }
            }
        }
        Text("Confirma a leitura do código antes de o partilhar, especialmente com cores, gradientes ou logótipos.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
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
