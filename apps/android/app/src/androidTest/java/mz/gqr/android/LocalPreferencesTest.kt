package mz.gqr.android

import androidx.test.platform.app.InstrumentationRegistry
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mz.gqr.android.core.preferences.LocalPreferences
import mz.gqr.android.domain.model.*
import mz.gqr.android.data.local.ExportFile
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.UUID

class LocalPreferencesTest {
    @Test fun persistsSettingsAndExcludesSensitiveTypes() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().context
        val file = File(context.cacheDir, "ux-${UUID.randomUUID()}.preferences_pb")
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val data = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        val store = LocalPreferences(data)
        try {
            store.format(QrFormat.SVG)
            store.size(512)
            store.auto(false)
            store.enableHistory(true)
            store.add(QrInput(QrType.TEXT, "Conteúdo fictício"))
            store.add(QrInput(QrType.WIFI, "Rede", mapOf("password" to "test1234")))
            val read = LocalPreferences(data).state.first()
            assertEquals(QrFormat.SVG, read.format)
            assertEquals(512, read.size)
            assertFalse(read.automaticPreview)
            assertEquals(listOf(QrType.TEXT), read.history.map { it.type })
            val same = QrInput(QrType.TEXT, "Conteúdo fictício")
            store.add(same, "logical-1", ExportFile("content://media/1", "a.png", QrFormat.PNG, 512, 1, "Pictures/Gen QR"))
            store.add(same.copy(style = same.style.copy(size = 1024)), "logical-1",
                ExportFile("content://media/2", "a.svg", QrFormat.SVG, 1024, 2, "Download/Gen QR"))
            store.add(same, "logical-2")
            val combined = store.state.first().history
            assertEquals(3, combined.size)
            assertEquals(listOf(QrFormat.PNG, QrFormat.SVG), combined.first { it.id == "logical-1" }.exports.map { it.format })
            store.enableHistory(false)
            assertTrue(store.state.first().history.isEmpty())
        } finally {
            scope.cancel()
        }
    }
}
