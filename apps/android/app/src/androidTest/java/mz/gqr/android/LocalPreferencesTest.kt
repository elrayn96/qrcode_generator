package mz.gqr.android

import androidx.test.platform.app.InstrumentationRegistry
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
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
        // Instrumentation runs under the target application's UID, not the test APK's UID.
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "ux-${UUID.randomUUID()}")
        check(directory.mkdirs()) { "Não foi possível criar a pasta temporária do teste." }
        val file = File(directory, "settings.preferences_pb")
        val job = SupervisorJob()
        val scope = CoroutineScope(Dispatchers.IO + job)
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
            job.cancelAndJoin()
            directory.deleteRecursively()
        }
    }
}
