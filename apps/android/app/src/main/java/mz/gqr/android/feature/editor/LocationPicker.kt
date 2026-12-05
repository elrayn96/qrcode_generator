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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.Style
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.camera.CameraUpdateFactory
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
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var nativeMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var loadingMap by remember { mutableStateOf(true) }
    var mapFailed by remember { mutableStateOf(false) }
    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)
        MapView(context, MapLibreMapOptions.createFromAttributes(context).textureMode(true)).apply { onCreate(null) }
    }
    DisposableEffect(mapView, lifecycle) {
        var started = false
        var resumed = false
        fun sync() {
            val state = lifecycle.currentState
            if (state.isAtLeast(Lifecycle.State.STARTED) && !started) { mapView.onStart(); started = true }
            if (state.isAtLeast(Lifecycle.State.RESUMED) && !resumed) { mapView.onResume(); resumed = true }
            if (!state.isAtLeast(Lifecycle.State.RESUMED) && resumed) { mapView.onPause(); resumed = false }
            if (!state.isAtLeast(Lifecycle.State.STARTED) && started) { mapView.onStop(); started = false }
        }
        val observer = LifecycleEventObserver { _, _ -> sync() }
        lifecycle.addObserver(observer); sync()
        mapView.addOnDidFailLoadingMapListener {
            loadingMap = false
            ready = false
            mapFailed = true
            if (mz.gqr.android.BuildConfig.DEBUG) android.util.Log.w("GqrMap", "MapLibre: loading failed")
            message = "Mapa indisponível. Verifica a Internet ou introduz coordenadas manualmente."
        }
        mapView.getMapAsync { map ->
            nativeMap = map
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(point.lat.coerceIn(-85.0, 85.0), point.lon), 13.0))
            map.addOnCameraIdleListener {
                map.cameraPosition.target?.let { point = MapPoint(it.latitude, it.longitude.coerceIn(-180.0,180.0)) }
            }
            map.addOnMapClickListener { selected ->
                map.animateCamera(CameraUpdateFactory.newLatLng(selected))
                true
            }
            map.setStyle(Style.Builder().fromUri("https://tiles.openfreemap.org/styles/liberty")) {
                ready = true
                loadingMap = false
                mapFailed = false
                if (mz.gqr.android.BuildConfig.DEBUG) android.util.Log.d("GqrMap", "MapLibre: style loaded")
            }
        }
        onDispose {
            lifecycle.removeObserver(observer)
            if (resumed) mapView.onPause()
            if (started) mapView.onStop()
            mapView.onDestroy()
        }
    }
    fun move(p: MapPoint) {
        if (!p.valid || !ready) return
        nativeMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(p.lat.coerceIn(-85.0,85.0), p.lon),15.0))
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
    fun readPoint(): MapPoint? = nativeMap?.cameraPosition?.target?.let { MapPoint(it.latitude, it.longitude.coerceIn(-180.0,180.0)) }?.takeIf { it.valid }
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
                Box(Modifier.weight(1f).fillMaxWidth().heightIn(min = 180.dp)) {
                    AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
                    if (ready) mz.gqr.android.core.designsystem.GqrIcon(mz.gqr.android.R.drawable.ic_location,
                        Modifier.align(Alignment.Center).size(36.dp), tint = MaterialTheme.colorScheme.primary)
                    if (loadingMap) CircularProgressIndicator(Modifier.align(Alignment.Center))
                    if (mapFailed) Button(onClick = {
                        loadingMap = true; mapFailed = false; message = null
                        nativeMap?.setStyle(Style.Builder().fromUri("https://tiles.openfreemap.org/styles/liberty")) {
                            ready = true; loadingMap = false
                        }
                    }, modifier = Modifier.align(Alignment.Center)) { Text("Tentar novamente") }
                }
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                Text(address ?: "Endereço indisponível", style = MaterialTheme.typography.bodyMedium)
                Text(String.format(Locale.ROOT, "%.6f, %.6f", point.lat, point.lon))
                Text("OpenFreeMap · © OpenMapTiles · © OpenStreetMap contributors", style = MaterialTheme.typography.labelSmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onCancel) { Text("Cancelar") }
                    Button(onClick = { scope.launch { readPoint()?.let(onConfirm) ?: run { message = "Escolhe um ponto válido." } } },
                        enabled = ready) { Text("Confirmar localização") }
                }
            }
        }
    }
}
