package mz.gqr.android.feature.editor

import android.app.Activity
import android.content.Intent
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.telephony.PhoneNumberUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import mz.gqr.android.R
import mz.gqr.android.core.designsystem.GqrIcon
import mz.gqr.android.domain.model.PhoneInput
import mz.gqr.android.domain.model.QrInput
import java.util.Locale

internal data class CallingCountry(val iso: String, val code: String) {
    val name get() = Locale("", iso).getDisplayCountry(Locale("pt"))
    val flag get() = iso.map { String(Character.toChars(0x1F1E6 + it.code - 'A'.code)) }.joinToString("")
    val title get() = "$flag $name (+$code)"
}

@Composable
internal fun PhoneFields(input: QrInput, editor: EditorViewModel) {
    val context = LocalContext.current
    val countries = remember {
        context.assets.open("calling-codes.tsv").bufferedReader().useLines { lines ->
            lines.mapNotNull { line -> line.split('\t').takeIf { it.size == 2 }?.let { CallingCountry(it[0], it[1]) } }
                .sortedBy { it.name }.toList()
        }
    }
    val country = countries.firstOrNull { it.iso == input.field("country") }
        ?: countries.firstOrNull { it.iso == Locale.getDefault().country }
        ?: countries.first { it.iso == "MZ" }
    val special = input.field("special") == "true"
    var picker by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    fun update(raw: String, selected: CallingCountry = country, allowSpecial: Boolean = special) {
        val structural = PhoneInput.normalize(raw)
        val wire = if (structural == null) null else if (allowSpecial && !structural.startsWith("+")) structural
            else PhoneNumberUtils.formatNumberToE164(structural, selected.iso)
        editor.updatePhone(raw, wire, selected.iso, allowSpecial)
    }
    val contact = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            val number = runCatching {
                uri?.let { context.contentResolver.query(it, arrayOf(Phone.NUMBER), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                } }
            }.getOrNull()
            if (number.isNullOrBlank()) notice = "Não foi possível obter o número seleccionado."
            else {
                notice = null
                val normalized = PhoneInput.normalize(number)
                val matched = if (normalized?.startsWith("+") == true) {
                    val candidates = countries.filter { normalized.startsWith("+${it.code}") }
                    val longest = candidates.maxOfOrNull { it.code.length }
                    val exact = candidates.filter { it.code.length == longest }
                    exact.firstOrNull { it.iso == country.iso } ?: exact.singleOrNull()
                } else null
                update(number, matched ?: country)
            }
        }
    }
    OutlinedTextField(input.value, { update(it) }, Modifier.fillMaxWidth(),
        label = { Text("Número de telefone") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        leadingIcon = {
            TextButton(onClick = { picker = true }, modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text("${country.flag} +${country.code}", style = MaterialTheme.typography.labelLarge)
                GqrIcon(R.drawable.ic_location, Modifier.size(14.dp), description = "Seleccionar país")
                VerticalDivider(Modifier.height(28.dp).padding(start = 4.dp))
            }
        },
        supportingText = { Text("Usa o número sem extensão, ou introduz um indicativo internacional completo.") })
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Checkbox(special, { update(input.value, allowSpecial = it) })
        Text("Número local ou especial (sem indicativo)")
    }
    TextButton(onClick = {
        try { contact.launch(Intent(Intent.ACTION_PICK).setType(Phone.CONTENT_TYPE)) }
        catch (_: android.content.ActivityNotFoundException) { notice = "Não existe uma aplicação de contactos disponível." }
    }) {
        GqrIcon(R.drawable.ic_contact, Modifier.size(20.dp), tint = LocalContentColor.current)
        Spacer(Modifier.width(8.dp)); Text("Escolher contacto")
    }
    notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    if (picker) {
        var search by remember { mutableStateOf("") }
        val matches = countries.filter { it.name.contains(search, true) || it.iso.contains(search, true) ||
            ("+" + it.code).contains(search) }
        AlertDialog(onDismissRequest = { picker = false }, title = { Text("País e indicativo") },
            text = {
                Column {
                    OutlinedTextField(search, { search = it }, label = { Text("Pesquisar") }, singleLine = true)
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(matches, key = { it.iso }) { item ->
                            TextButton(onClick = { update(input.value, item); picker = false }, modifier = Modifier.fillMaxWidth()) {
                                Text("${item.title} · ${item.iso}")
                            }
                        }
                    }
                }
            }, confirmButton = { TextButton(onClick = { picker = false }) { Text("Cancelar") } })
    }
}
