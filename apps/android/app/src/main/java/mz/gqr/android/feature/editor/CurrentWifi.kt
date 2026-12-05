package mz.gqr.android.feature.editor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

@Suppress("DEPRECATION")
private fun connectedWifi(manager: ConnectivityManager): Boolean =
    manager.allNetworks.any { manager.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true }

@Suppress("DEPRECATION", "MissingPermission")
private fun readCurrentWifi(context: Context): Pair<String, String?>? {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    if (!connectedWifi(cm)) return null
    val info = (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager).connectionInfo ?: return null
    val ssid = info.ssid?.removeSurrounding("\"")?.takeUnless { it.isBlank() || it == WifiManager.UNKNOWN_SSID || it.length > 32 } ?: return null
    val security = if (Build.VERSION.SDK_INT >= 31) when (info.currentSecurityType) {
        WifiInfo.SECURITY_TYPE_OPEN -> "nopass"
        WifiInfo.SECURITY_TYPE_WEP -> "WEP"
        WifiInfo.SECURITY_TYPE_PSK -> "WPA"
        else -> null
    } else null
    return ssid to security
}

@Composable
internal fun CurrentWifi(editor: EditorViewModel) {
    val context = LocalContext.current
    val cm = remember { context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }
    var connected by remember { mutableStateOf(connectedWifi(cm)) }
    var message by remember { mutableStateOf<String?>(null) }
    DisposableEffect(cm) {
        val handler = Handler(Looper.getMainLooper())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { handler.post { connected = connectedWifi(cm) } }
            override fun onLost(network: Network) { handler.post { connected = connectedWifi(cm) } }
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) { handler.post { connected = connectedWifi(cm) } }
        }
        val registered = runCatching { cm.registerNetworkCallback(NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(), callback) }.isSuccess
        onDispose { if (registered) runCatching { cm.unregisterNetworkCallback(callback) } }
    }
    fun fill() {
        val data = runCatching { readCurrentWifi(context) }.getOrNull()
        if (data == null) { message = "Não foi possível identificar a rede. Confirma a permissão e localização do dispositivo."; return }
        editor.fillWifi(data.first, data.second)
        message = if (data.second == "nopass") "Rede aberta identificada."
            else if (data.second == null) "SSID identificado. Escolhe a segurança e introduz a senha se necessário."
            else "Rede identificada. Introduz a palavra-passe manualmente."
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) fill()
        else message = "Permissão recusada. Podes preencher a rede manualmente."
    }
    FilledTonalButton(onClick = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) fill()
        else permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }, enabled = connected) { Text("Utilizar a rede Wi-Fi actual") }
    if (!connected) Text("Liga-te a uma rede Wi-Fi para preencher o nome automaticamente.", style = MaterialTheme.typography.bodySmall)
    message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
}
