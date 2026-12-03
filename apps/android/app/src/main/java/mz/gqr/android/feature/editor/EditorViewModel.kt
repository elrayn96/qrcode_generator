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
import mz.gqr.android.domain.model.QrFormat
import mz.gqr.android.domain.model.QrInput
import mz.gqr.android.domain.model.QrType
import mz.gqr.android.domain.model.QrStyle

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

    fun beginSave(): QrImage? = _state.value.export?.also { pendingSave = it }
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
    private fun change(input: QrInput) {
        drafts[input.type] = input
        revision++
        previewJob?.cancel()
        exportJob?.cancel()
        _state.value = EditorState(input)
        if (input.error() == null) refresh(debounce = true)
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
                val image = gateway.render(input, QrFormat.PNG, true)
                if (generation == revision) _state.value = _state.value.copy(preview = image, loading = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation == revision) _state.value = _state.value.copy(loading = false, error = e.message ?: "Erro de pré-visualização.")
            }
        }
    }
    fun generate(format: QrFormat) {
        val snapshot = _state.value
        if (snapshot.loading || snapshot.exporting || snapshot.input.error() != null || snapshot.preview == null) return
        val generation = revision
        exportJob?.cancel()
        _state.value = snapshot.copy(exporting = true, export = null, error = null)
        exportJob = viewModelScope.launch {
            try {
                val image = gateway.render(snapshot.input, format, false)
                if (generation == revision) _state.value = _state.value.copy(export = image, exporting = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation == revision) _state.value = _state.value.copy(exporting = false, error = e.message ?: "Erro de geração.")
            }
        }
    }
}
