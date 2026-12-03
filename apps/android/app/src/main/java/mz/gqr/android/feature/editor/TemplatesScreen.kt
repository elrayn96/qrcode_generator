package mz.gqr.android.feature.editor

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mz.gqr.android.BuildConfig
import mz.gqr.android.data.remote.HttpQrGateway
import mz.gqr.android.data.remote.QrTemplate
import mz.gqr.android.domain.model.*

@Composable
fun TemplatesScreen(onApply: (QrStyle) -> Unit) {
    val gateway = remember { HttpQrGateway(BuildConfig.GATEWAY_URL, BuildConfig.DEBUG) }
    var attempt by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var entries by remember { mutableStateOf<List<Pair<QrTemplate, android.graphics.Bitmap>>>(emptyList()) }
    LaunchedEffect(attempt) {
        loading = true
        error = null
        entries = emptyList()
        try {
            val templates = gateway.templates()
            for (template in templates) {
                val image = gateway.render(QrInput(QrType.TEXT, "Gen QR", style = template.style), QrFormat.PNG, true)
                val bitmap = withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(image.bytes, 0, image.bytes.size) }
                    ?: throw IllegalStateException("Miniatura inválida")
                entries = entries + (template to bitmap)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: "Não foi possível carregar os modelos."
        } finally { loading = false }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Modelos", style = MaterialTheme.typography.headlineSmall)
        Text("Estilos do Gateway com miniaturas do conteúdo de exemplo Gen QR.")
        if (loading) CircularProgressIndicator()
        error?.let { Text(it, color = MaterialTheme.colorScheme.error); OutlinedButton({ attempt++ }) { Text("Tentar novamente") } }
        if (!loading && error == null && entries.isEmpty()) Text("Não existem modelos compatíveis.")
        entries.forEach { (template, bitmap) ->
            Card(onClick = { onApply(template.style) }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Image(bitmap.asImageBitmap(), "QR de exemplo", Modifier.size(96.dp))
                    Column(Modifier.weight(1f)) {
                        Text(template.name, style = MaterialTheme.typography.titleMedium)
                        Text("Aplicar estilo")
                    }
                }
            }
        }
    }
}
