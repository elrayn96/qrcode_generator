package mz.gqr.android.feature.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

private val hexPattern = Regex("#[0-9a-fA-F]{6}")

@Composable
internal fun ColorPicker(title: String, initial: String, onDismiss: () -> Unit, onApply: (String) -> Unit) {
    val context = LocalContext.current
    val recentStore = remember { context.getSharedPreferences("gqr_colors", android.content.Context.MODE_PRIVATE) }
    val recent = remember { recentStore.getString("recent", "").orEmpty().split(',').filter { hexPattern.matches(it) }.take(6) }
    val start = remember(initial) { FloatArray(3).also { android.graphics.Color.colorToHSV(android.graphics.Color.parseColor(initial), it) } }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var saturation by remember { mutableFloatStateOf(start[1]) }
    var value by remember { mutableFloatStateOf(start[2]) }
    var hex by remember { mutableStateOf(initial) }
    fun publish() {
        val rgb = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))
        hex = String.format(Locale.ROOT, "#%06X", rgb and 0xFFFFFF)
    }
    fun acceptHex(text: String) {
        hex = text
        if (hexPattern.matches(text)) {
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(android.graphics.Color.parseColor(text), hsv)
            hue = hsv[0]; saturation = hsv[1]; value = hsv[2]
        }
    }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = {
        Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Canvas(Modifier.fillMaxWidth().height(150.dp).semantics { contentDescription = "Saturação e luminosidade" }
                .pointerInput(Unit) { detectTapGestures { p ->
                    saturation = (p.x / size.width).coerceIn(0f, 1f)
                    value = (1f - p.y / size.height).coerceIn(0f, 1f); publish()
                } }.pointerInput(Unit) { detectDragGestures { change, _ ->
                    saturation = (change.position.x / size.width).coerceIn(0f, 1f)
                    value = (1f - change.position.y / size.height).coerceIn(0f, 1f); publish()
                    change.consume()
                } }) {
                drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue.coerceAtMost(359.99f), 1f, 1f))))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                val p = Offset(saturation * size.width, (1f - value) * size.height)
                drawCircle(Color.Black, 9.dp.toPx(), p, style = Stroke(3.dp.toPx()))
                drawCircle(Color.White, 9.dp.toPx(), p, style = Stroke(1.dp.toPx()))
            }
            Text("Matiz")
            Box(Modifier.fillMaxWidth().height(8.dp).background(Brush.horizontalGradient(
                (0..6).map { Color.hsv((it * 60f) % 360f, 1f, 1f) }), RoundedCornerShape(4.dp)))
            Slider(hue, { hue = it.coerceAtMost(359.99f); publish() }, valueRange = 0f..360f)
            Text("Saturação")
            Slider(saturation, { saturation = it; publish() })
            Text("Luminosidade")
            Slider(value, { value = it; publish() })
            OutlinedTextField(hex, { if (it.length <= 7) acceptHex(it) }, label = { Text("HEX") },
                singleLine = true, isError = !hexPattern.matches(hex),
                trailingIcon = { Box(Modifier.size(30.dp).background(Color.hsv(hue, saturation, value), RoundedCornerShape(6.dp))) })
            if (hexPattern.matches(hex)) {
                val rgb = android.graphics.Color.parseColor(hex)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("R" to android.graphics.Color.red(rgb), "G" to android.graphics.Color.green(rgb),
                        "B" to android.graphics.Color.blue(rgb)).forEachIndexed { i, (label, component) ->
                        OutlinedTextField(component.toString(), { raw ->
                            raw.toIntOrNull()?.takeIf { it in 0..255 }?.let { n ->
                                val values = intArrayOf(android.graphics.Color.red(rgb), android.graphics.Color.green(rgb), android.graphics.Color.blue(rgb))
                                values[i] = n; acceptHex(String.format(Locale.ROOT, "#%02X%02X%02X", values[0], values[1], values[2]))
                            }
                        }, Modifier.weight(1f), label = { Text(label) }, singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) { Text("Anterior"); Box(Modifier.fillMaxWidth().height(36.dp).background(Color(android.graphics.Color.parseColor(initial)), RoundedCornerShape(8.dp))) }
                Column(Modifier.weight(1f)) { Text("Nova"); Box(Modifier.fillMaxWidth().height(36.dp).background(Color.hsv(hue, saturation, value), RoundedCornerShape(8.dp))) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("#000000", "#FFFFFF", "#6D28D9", "#183A59", "#166534", "#BE185D").forEach { color ->
                    Box(Modifier.weight(1f).height(48.dp).background(Color(android.graphics.Color.parseColor(color)), RoundedCornerShape(8.dp))
                        .clickable { acceptHex(color) }.semantics { contentDescription = "Cor $color" })
                }
            }
            if (recent.isNotEmpty()) {
                Text("Cores recentes")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    recent.forEach { color ->
                        Box(Modifier.weight(1f).height(48.dp).background(Color(android.graphics.Color.parseColor(color)), RoundedCornerShape(8.dp))
                            .clickable { acceptHex(color) }.semantics { contentDescription = "Cor recente $color" })
                    }
                }
            }
        }
    }, dismissButton = { TextButton(onDismiss) { Text("Cancelar") } },
        confirmButton = { Button(onClick = {
            val selected = hex.uppercase(Locale.ROOT)
            recentStore.edit().putString("recent", (listOf(selected) + recent).distinct().take(6).joinToString(",")).apply()
            onApply(selected)
        }, enabled = hexPattern.matches(hex)) { Text("Aplicar") } })
}
