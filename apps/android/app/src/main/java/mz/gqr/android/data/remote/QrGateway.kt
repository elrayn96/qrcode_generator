package mz.gqr.android.data.remote

import java.io.IOException
import java.io.StringReader
import java.net.SocketTimeoutException
import java.nio.ByteBuffer
import java.util.zip.CRC32
import java.util.concurrent.TimeUnit
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.*
import mz.gqr.android.domain.model.QrFormat
import mz.gqr.android.domain.model.QrInput
import mz.gqr.android.domain.model.QrStyle
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

data class QrImage(val format: QrFormat, val bytes: ByteArray)
data class QrTemplate(val id: String, val name: String, val style: QrStyle)
class GatewayException(message: String) : IOException(message)

interface QrGateway {
    suspend fun render(input: QrInput, format: QrFormat, preview: Boolean): QrImage
}

class HttpQrGateway(
    baseUrl: String,
    allowLocalHttp: Boolean,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false)
        .build()
) : QrGateway {
    private val base = validatedBase(baseUrl, allowLocalHttp)

    suspend fun templates(): List<QrTemplate> {
        val url = base ?: throw GatewayException("O serviço não está disponível.")
        val request = Request.Builder().url(url.newBuilder().addPathSegments("v1/templates").build())
            .header("Accept", "application/json").build()
        return suspendCancellableCoroutine { continuation ->
            val call = client.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) continuation.resumeWithException(GatewayException("Não foi possível obter os modelos."))
                }
                override fun onResponse(call: Call, response: Response) {
                    try {
                        val result = response.use {
                            if (!it.isSuccessful) throw GatewayException(httpError(it.code))
                            val body = it.body
                            if (body.contentType()?.subtype != "json" || body.source().request(262145))
                                throw GatewayException("Não foi possível apresentar os modelos.")
                            parseTemplates(body.string())
                        }
                        if (continuation.isActive) continuation.resume(result)
                    } catch (e: Exception) {
                        if (continuation.isActive) continuation.resumeWithException(if (e is GatewayException) e else GatewayException("Modelos indisponíveis."))
                    }
                }
            })
        }
    }

    override suspend fun render(input: QrInput, format: QrFormat, preview: Boolean): QrImage {
        val url = base ?: throw GatewayException("O serviço não está disponível.")
        val json = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { input.payload(format, preview) }
        val request = Request.Builder()
            .url(url.newBuilder().addPathSegments(if (preview) "v1/qr/preview" else "v1/qr/generate").build())
            .header("Accept", format.mime)
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()
        return suspendCancellableCoroutine { continuation ->
            val call = client.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) continuation.resumeWithException(
                        GatewayException(if (e is SocketTimeoutException || e is java.io.InterruptedIOException)
                            "A ligação demorou demasiado. Tenta novamente." else "Não foi possível estabelecer ligação. Tenta novamente.")
                    )
                }
                override fun onResponse(call: Call, response: Response) {
                    try {
                        val result = response.use {
                            if (!it.isSuccessful) throw GatewayException(httpError(it.code))
                            val body = it.body
                            val mime = body.contentType()?.let { type -> "${type.type}/${type.subtype}" }
                            if (mime != format.mime) throw GatewayException("Formato de imagem inesperado.")
                            val limit = 32L * 1024 * 1024
                            if (body.contentLength() > limit) throw GatewayException("A imagem excede o limite permitido.")
                            val source = body.source()
                            if (source.request(limit + 1)) throw GatewayException("A imagem excede o limite permitido.")
                            val bytes = source.readByteArray()
                            if (!validImage(format, bytes)) throw GatewayException("Não foi possível apresentar a imagem.")
                            QrImage(format, bytes)
                        }
                        if (continuation.isActive) continuation.resume(result)
                    } catch (e: Exception) {
                        if (continuation.isActive) continuation.resumeWithException(
                            if (e is GatewayException) e else GatewayException("Não foi possível receber a imagem.")
                        )
                    }
                }
            })
        }
    }

    companion object {
        internal fun parseTemplates(raw: String): List<QrTemplate> =
            Json.parseToJsonElement(raw).jsonArray.take(100).mapNotNull { item ->
                runCatching {
                    val obj = item.jsonObject
                    val style = obj.getValue("style").jsonObject
                    val modules = style["modules"]?.jsonObject ?: JsonObject(emptyMap())
                    val background = style["background"]?.jsonObject ?: JsonObject(emptyMap())
                    require(style.keys.all { it in setOf("modules", "background") })
                    require(modules.keys.all { it in setOf("shape", "color") })
                    require(background.keys.all { it == "color" })
                    val parsed = QrStyle(
                        foreground = modules["color"]?.jsonPrimitive?.content ?: "#000000",
                        background = background["color"]?.jsonPrimitive?.content ?: "#FFFFFF",
                        shape = modules["shape"]?.jsonPrimitive?.content ?: "square"
                    )
                    require(parsed.error() == null)
                    QrTemplate(obj.getValue("id").jsonPrimitive.content, obj.getValue("name").jsonPrimitive.content, parsed)
                }.getOrNull()
            }
        internal fun validatedBase(raw: String, allowLocalHttp: Boolean): HttpUrl? {
            val url = raw.toHttpUrlOrNull() ?: return null
            if (url.username.isNotEmpty() || url.password.isNotEmpty() ||
                url.query != null || url.fragment != null || url.encodedPath != "/") return null
            if (url.isHttps) return url
            if (!allowLocalHttp) return null
            val host = url.host
            val ip = host.split('.').map { it.toIntOrNull() }
            val local = host == "localhost" || (ip.size == 4 && ip.all { it != null && it in 0..255 } &&
                (ip[0] == 127 || ip[0] == 10 || (ip[0] == 192 && ip[1] == 168) ||
                    (ip[0] == 172 && (ip[1] ?: -1) in 16..31)))
            return url.takeIf { local }
        }

        internal fun httpError(code: Int) = when (code) {
            400 -> "Verifica os dados introduzidos."
            422 -> "Não foi possível gerar com estes dados e opções. Experimenta reduzir o conteúdo, aumentar a resolução ou ajustar a personalização."
            401, 403 -> "Não foi possível autorizar o pedido."
            413 -> "Conteúdo demasiado grande."
            415 -> "Formato não suportado."
            429 -> "Limite de pedidos atingido. Aguarda e tenta novamente."
            503, 504 -> "O serviço está temporariamente indisponível. Tenta novamente."
            else -> "Não foi possível gerar o código. Tenta novamente."
        }

        internal fun validImage(format: QrFormat, bytes: ByteArray): Boolean {
            if (format == QrFormat.PNG) {
                val signature = byteArrayOf(-119, 80, 78, 71, 13, 10, 26, 10)
                val end = byteArrayOf(0, 0, 0, 0, 73, 69, 78, 68, -82, 66, 96, -126)
                if (bytes.size < 45 || !bytes.copyOfRange(0, 8).contentEquals(signature) ||
                    !bytes.copyOfRange(bytes.size - 12, bytes.size).contentEquals(end)) return false
                val data = ByteBuffer.wrap(bytes)
                data.position(8)
                var first = true
                var idat = false
                while (data.remaining() >= 12) {
                    val length = data.int
                    if (length < 0 || length > data.remaining() - 8) return false
                    val offset = data.position()
                    val type = data.int
                    if (first) {
                        if (type != 0x49484452 || length != 13) return false
                        val width = data.getInt(data.position())
                        val height = data.getInt(data.position() + 4)
                        // 2048px QR + 2*16px frame + floor(2048/6) label.
                        if (width !in 1..2080 || height !in 1..2421) return false
                        first = false
                    }
                    if (type == 0x49444154) idat = true
                    data.position(offset + 4 + length)
                    val crc = CRC32().apply { update(bytes, offset, length + 4) }
                    if (data.int != crc.value.toInt()) return false
                    if (type == 0x49454e44) return idat && length == 0 && !data.hasRemaining()
                }
                return false
            }
            return runCatching {
                val text = bytes.toString(Charsets.UTF_8)
                require(!text.contains("<!DOCTYPE", ignoreCase = true) && !text.contains("<!ENTITY", ignoreCase = true))
                val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
                val builder = factory.newDocumentBuilder().apply {
                    setEntityResolver { _, _ -> throw org.xml.sax.SAXException("External entity forbidden") }
                }
                val root = builder.parse(org.xml.sax.InputSource(StringReader(text))).documentElement
                root.localName == "svg" && root.namespaceURI == "http://www.w3.org/2000/svg"
            }.getOrDefault(false)
        }
    }
}
