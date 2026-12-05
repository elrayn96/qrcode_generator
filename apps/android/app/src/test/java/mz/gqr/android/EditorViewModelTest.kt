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
    @Test fun contactPhoneEditKeepsNameAndOtherFields() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val editor = EditorViewModel(object : QrGateway {
                override suspend fun render(input: QrInput, format: QrFormat, preview: Boolean) =
                    QrImage(format, byteArrayOf(1))
            })
            editor.preferences(false, 1024)
            editor.selectType(QrType.CONTACT)
            editor.update("Ana")
            editor.updateField("email", "ana@example.com")
            editor.updatePhone("912345678", "+351912345678", "PT", false)
            assertEquals("Ana", editor.state.value.input.value)
            assertEquals("ana@example.com", editor.state.value.input.field("email"))
            assertEquals("+351912345678", editor.state.value.input.phoneWire)
            editor.updatePhone("", null, "PT", false)
            assertNull(editor.state.value.input.error())
        } finally { Dispatchers.resetMain() }
    }
    @Test fun phoneEditKeepsSmsAndManualPreviewDoesNotRequest() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val calls = mutableListOf<QrInput>()
            val fake = object : QrGateway {
                override suspend fun render(input: QrInput, format: QrFormat, preview: Boolean): QrImage {
                    calls.add(input)
                    return QrImage(format, byteArrayOf(1))
                }
            }
            val editor = EditorViewModel(fake)
            editor.preferences(false, 1024)
            editor.selectType(QrType.SMS)
            editor.updateField("message", "Olá\nMundo")
            editor.updatePhone("84 000 0000", "+258840000000", "MZ", false)
            advanceUntilIdle()
            assertTrue(calls.isEmpty())
            assertEquals("Olá\nMundo", editor.state.value.input.field("message"))
            editor.refresh()
            advanceUntilIdle()
            assertEquals("Olá\nMundo", calls.single().field("message"))
            editor.selectType(QrType.LOCATION)
            editor.updateLocation(-25.9, 32.6)
            editor.updateLocation(91.0, 32.6)
            assertEquals("-25.9", editor.state.value.input.value)
            assertEquals("32.6", editor.state.value.input.field("longitude"))
        } finally { Dispatchers.resetMain() }
    }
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
