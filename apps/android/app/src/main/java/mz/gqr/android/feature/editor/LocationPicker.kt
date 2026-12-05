package mz.gqr.android.feature.editor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import org.json.JSONArray
import java.io.ByteArrayInputStream
import java.util.Locale
import kotlin.coroutines.resume

internal data class MapPoint(val lat: Double, val lon: Double) {
    val valid get() = lat.isFinite() && lon.isFinite() && lat in -90.0..90.0 && lon in -180.0..180.0
}

internal object MapOrigin {
    const val host = "appassets.androidplatform.net"
    const val page = "https://appassets.androidplatform.net/map/index.html"
    private val assets = setOf("index.html", "map.css", "map.js", "leaflet.css", "leaflet.js",
        "images/layers.png", "images/layers-2x.png", "images/marker-icon.png", "images/marker-icon-2x.png", "images/marker-shadow.png")
    fun asset(path: String): String? = path.removePrefix("/map/").takeIf { path.startsWith("/map/") && it in assets }
    fun tile(path: String) = Regex("^/[0-9]{1,2}/[0-9]{1,7}/[0-9]{1,7}\\.png$").matches(path)
}

private interface PlaceSearch {
    suspend fun search(query: String): List<Address>
    suspend fun reverse(point: MapPoint): String?
}

@Suppress("DEPRECATION")
private class AndroidPlaceSearch(context: Context) : PlaceSearch {
    private val geocoder = Geocoder(context, Locale.getDefault())
    override suspend fun search(query: String): List<Address> = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) emptyList() else geocoder.getFromLocationName(query, 5).orEmpty()
    }
    override suspend fun reverse(point: MapPoint): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) null else geocoder.getFromLocation(point.lat, point.lon, 1)
            ?.firstOrNull()?.getAddressLine(0)
    }
}

@Suppress("MissingPermission")
private suspend fun currentPoint(context: Context): MapPoint? {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val provider = LocationManager.NETWORK_PROVIDER
    if (!manager.isProviderEnabled(provider)) return null
    if (Build.VERSION.SDK_INT >= 30) {
        return withTimeoutOrNull(15000) {
            suspendCancellableCoroutine { continuation ->
                val signal = CancellationSignal()
                continuation.invokeOnCancellation { signal.cancel() }
                manager.getCurrentLocation(provider, signal, context.mainExecutor) { location ->
                    if (continuation.isActive) continuation.resume(location?.let { MapPoint(it.latitude, it.longitude) })
                }
            }
        }
    }
    return manager.getLastKnownLocation(provider)?.takeIf { System.currentTimeMillis() - it.time in 0..120000 }
        ?.let { MapPoint(it.latitude, it.longitude) }
}

@Composable
internal fun LocationPicker(initial: MapPoint?, onCancel: () -> Unit, onConfirm: (MapPoint) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val geocoder = remember { AndroidPlaceSearch(context.applicationContext) }
    var point by remember { mutableStateOf(initial?.takeIf { it.valid } ?: MapPoint(-25.9692, 32.5732)) }
    var ready by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Address>>(emptyList()) }
    var address by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var searching by remember { mutableStateOf(false) }
    var locating by remember { mutableStateOf(false) }
    val web = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.domStorageEnabled = false
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.setSupportMultipleWindows(false)
            settings.userAgentString = "GenQR/0.1 (https://github.com/elrayn96/qrcode_generator)"
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                    val url = request.url
                    if (url.scheme == "https" && url.host == MapOrigin.host && url.port == -1 &&
                        url.query == null && request.method == "GET") {
                        val file = MapOrigin.asset(url.path.orEmpty())
                        if (file != null) {
                            val mime = when { file.endsWith(".html") -> "text/html"; file.endsWith(".js") -> "application/javascript"
                                file.endsWith(".css") -> "text/css"; else -> "image/png" }
                            return WebResourceResponse(mime, if (mime == "image/png") null else "UTF-8", context.assets.open("map/$file"))
                        }
                    }
                    if (!request.isForMainFrame && url.scheme == "https" && url.host == "tile.openstreetmap.org" &&
                        url.port == -1 && url.query == null && request.method == "GET" && MapOrigin.tile(url.path.orEmpty())) return null
                    return WebResourceResponse("text/plain", "UTF-8", 403, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                }
                override fun onPageFinished(view: WebView, url: String) {
                    if (url == MapOrigin.page) {
                        view.evaluateJavascript("typeof window.gqrCenter === 'function' && typeof window.gqrResize === 'function'") { result ->
                            ready = result == "true"
                            if (ready) {
                                view.evaluateJavascript("window.gqrResize();window.gqrMove(${point.lat},${point.lon})", null)
                            } else message = "Não foi possível inicializar o mapa. Usa coordenadas manuais."
                        }
                    }
                }
            }
            addOnLayoutChangeListener { view, l, t, r, b, oldL, oldT, oldR, oldB ->
                if (r-l > 0 && b-t > 0 && (r-l != oldR-oldL || b-t != oldB-oldT)) {
                    (view as WebView).post { view.evaluateJavascript("window.gqrResize && window.gqrResize()", null) }
                }
            }
            loadUrl(MapOrigin.page)
        }
    }
    DisposableEffect(web) { onDispose { web.stopLoading(); web.destroy() } }
    fun move(p: MapPoint) {
        if (!p.valid || !ready) return
        web.evaluateJavascript("window.gqrMove(${p.lat},${p.lon})", null)
        address = null
    }
    fun locate() {
        if (locating) return
        locating = true
        scope.launch {
            try {
                val p = currentPoint(context)
                if (p == null) message = "Localização actual indisponível. Escolhe um ponto no mapa."
                else move(p)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { message = "Não foi possível obter a localização actual." }
            finally { locating = false }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) locate() else message = "Permissão recusada. Podes continuar a seleccionar no mapa."
    }
    suspend fun readPoint(): MapPoint? = suspendCancellableCoroutine { continuation ->
        web.evaluateJavascript("window.gqrCenter ? window.gqrCenter() : null") { raw ->
            val p = runCatching { JSONArray(raw).let { MapPoint(it.getDouble(0), it.getDouble(1)) } }.getOrNull()
            if (continuation.isActive) continuation.resume(p?.takeIf { it.valid })
        }
    }
    LaunchedEffect(ready) {
        while (ready) {
            readPoint()?.let { point = it }
            delay(400)
        }
    }
    LaunchedEffect(point) {
        address = null
        delay(900)
        address = try { geocoder.reverse(point) } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
    }
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize().padding(12.dp), shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Seleccionar localização", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Pesquisar morada ou lugar") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        searching = true; results = emptyList(); message = null
                        scope.launch {
                            try {
                                results = geocoder.search(query.trim())
                                if (results.isEmpty()) message = "Nenhum lugar encontrado."
                            } catch (e: CancellationException) { throw e }
                            catch (_: Exception) { message = "Pesquisa indisponível. Usa o mapa ou coordenadas." }
                            finally { searching = false }
                        }
                    }, enabled = query.isNotBlank() && !searching && ready) { Text("Pesquisar") }
                    OutlinedButton(onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) locate()
                        else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }, enabled = ready && !locating) { Text("Minha localização") }
                }
                if (searching || locating) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (results.isNotEmpty()) Column(Modifier.heightIn(max = 124.dp).verticalScroll(rememberScrollState())) {
                    results.forEach { result ->
                        TextButton(onClick = {
                            move(MapPoint(result.latitude, result.longitude)); results = emptyList()
                        }) { Text(result.getAddressLine(0) ?: result.featureName ?: "Local encontrado") }
                    }
                }
                AndroidView(factory = { web }, modifier = Modifier.weight(1f).fillMaxWidth().heightIn(min = 180.dp))
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                Text(address ?: "Endereço indisponível", style = MaterialTheme.typography.bodyMedium)
                Text(String.format(Locale.ROOT, "%.6f, %.6f", point.lat, point.lon))
                Text("© OpenStreetMap contributors · openstreetmap.org/copyright", style = MaterialTheme.typography.labelSmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onCancel) { Text("Cancelar") }
                    Button(onClick = { scope.launch { readPoint()?.let(onConfirm) ?: run { message = "Escolhe um ponto válido." } } },
                        enabled = ready) { Text("Confirmar localização") }
                }
            }
        }
    }
}
