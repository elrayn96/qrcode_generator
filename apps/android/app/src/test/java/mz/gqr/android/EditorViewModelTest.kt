package mz.gqr.android

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.test.*
import mz.gqr.android.data.remote.*
import mz.gqr.android.domain.model.*
import mz.gqr.android.feature.editor.EditorViewModel
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelTest {
    @Test fun outdatedInFlightResponseNeverReplacesNewPreview() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val fake = object : QrGateway {
                override suspend fun render(input: QrInput, format: QrFormat, preview: Boolean): QrImage {
                    if (input.value == "antigo") withContext(NonCancellable) { delay(1200) }
                    else delay(10)
                    return QrImage(format, input.value.toByteArray())
                }
            }
            val editor = EditorViewModel(fake)
            editor.selectType(QrType.TEXT)
            editor.update("antigo")
            advanceTimeBy(500)
            editor.update("novo")
            assertNull(editor.state.value.preview)
            advanceUntilIdle()
            assertArrayEquals("novo".toByteArray(), editor.state.value.preview!!.bytes)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test fun debounceCancelsOldPreviewAndInvalidatesExport() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val calls = mutableListOf<String>()
            val fake = object : QrGateway {
                override suspend fun render(input: QrInput, format: QrFormat, preview: Boolean): QrImage {
                    calls.add(input.value)
                    delay(100)
                    return QrImage(format, input.value.toByteArray())
                }
            }
            val editor = EditorViewModel(fake)
            editor.selectType(QrType.TEXT)
            editor.update("antigo")
            advanceTimeBy(200)
            editor.update("novo")
            advanceUntilIdle()
            assertEquals(listOf("novo"), calls)
            assertArrayEquals("novo".toByteArray(), editor.state.value.preview!!.bytes)
            editor.generate(QrFormat.SVG)
            advanceUntilIdle()
            assertNotNull(editor.state.value.export)
            editor.update("")
            assertNull(editor.state.value.preview)
            assertNull(editor.state.value.export)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
