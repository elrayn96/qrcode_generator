package mz.gqr.android.core.preferences

import android.content.Intent
import android.net.Uri
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import mz.gqr.android.data.local.QrExports
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import mz.gqr.android.BuildConfig
import mz.gqr.android.domain.model.QrFormat

@Composable
fun ProfileScreen(prefs: AppPreferences, store: LocalPreferences) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var error by remember { mutableStateOf(false) }
    var confirmation by remember { mutableStateOf<String?>(null) }
    var policy by remember { mutableStateOf(false) }
    var licenses by remember { mutableStateOf(false) }
    fun write(action: suspend () -> Unit) {
        scope.launch {
            try { action(); error = false }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = true }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Perfil e definições", style = MaterialTheme.typography.headlineSmall)
        if (error) Text("Não foi possível guardar a preferência.", color = MaterialTheme.colorScheme.error)
        SettingsCard("Aparência") {
            listOf("system" to "Tema do sistema", "light" to "Tema claro", "dark" to "Tema escuro").forEach { (id, name) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(prefs.theme == id, { write { store.theme(id) } }); Text(name)
                }
            }
        }
        SettingsCard("Preferências") {
            Text("Idioma: Português")
            Text("Formato preferido")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QrFormat.entries.forEach { f -> FilterChip(prefs.format == f, { write { store.format(f) } }, label = { Text(f.name) }) }
            }
            Text("Tamanho predefinido")
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(512, 1024, 2048).forEach { n -> FilterChip(prefs.size == n, { write { store.size(n) } }, label = { Text(n.toString()) }) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(prefs.automaticPreview, { write { store.auto(it) } }); Spacer(Modifier.width(8.dp))
                Text("Pré-visualização automática")
            }
        }
        SettingsCard("Privacidade e dados") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(prefs.historyEnabled, { if (it) confirmation = "enable" else confirmation = "disable" })
                Spacer(Modifier.width(8.dp)); Text("Histórico opcional")
            }
            Text("Apenas texto e links adicionados manualmente. Nenhum contacto, número, palavra-passe ou localização é guardado no histórico.")
            OutlinedButton(onClick = { confirmation = "clear" }, enabled = prefs.history.isNotEmpty()) { Text("Limpar histórico") }
            TextButton(onClick = { policy = true }) { Text("Política de privacidade (local)") }
        }
        SettingsCard("Sobre") {
            Text("Gen QR · ${BuildConfig.VERSION_NAME}")
            Text("Cria, personaliza e partilha códigos QR.")
            TextButton(onClick = { licenses = true }) { Text("Licenças de bibliotecas") }
            TextButton(onClick = {
                try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/elrayn96/qrcode_generator"))) }
                catch (_: android.content.ActivityNotFoundException) { error = true }
            }) { Text("Repositório oficial") }
        }
    }
    confirmation?.let { action ->
        AlertDialog(onDismissRequest = { confirmation = null }, title = { Text("Confirmar alteração") },
            text = { Text(when (action) {
                "enable" -> "Permitir guardar texto e links manualmente neste dispositivo? Não guardes dados confidenciais."
                "disable" -> "Desactivar e eliminar todos os registos locais?"
                else -> "Eliminar todos os registos locais?"
            }) }, dismissButton = { TextButton({ confirmation = null }) { Text("Cancelar") } },
            confirmButton = { TextButton({
                confirmation = null; write { when (action) {
                    "enable" -> store.enableHistory(true)
                    "disable" -> store.enableHistory(false)
                    else -> store.clearHistory()
                } }
            }) { Text("Confirmar") } })
    }
    if (policy) AlertDialog(onDismissRequest = { policy = false }, title = { Text("Privacidade") },
        text = { Text("O conteúdo do QR, incluindo a senha Wi-Fi e logótipos escolhidos, é enviado ao serviço remoto para gerar a imagem. A pesquisa usa o serviço de localização do dispositivo e o mapa usa OpenFreeMap (dados OpenStreetMap). A localização é solicitada apenas quando pedes. O histórico é opcional, local e não sincronizado; só guarda texto, links e respectivo estilo que escolhas guardar. Evita dados confidenciais. Podes eliminar o histórico em qualquer momento.") },
        confirmButton = { TextButton({ policy = false }) { Text("Fechar") } })
    if (licenses) AlertDialog(onDismissRequest = { licenses = false }, title = { Text("Licenças") },
        text = { Column {
            Text("Open Sans · Apache 2.0"); Text("Leaflet · BSD-2-Clause"); Text("Metadados libphonenumber · Apache 2.0")
            Text("AndroidX, Kotlin, OkHttp, Coil e ZXing · Apache 2.0")
        } }, confirmButton = { TextButton({ licenses = false }) { Text("Fechar") } })
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium); content()
        }
    }
}

@Composable
fun HistoryScreen(prefs: AppPreferences, store: LocalPreferences, onReuse: (HistoryEntry) -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var pending by remember { mutableStateOf<HistoryEntry?>(null) }
    var detail by remember { mutableStateOf<HistoryEntry?>(null) }
    var deleteFiles by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Histórico", style = MaterialTheme.typography.headlineSmall)
            if (!prefs.historyEnabled) Text("O histórico está desactivado. Podes activá-lo nas definições.")
            else if (prefs.history.isEmpty()) Text("Ainda não guardaste nenhum código.")
            if (error) Text("Não foi possível eliminar o registo.", color = MaterialTheme.colorScheme.error)
        }
        items(prefs.history, key = { it.id }) { entry ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        val thumb by produceState<android.graphics.Bitmap?>(null, entry.thumbnail) {
                            value = withContext(Dispatchers.Default) { runCatching {
                                val bytes = android.util.Base64.decode(entry.thumbnail.orEmpty(), android.util.Base64.DEFAULT)
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            }.getOrNull() }
                        }
                        thumb?.let { Image(it.asImageBitmap(), "QR guardado", Modifier.size(76.dp).background(Color.White)) }
                        Column(Modifier.weight(1f)) {
                            Text(entry.type.title, style = MaterialTheme.typography.titleMedium)
                            Text(entry.content, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(entry.exports.map { it.format.name }.distinct().joinToString(" · ").ifBlank { "Sem exportações associadas" })
                            if (entry.modified > 0) Text(java.text.DateFormat.getDateInstance().format(java.util.Date(entry.modified)),
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row {
                        TextButton(onClick = { onReuse(entry) }) { Text("Reutilizar") }
                        TextButton(onClick = { detail = entry }) { Text("Exportações") }
                        TextButton(onClick = { deleteFiles = false; pending = entry }) { Text("Eliminar") }
                    }
                }
            }
        }
    }
    detail?.let { entry ->
        AlertDialog(onDismissRequest = { detail = null }, title = { Text("Exportações") },
            text = { Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                if (entry.exports.isEmpty()) Text("Não existem ficheiros associados.")
                entry.exports.forEach { file ->
                    Text(file.name, style = MaterialTheme.typography.bodyMedium)
                    Text("${file.format.name} · ${file.size} px · ${file.destination}", style = MaterialTheme.typography.bodySmall)
                    Row {
                        TextButton(onClick = { try { QrExports.open(context, file) } catch (_: Exception) { error = true } }) { Text("Abrir") }
                        TextButton(onClick = { try { QrExports.share(context, file) } catch (_: Exception) { error = true } }) { Text("Partilhar") }
                    }
                }
            } }, confirmButton = { TextButton({ detail = null }) { Text("Fechar") } })
    }
    pending?.let { entry ->
        AlertDialog(onDismissRequest = { pending = null }, title = { Text("Eliminar registo?") },
            text = { Column {
                Text("O registo será removido. Os ficheiros exportados permanecem por defeito.")
                if (entry.exports.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(deleteFiles, { deleteFiles = it }); Text("Eliminar também os ficheiros exportados")
                }
            } },
            dismissButton = { TextButton({ pending = null }) { Text("Cancelar") } },
            confirmButton = { TextButton({
                pending = null
                scope.launch {
                    try {
                        val failed = if (deleteFiles) withContext(Dispatchers.IO) {
                            entry.exports.map { file ->
                                runCatching { context.contentResolver.delete(Uri.parse(file.uri), null, null) <= 0 }.getOrDefault(true)
                            }.any { it }
                        } else false
                        if (!failed) store.delete(entry.id)
                        error = failed
                    }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { error = true }
                }
            }) { Text("Eliminar") } })
    }
}
