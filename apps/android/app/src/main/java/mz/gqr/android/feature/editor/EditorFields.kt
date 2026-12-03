package mz.gqr.android.feature.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import mz.gqr.android.R
import mz.gqr.android.core.designsystem.GqrIcon
import mz.gqr.android.domain.model.*

@Composable
internal fun ContentFields(input: QrInput, editor: EditorViewModel) {
    val label = when (input.type) {
        QrType.LINK -> "Endereço do site"
        QrType.TEXT -> "Texto do QR"
        QrType.WIFI -> "Nome da rede Wi-Fi"
        QrType.CONTACT -> "Nome completo"
        QrType.EMAIL -> "Endereço de email"
        QrType.SMS, QrType.PHONE -> "Número de telefone"
        QrType.LOCATION -> "Latitude"
    }
    OutlinedTextField(input.value, editor::update, Modifier.fillMaxWidth(),
        label = { Text(label) }, singleLine = input.type != QrType.TEXT,
        minLines = if (input.type == QrType.TEXT) 3 else 1)
    when (input.type) {
        QrType.WIFI -> {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("WPA", "WEP", "nopass").forEach { security ->
                    FilterChip(input.security == security, { editor.updateField("security", security) },
                        label = { Text(if (security == "nopass") "Aberta" else security) })
                }
            }
            if (input.security != "nopass") {
                var visible by remember { mutableStateOf(false) }
                OutlinedTextField(input.field("password"), { editor.updateField("password", it) },
                    Modifier.fillMaxWidth(), label = { Text("Palavra-passe") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            GqrIcon(if (visible) R.drawable.ic_eye_off else R.drawable.ic_preview,
                                description = if (visible) "Ocultar palavra-passe" else "Mostrar palavra-passe")
                        }
                    })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(input.field("hidden") == "true", { editor.updateField("hidden", it.toString()) })
                Text("Rede oculta")
            }
            Text("A palavra-passe é enviada ao Gateway para gerar o QR. Usa apenas uma rede e um Gateway de confiança.",
                style = MaterialTheme.typography.bodySmall)
        }
        QrType.CONTACT -> {
            ExtraField(input, editor, "phone", "Telefone (opcional)")
            ExtraField(input, editor, "email", "Email (opcional)")
            ExtraField(input, editor, "organization", "Organização (opcional)")
        }
        QrType.EMAIL -> {
            ExtraField(input, editor, "subject", "Assunto (opcional)")
            ExtraField(input, editor, "body", "Mensagem (opcional)", false)
        }
        QrType.SMS -> ExtraField(input, editor, "message", "Mensagem (opcional)", false)
        QrType.LOCATION -> ExtraField(input, editor, "longitude", "Longitude")
        else -> Unit
    }
}

@Composable
private fun ExtraField(input: QrInput, editor: EditorViewModel, key: String, label: String, single: Boolean = true) {
    OutlinedTextField(input.field(key), { editor.updateField(key, it) }, Modifier.fillMaxWidth(),
        label = { Text(label) }, singleLine = single)
}

@Composable
internal fun StyleControls(style: QrStyle, onChange: (QrStyle) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Ocultar personalização" else "Personalizar QR") }
            if (expanded) {
                HexField("Cor dos módulos", style.foreground) { onChange(style.copy(foreground = it)) }
                HexField("Cor do fundo", style.background) { onChange(style.copy(background = it)) }
                Text("Forma dos módulos")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("square" to "Quadrada", "rounded" to "Suave", "dots" to "Pontos").forEach { (value, label) ->
                        FilterChip(style.shape == value, { onChange(style.copy(shape = value)) }, label = { Text(label) })
                    }
                }
                Text("Correcção de erro")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("L", "M", "Q", "H").forEach { correction ->
                        FilterChip(style.correction == correction, { onChange(style.copy(correction = correction)) }, label = { Text(correction) })
                    }
                }
                Text("Tamanho de exportação: ${style.size} px")
                Slider(style.size.toFloat(), { onChange(style.copy(size = it.toInt())) }, valueRange = 128f..2048f)
                Text("Margem silenciosa: ${style.margin} módulos")
                Slider(style.margin.toFloat(), { onChange(style.copy(margin = it.toInt())) }, valueRange = 4f..32f, steps = 27)
                OutlinedButton(onClick = { onChange(QrStyle()) }) {
                    GqrIcon(R.drawable.ic_reset, Modifier.size(20.dp), tint = LocalContentColor.current)
                    Spacer(Modifier.width(8.dp)); Text("Repor estilo")
                }
            }
        }
    }
}

@Composable
private fun HexField(label: String, value: String, change: (String) -> Unit) {
    val valid = Regex("#[0-9a-fA-F]{6}").matches(value)
    var showPicker by remember { mutableStateOf(false) }
    OutlinedTextField(value, { if (it.length <= 7) change(it) }, Modifier.fillMaxWidth(),
        label = { Text(label) }, singleLine = true, isError = !valid,
        trailingIcon = {
            if (valid) Box(Modifier.size(24.dp).background(Color(android.graphics.Color.parseColor(value)), RoundedCornerShape(4.dp)))
        })
    TextButton(onClick = { showPicker = !showPicker }, enabled = valid) {
        Text(if (showPicker) "Ocultar selector" else "Seleccionar cor")
    }
    if (showPicker && valid) {
        val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(android.graphics.Color.parseColor(value), it) }
        // Keep hue/saturation stable even when RGB quantization produces grey or black.
        var hue by remember { mutableFloatStateOf(hsv[0]) }
        var saturation by remember { mutableFloatStateOf(hsv[1]) }
        var brightness by remember { mutableFloatStateOf(hsv[2]) }
        fun publish() {
            val rgb = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness))
            change(String.format(java.util.Locale.ROOT, "#%06X", rgb and 0xFFFFFF))
        }
        LaunchedEffect(value) {
            val current = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness))
            if ((current and 0xFFFFFF) != (android.graphics.Color.parseColor(value) and 0xFFFFFF)) {
                hue = hsv[0]; saturation = hsv[1]; brightness = hsv[2]
            }
        }
        Text("Tonalidade")
        Slider(hue, { hue = it; publish() }, valueRange = 0f..360f)
        Text("Saturação")
        Slider(saturation, { saturation = it; publish() }, valueRange = 0f..1f)
        Text("Luminosidade")
        Slider(brightness, { brightness = it; publish() }, valueRange = 0f..1f)
    }
}
