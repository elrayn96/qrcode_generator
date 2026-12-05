package mz.gqr.android

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class AmbienteTest {
    @Serializable
    data class Exemplo(val type: String)

    @Test
    fun serializacaoDisponivel() {
        val original = Exemplo("url")
        assertEquals(original, Json.decodeFromString<Exemplo>(Json.encodeToString(original)))
    }
}
