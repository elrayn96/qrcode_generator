package mz.gqr.android.feature.editor

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import mz.gqr.android.BuildConfig
import mz.gqr.android.R
import mz.gqr.android.data.remote.HttpQrGateway
import mz.gqr.android.data.remote.QrTemplate
import mz.gqr.android.domain.model.*

private data class GalleryItem(val template: QrTemplate, val category: String)
private val thumbnails = object : android.util.LruCache<QrStyle, android.graphics.Bitmap>(8 * 1024 * 1024) {
    override fun sizeOf(key: QrStyle, value: android.graphics.Bitmap) = value.byteCount
}

private fun curated(logo: String): List<GalleryItem> {
    fun item(id: String, name: String, category: String, style: QrStyle) = GalleryItem(QrTemplate(id, name, style), category)
    return listOf(
        item("local-min", "Minimalista", "Simples", QrStyle(foreground = "#252525", shape = "dots")),
        item("local-brand", "Gen QR Violeta", "Marca", QrStyle(foreground = "#6D28D9", shape = "rounded")),
        item("local-logo", "Gen QR com logótipo", "Marca", QrStyle(foreground = "#37136D", correction = "H", logoBase64 = logo)),
        item("local-original", "Gen QR Original", "Marca", QrStyle(foreground = "#37136D", gradientEnd = "#6D28D9",
            eyeColor = "#37136D", eyeShape = "rounded", correction = "H", logoBase64 = logo)),
        item("local-amethyst", "Ametista", "Cores", QrStyle(foreground = "#5B21B6", background = "#F5F3FF", shape = "rounded")),
        item("local-sea", "Oceano", "Cores", QrStyle(foreground = "#075985", background = "#F0F9FF")),
        item("local-forest", "Floresta", "Cores", QrStyle(foreground = "#14532D", background = "#F0FDF4")),
        item("local-corp", "Corporativo", "Simples", QrStyle(foreground = "#172554", eyeColor = "#1E3A8A", eyeShape = "rounded")),
        item("local-night", "Noite", "Cores", QrStyle(foreground = "#1E1B4B", background = "#E0E7FF")),
        item("local-aurora", "Aurora", "Gradientes", QrStyle(foreground = "#075985", gradientMiddle = "#6D28D9",
            gradientEnd = "#9D174D", gradientType = "radial", shape = "rounded", eyeShape = "square", innerEyeShape = "dots")),
        item("local-deep", "Oceano Profundo", "Gradientes", QrStyle(foreground = "#172554", gradientEnd = "#0F766E",
            gradientAngle = 120, shape = "dots", eyeShape = "rounded", eyeColor = "#172554", innerEyeShape = "square")),
        item("local-neon", "Neon", "Cores", QrStyle(foreground = "#14532D", background = "#ECFCCB", shape = "dots",
            eyeShape = "rounded", innerEyeShape = "dots", innerEyeColor = "#166534")),
        item("local-executive", "Executivo", "Simples", QrStyle(foreground = "#172554", eyeShape = "square",
            innerEyeShape = "rounded", frameColor = "#172554", frameLabel = "SCAN ME")),
        item("local-sunset", "Pôr do Sol", "Gradientes", QrStyle(foreground = "#7C2D12", gradientMiddle = "#9A3412",
            gradientEnd = "#831843", gradientType = "radial", background = "#FFF7ED", shape = "rounded")),
        item("local-elegant", "Elegante", "Simples", QrStyle(foreground = "#4A044E", background = "#FDF4FF")),
        item("local-blue", "Gradiente Azul", "Gradientes", QrStyle(foreground = "#172554", gradientEnd = "#0369A1")),
        item("local-pink", "Gradiente Rosa", "Gradientes", QrStyle(foreground = "#831843", gradientEnd = "#6D28D9"))
    )
}

@Composable
fun TemplatesScreen(onApply: (QrStyle) -> Unit) {
    val context = LocalContext.current
    val gateway = remember { HttpQrGateway(BuildConfig.GATEWAY_URL, BuildConfig.DEBUG) }
    val local = remember {
        curated(context.resources.openRawResource(R.drawable.genqr_brand_symbol).use {
            android.util.Base64.encodeToString(it.readBytes(), android.util.Base64.NO_WRAP)
        })
    }
    val limiter = remember { Semaphore(2) }
    var attempt by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var catalog by remember { mutableStateOf<List<GalleryItem>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Todos") }
    LaunchedEffect(attempt) {
        loading = true
        error = null
        try {
            catalog = gateway.templates().map { GalleryItem(it, "Simples") }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            error = "Não foi possível actualizar o catálogo."
        } finally { loading = false }
    }
    val entries = (catalog + local).filter { (category == "Todos" || it.category == category) && it.template.name.contains(query, true) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text("Modelos", style = MaterialTheme.typography.headlineSmall)
            Text("Escolhe um estilo e torna-o teu.")
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Pesquisar modelos") }, singleLine = true)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Todos", "Simples", "Marca", "Cores", "Gradientes").forEach {
                    FilterChip(category == it, { category = it }, label = { Text(it) })
                }
            }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            error?.let { Text(it, color = MaterialTheme.colorScheme.error); OutlinedButton({ attempt++ }) { Text("Tentar novamente") } }
            if (!loading && entries.isEmpty()) Text("Não existem modelos para esta pesquisa.")
        }
        items(entries, key = { it.template.id }) { entry ->
            val template = entry.template
            var retry by remember { mutableIntStateOf(0) }
            var failed by remember { mutableStateOf(false) }
            val bitmap by produceState<android.graphics.Bitmap?>(thumbnails.get(template.style), template.style, retry, attempt) {
                failed = false
                value = thumbnails.get(template.style)
                if (value == null) try {
                    value = limiter.withPermit {
                        thumbnails.get(template.style) ?: run {
                            val image = gateway.render(QrInput(QrType.TEXT, "Gen QR", style = template.style), QrFormat.PNG, true)
                            val decoded = withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(image.bytes, 0, image.bytes.size) }
                                ?: throw IllegalStateException("Imagem inválida")
                            thumbnails.put(template.style, decoded)
                            decoded
                        }
                    }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { failed = true }
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.size(100.dp), contentAlignment = Alignment.Center) {
                        bitmap?.let { Image(it.asImageBitmap(), "Pré-visualização do modelo", Modifier.fillMaxSize()) }
                            ?: if (failed) Text("Indisponível") else CircularProgressIndicator()
                    }
                    Column(Modifier.weight(1f)) {
                        Text(template.name, style = MaterialTheme.typography.titleMedium)
                        Text(entry.category, style = MaterialTheme.typography.bodySmall)
                        if (failed) TextButton({ retry++ }) { Text("Tentar novamente") }
                        else TextButton(onClick = { onApply(template.style) }, enabled = bitmap != null) { Text("Aplicar estilo") }
                    }
                }
            }
        }
    }
}
