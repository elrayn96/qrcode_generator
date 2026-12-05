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
import androidx.compose.ui.platform.LocalContext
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
    if (input.type == QrType.PHONE || input.type == QrType.SMS) {
        PhoneFields(input, editor)
    } else if (input.type == QrType.LOCATION) {
        var map by remember { mutableStateOf(false) }
        var manual by remember { mutableStateOf(true) }
        Button(onClick = { map = true }, modifier = Modifier.fillMaxWidth()) {
            GqrIcon(R.drawable.ic_location, Modifier.size(20.dp), tint = LocalContentColor.current)
            Spacer(Modifier.width(8.dp)); Text("Seleccionar no mapa")
        }
        TextButton(onClick = { manual = !manual }) { Text(if (manual) "Ocultar coordenadas" else "Introduzir coordenadas manualmente") }
        if (manual) {
            OutlinedTextField(input.value, editor::update, Modifier.fillMaxWidth(), label = { Text("Latitude") }, singleLine = true)
            ExtraField(input, editor, "longitude", "Longitude")
        } else if (input.value.isNotBlank()) Text("${input.value}, ${input.field("longitude")}")
        if (map) {
            val lat = input.value.toDoubleOrNull()
            val lon = input.field("longitude").toDoubleOrNull()
            LocationPicker(if (lat != null && lon != null) MapPoint(lat, lon) else null,
                onCancel = { map = false }, onConfirm = { editor.updateLocation(it.lat, it.lon); map = false })
        }
    } else OutlinedTextField(input.value, editor::update, Modifier.fillMaxWidth(),
        label = { Text(label) }, singleLine = input.type != QrType.TEXT,
        isError = input.type == QrType.EMAIL && input.value.isNotBlank() && ContactValidation.email(input.value) == null,
        keyboardOptions = KeyboardOptions(keyboardType = if (input.type == QrType.EMAIL) KeyboardType.Email else KeyboardType.Text),
        minLines = if (input.type == QrType.TEXT) 3 else 1)
    if (input.type == QrType.LINK) SmartLink.normalize(input.value)?.takeIf { it != input.value.trim() }?.let {
        Text("Endereço final: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }
    when (input.type) {
        QrType.WIFI -> {
            CurrentWifi(editor)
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
        }
        QrType.CONTACT -> {
            PhoneFields(input, editor)
            ExtraField(input, editor, "email", "Email (opcional)")
            ExtraField(input, editor, "organization", "Organização (opcional)")
        }
        QrType.EMAIL -> {
            ExtraField(input, editor, "subject", "Assunto (opcional)")
            ExtraField(input, editor, "body", "Mensagem (opcional)", false)
        }
        QrType.SMS -> ExtraField(input, editor, "message", "Mensagem (opcional)", false)
        QrType.LOCATION -> Unit
        else -> Unit
    }
}

@Composable
private fun ExtraField(input: QrInput, editor: EditorViewModel, key: String, label: String, single: Boolean = true) {
    val limit = when (key) { "message" -> 1024; "body" -> 2048; "subject" -> 256; else -> null }
    val value = input.field(key)
    val count = value.codePointCount(0, value.length)
    OutlinedTextField(value, { editor.updateField(key, it) }, Modifier.fillMaxWidth(),
        label = { Text(label) }, singleLine = single,
        isError = limit != null && count > limit,
        supportingText = if (limit != null) { { Text("$count / $limit caracteres") } } else null)
}

@Composable
internal fun StyleControls(style: QrStyle, onChange: (QrStyle) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var section by remember { mutableStateOf("Cores") }
    val context = LocalContext.current
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Ocultar personalização" else "Personalizar QR") }
            if (expanded) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Cores", "Formas", "Logótipo", "Moldura", "Avançado").forEach { item ->
                        FilterChip(section == item, { section = item }, label = { Text(item) })
                    }
                }
                if (section == "Cores") {
                HexField("Cor dos módulos", style.foreground) { onChange(style.copy(foreground = it)) }
                HexField("Cor do fundo", style.background) { onChange(style.copy(background = it)) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(style.usesGradient(), { enabled ->
                        onChange(style.copy(gradientEnabled = enabled, gradientEnd = style.gradientEnd ?: "#183A59"))
                    })
                    Spacer(Modifier.width(8.dp)); Text("Gradiente")
                }
                style.gradientEnd?.takeIf { style.usesGradient() }?.let { end ->
                    HexField("Cor final", end) { onChange(style.copy(gradientEnd = it)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(style.gradientType == "linear", { onChange(style.copy(gradientType = "linear")) }, label = { Text("Linear") })
                        FilterChip(style.gradientType == "radial", { onChange(style.copy(gradientType = "radial")) }, label = { Text("Radial") })
                    }
                    if (style.gradientType == "linear") {
                        Text("Direcção: ${style.gradientAngle}°")
                        Slider(style.gradientAngle.toFloat(), { onChange(style.copy(gradientAngle = it.toInt())) }, valueRange = 0f..360f)
                    }
                    val middle = listOfNotNull(style.gradientMiddle) + style.extraGradientColors
                    Text("Sequência · ${middle.size + 2}/8 cores")
                    middle.forEachIndexed { index, color ->
                        key(index) {
                            HexField("Cor ${index + 2}", color) { value ->
                                onChange(style.copy(gradientMiddle = null, extraGradientColors = middle.toMutableList().also { it[index] = value }))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = {
                                    onChange(style.copy(gradientMiddle = null, extraGradientColors = middle.toMutableList().also {
                                        val selected = it.removeAt(index); it.add(index - 1, selected)
                                    }))
                                }, enabled = index > 0) { Text("Subir") }
                                TextButton(onClick = {
                                    onChange(style.copy(gradientMiddle = null, extraGradientColors = middle.toMutableList().also {
                                        val selected = it.removeAt(index); it.add(index + 1, selected)
                                    }))
                                }, enabled = index < middle.lastIndex) { Text("Descer") }
                                TextButton(onClick = {
                                    onChange(style.copy(gradientMiddle = null, extraGradientColors = middle.filterIndexed { i, _ -> i != index }))
                                }) { Text("Remover") }
                            }
                        }
                    }
                    OutlinedButton(onClick = { onChange(style.copy(gradientMiddle = null, extraGradientColors = middle + "#6D28D9")) },
                        enabled = middle.size < 6) { Text("Adicionar cor") }
                }
                }
                if (section == "Formas") {
                Text("Forma dos módulos")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("square" to "Quadrada", "rounded" to "Suave", "dots" to "Pontos").forEach { (value, label) ->
                        FilterChip(style.shape == value, { onChange(style.copy(shape = value)) }, label = { Text(label) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(style.eyeColor != null, { onChange(style.copy(eyeColor = if (it) style.foreground else null, eyeShape = if (it) "square" else null)) })
                    Spacer(Modifier.width(8.dp)); Text("Personalizar olhos")
                }
                style.eyeColor?.let { color ->
                    HexField("Cor do olho exterior", color) { onChange(style.copy(eyeColor = it)) }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("square" to "Quadrados", "rounded" to "Suaves", "dots" to "Pontos").forEach { (shape, label) ->
                            FilterChip(style.eyeShape == shape, { onChange(style.copy(eyeShape = shape)) }, label = { Text(label) })
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(style.innerEyeColor != null, { onChange(style.copy(innerEyeColor = if (it) style.foreground else null,
                        innerEyeShape = if (it) "square" else null)) })
                    Text("Olho interior independente")
                }
                style.innerEyeColor?.let { color ->
                    HexField("Cor do olho interior", color) { onChange(style.copy(innerEyeColor = it)) }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("square" to "Quadrado", "rounded" to "Suave", "dots" to "Circular").forEach { (shape, label) ->
                            FilterChip(style.innerEyeShape == shape, { onChange(style.copy(innerEyeShape = shape)) }, label = { Text(label) })
                        }
                    }
                }
                }
                if (section == "Logótipo") {
                LogoControls(style, onChange)
                if (style.logoBase64 != null) {
                    Text("Escala: ${(style.logoScale * 100).toInt()}% · confirma a leitura")
                    Slider(style.logoScale.toFloat(), { onChange(style.copy(logoScale = it.toDouble().coerceIn(0.05,0.2))) }, valueRange = 0.05f..0.2f)
                    Text("Margem do logótipo: ${style.logoPadding} módulos (inteiros)")
                    Row {
                        listOf(0, 1).forEach { value -> FilterChip(style.logoPadding == value, { onChange(style.copy(logoPadding = value)) }, label = { Text("$value") }) }
                    }
                    Text("Confirma a leitura do QR após ajustar o logótipo.", style = MaterialTheme.typography.bodySmall)
                }
                }
                if (section == "Moldura") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(style.frameColor != null, { onChange(style.copy(frameColor = if (it) "#6D28D9" else null)) })
                    Text("Moldura e etiqueta")
                }
                style.frameColor?.let { color ->
                    HexField("Cor da moldura", color) { onChange(style.copy(frameColor = it)) }
                    HexField("Cor da etiqueta", style.frameTextColor) { onChange(style.copy(frameTextColor = it)) }
                    OutlinedTextField(style.frameLabel, { onChange(style.copy(frameLabel = it)) }, Modifier.fillMaxWidth(),
                        label = { Text("Etiqueta (opcional)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(style.framePosition == "top", { onChange(style.copy(framePosition = "top")) }, label = { Text("Topo") })
                        FilterChip(style.framePosition == "bottom", { onChange(style.copy(framePosition = "bottom")) }, label = { Text("Base") })
                    }
                    Text("Margem da moldura: ${style.framePadding}")
                    Slider(style.framePadding.toFloat(), { onChange(style.copy(framePadding = it.toInt())) }, valueRange = 0f..16f, steps = 15)
                }
                }
                if (section == "Avançado") {
                Text("Correcção de erro")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("L", "M", "Q", "H").forEach { correction ->
                        FilterChip(style.correction == correction, { onChange(style.copy(correction = correction)) },
                            enabled = style.logoBase64 == null || correction == "H", label = { Text(correction) })
                    }
                }
                Text("Tamanho de exportação: ${style.size} px")
                Slider(style.size.toFloat(), { onChange(style.copy(size = it.toInt())) }, valueRange = 128f..2048f)
                Text("Margem silenciosa: ${style.margin} módulos")
                Slider(style.margin.toFloat(), { onChange(style.copy(margin = it.toInt())) }, valueRange = 4f..32f, steps = 27)
                }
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
            if (valid) IconButton(onClick = { showPicker = true }) {
                Box(Modifier.size(24.dp).background(Color(android.graphics.Color.parseColor(value)), RoundedCornerShape(4.dp)))
            }
        })
    TextButton(onClick = { showPicker = !showPicker }, enabled = valid) {
        Text("Seleccionar cor")
    }
    if (showPicker && valid) {
        ColorPicker(label, value, onDismiss = { showPicker = false },
            onApply = { change(it); showPicker = false })
    }
}
