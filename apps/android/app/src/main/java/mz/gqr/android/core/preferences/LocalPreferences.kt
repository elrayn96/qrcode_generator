package mz.gqr.android.core.preferences

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.*
import mz.gqr.android.domain.model.QrFormat
import mz.gqr.android.domain.model.QrInput
import mz.gqr.android.domain.model.QrType
import java.io.IOException
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import mz.gqr.android.domain.model.QrStyle
import mz.gqr.android.data.local.ExportFile

private val Context.gqrStore by preferencesDataStore(name = "gqr_preferences",
    produceMigrations = { context -> listOf(SharedPreferencesMigration(context, "gqr_appearance", setOf("theme"))) })
@Serializable
data class HistoryEntry(val id: String, val type: QrType, val content: String,
    val style: QrStyle = QrStyle(), val created: Long = 0, val modified: Long = 0,
    val exports: List<ExportFile> = emptyList(), val thumbnail: String? = null)
data class AppPreferences(
    val theme: String = "system", val format: QrFormat = QrFormat.PNG, val size: Int = 1024,
    val automaticPreview: Boolean = true, val historyEnabled: Boolean = false,
    val history: List<HistoryEntry> = emptyList()
)

class LocalPreferences(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.gqrStore)
    private val theme = stringPreferencesKey("theme")
    private val format = stringPreferencesKey("format")
    private val size = intPreferencesKey("size")
    private val auto = booleanPreferencesKey("auto")
    private val enabled = booleanPreferencesKey("history_enabled")
    private val history = stringPreferencesKey("history")
    val state = store.data.catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }.map {
        AppPreferences(it[theme] ?: "system", if (it[format] == "SVG") QrFormat.SVG else QrFormat.PNG,
            it[size]?.coerceIn(128, 2048) ?: 1024, it[auto] ?: true, it[enabled] ?: false, decode(it[history]))
    }.flowOn(Dispatchers.Default)
    suspend fun theme(value: String) { store.edit { it[theme] = value } }
    suspend fun format(value: QrFormat) { store.edit { it[format] = value.name } }
    suspend fun size(value: Int) { store.edit { it[size] = value.coerceIn(128, 2048) } }
    suspend fun auto(value: Boolean) { store.edit { it[auto] = value } }
    suspend fun enableHistory(value: Boolean) { store.edit { it[enabled] = value; if (!value) it.remove(history) } }
    suspend fun clearHistory() { store.edit { it.remove(history) } }
    suspend fun delete(id: String) { store.edit { p -> p[history] = encode(decode(p[history]).filterNot { it.id == id }) } }
    suspend fun add(input: QrInput, id: String = UUID.randomUUID().toString(), file: ExportFile? = null, thumbnail: String? = null) {
        if (input.type !in listOf(QrType.LINK, QrType.TEXT) || input.error() != null) return
        store.edit { p ->
            if (p[enabled] == true) {
                val current = decode(p[history])
                val previous = current.firstOrNull { it.id == id }
                val now = System.currentTimeMillis()
                val entries = (previous?.exports.orEmpty() + listOfNotNull(file)).distinctBy { it.uri }.takeLast(30)
                val record = HistoryEntry(id, input.type, input.normalized, input.style,
                    previous?.created?.takeIf { it > 0 } ?: now, now, entries, thumbnail ?: previous?.thumbnail)
                p[history] = encode((listOf(record) + current.filterNot { it.id == id }).take(20))
            }
        }
    }
    private fun encode(entries: List<HistoryEntry>) = Json.encodeToString(entries)
    private fun decode(raw: String?): List<HistoryEntry> = runCatching {
        Json.parseToJsonElement(raw ?: "[]").jsonArray.mapNotNull { item ->
            val o = item.jsonObject
            val type = QrType.valueOf(o.getValue("type").jsonPrimitive.content)
            if (type !in listOf(QrType.LINK, QrType.TEXT)) null
            else Json.decodeFromJsonElement<HistoryEntry>(o)
        }.take(20)
    }.getOrDefault(emptyList())
}
