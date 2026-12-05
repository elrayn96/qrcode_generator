package mz.gqr.android.feature.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mz.gqr.android.BuildConfig
import mz.gqr.android.data.remote.HttpQrGateway
import mz.gqr.android.data.remote.QrGateway
import mz.gqr.android.data.remote.QrImage
import mz.gqr.android.data.remote.GatewayException
import mz.gqr.android.domain.model.QrFormat
import mz.gqr.android.domain.model.QrInput
import mz.gqr.android.domain.model.QrType
import mz.gqr.android.domain.model.QrStyle
import java.util.UUID
import android.content.Context
import android.os.Build
import mz.gqr.android.data.local.ExportFile
import mz.gqr.android.data.local.QrExports

data class AutomaticExport(val input: QrInput, val id: String, val preview: QrImage?, val file: ExportFile)

data class EditorState(
    val input: QrInput = QrInput(),
    val preview: QrImage? = null,
    val export: QrImage? = null,
    val loading: Boolean = false,
    val exporting: Boolean = false,
    val error: String? = null,
)

class EditorViewModel(private val gateway: QrGateway = HttpQrGateway(BuildConfig.GATEWAY_URL, BuildConfig.DEBUG)) : ViewModel() {
    private val _state = MutableStateFlow(EditorState())
    val state = _state.asStateFlow()
    private val drafts = mutableMapOf<QrType, QrInput>()
    private var previewJob: Job? = null
    private var exportJob: Job? = null
    private var revision = 0L
    private var pendingSave: QrImage? = null
    private var claimed: QrImage? = null
    private val _automaticExport = MutableStateFlow<AutomaticExport?>(null)
    val automaticExport = _automaticExport.asStateFlow()
    private val _saving = MutableStateFlow(false)
    val saving = _saving.asStateFlow()
    private val _saveFailure = MutableStateFlow(false)
    val saveFailure = _saveFailure.asStateFlow()
    fun acknowledgeExport() { _automaticExport.value = null }
    fun acknowledgeFailure() { _saveFailure.value = false }

    fun saveAutomatically(context: Context) {
        if (Build.VERSION.SDK_INT < 29 || _saving.value) return
        val image = claimSave() ?: return
        val snapshot = _state.value
        val id = logicalId
        _saving.value = true
        _saveFailure.value = false
        viewModelScope.launch {
            try {
                val file = QrExports.save(context.applicationContext, image, snapshot.input.style.size)
                _automaticExport.value = AutomaticExport(snapshot.input, id, snapshot.preview, file)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { _saveFailure.value = true }
            finally { _saving.value = false }
        }
    }
    var logicalId: String = UUID.randomUUID().toString()
        private set
    private var generatedInput: QrInput? = null
    fun newQr() {
        logicalId = UUID.randomUUID().toString()
        generatedInput = null
        drafts.clear()
        change(QrInput(style = QrStyle(size = preferredSize)))
    }
    private var automaticPreview = true
    private var preferredSize = 1024

    fun preferences(auto: Boolean, size: Int) {
        val changed = automaticPreview != auto
        automaticPreview = auto
        if (preferredSize != size) {
            preferredSize = size
            updateStyle(_state.value.input.style.copy(size = size))
        } else if (changed && auto) refresh(debounce = true)
        else if (changed && !auto) {
            previewJob?.cancel()
            revision++
            exportJob?.cancel()
            _state.value = EditorState(_state.value.input)
        }
    }
    fun restore(type: QrType, content: String, style: QrStyle = _state.value.input.style, id: String = UUID.randomUUID().toString()) {
        logicalId = id
        generatedInput = null
        val restored = QrInput(type, content, style = style)
        change(restored)
        generatedInput = restored
    }

    fun beginSave(): QrImage? = _state.value.export?.also { pendingSave = it }
    fun claimSave(): QrImage? {
        val image = _state.value.export ?: return null
        if (claimed === image) return null
        claimed = image
        return image
    }
    fun takeSave(): QrImage? = pendingSave.also { pendingSave = null }

    fun selectType(type: QrType) {
        if (type == _state.value.input.type) return
        val current = _state.value.input
        change((drafts[type] ?: QrInput(type)).copy(style = current.style))
    }
    fun update(value: String) {
        val current = _state.value.input
        if (current.value == value) return
        change(current.copy(value = value))
    }
    fun updateField(key: String, value: String) {
        val current = _state.value.input
        val fields = current.fields + (key to value)
        change(current.copy(fields = if (key == "security" && value == "nopass") fields - "password" else fields))
    }
    fun updateStyle(style: QrStyle) = change(_state.value.input.copy(style = style))
    fun fillWifi(ssid: String, security: String?) {
        val current = _state.value.input
        if (current.type != QrType.WIFI) return
        // Never carry a password across networks. Unknown security requires manual confirmation.
        val fields = (current.fields - "password") + ("security" to (security ?: "unknown")) + ("hidden" to "false")
        change(current.copy(value = ssid, fields = fields))
    }
    fun updatePhone(raw: String, wire: String?, country: String, special: Boolean) {
        val input = _state.value.input
        if (input.type !in listOf(QrType.PHONE, QrType.SMS, QrType.CONTACT)) return
        val fields = input.fields + mapOf("phoneWire" to wire.orEmpty(), "country" to country,
            "special" to (special && input.type != QrType.CONTACT).toString())
        change(if (input.type == QrType.CONTACT) input.copy(fields = fields + ("phone" to raw))
            else input.copy(value = raw, fields = fields))
    }
    fun updateLocation(latitude: Double, longitude: Double) {
        val current = _state.value.input
        if (current.type != QrType.LOCATION || !latitude.isFinite() || !longitude.isFinite() ||
            latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return
        change(current.copy(value = latitude.toString(), fields = current.fields + ("longitude" to longitude.toString())))
    }
    private fun change(input: QrInput) {
        if (_state.value.input == input) return
        generatedInput?.let { old ->
            if (old.copy(style = old.style.copy(size = input.style.size)) != input) {
                logicalId = UUID.randomUUID().toString()
                generatedInput = null
            }
        }
        drafts[input.type] = input
        revision++
        previewJob?.cancel()
        exportJob?.cancel()
        _state.value = EditorState(input)
        if (automaticPreview && input.error() == null) refresh(debounce = true)
    }
    fun refresh(debounce: Boolean = false) {
        val input = _state.value.input
        if (input.error() != null) return
        val generation = ++revision
        previewJob?.cancel()
        exportJob?.cancel()
        _state.value = EditorState(input, loading = true)
        previewJob = viewModelScope.launch {
            try {
                if (debounce) delay(450)
                val start = System.nanoTime()
                val image = gateway.render(input, QrFormat.PNG, true)
                if (generation == revision) _state.value = _state.value.copy(preview = image, loading = false)
                if (BuildConfig.DEBUG) runCatching { android.util.Log.d("GqrPerf", "preview_request_ms=${(System.nanoTime() - start) / 1_000_000}") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation == revision) _state.value = _state.value.copy(loading = false,
                    error = if (e is GatewayException) e.message else "Não foi possível actualizar a pré-visualização.")
            }
        }
    }
    fun generate(format: QrFormat) {
        val snapshot = _state.value
        if (_saving.value || snapshot.loading || snapshot.exporting || snapshot.input.error() != null || snapshot.preview == null) return
        val generation = revision
        exportJob?.cancel()
        _state.value = snapshot.copy(exporting = true, export = null, error = null)
        exportJob = viewModelScope.launch {
            try {
                val image = gateway.render(snapshot.input, format, false)
                if (generation == revision) {
                    generatedInput = snapshot.input
                    _state.value = _state.value.copy(export = image, exporting = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation == revision) _state.value = _state.value.copy(exporting = false,
                    error = if (e is GatewayException) e.message else "Não foi possível gerar o código.")
            }
        }
    }
}
