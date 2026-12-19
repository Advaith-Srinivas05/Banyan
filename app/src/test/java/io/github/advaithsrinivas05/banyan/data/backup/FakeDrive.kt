package io.github.advaithsrinivas05.banyan.data.backup

import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import kotlin.concurrent.thread
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Answers the Drive calls Banyan makes, the way Google does, from files kept in memory. */
internal class FakeDrive : AutoCloseable {
    class Stored(val id: String, val about: JsonObject, var bytes: ByteArray, val made: Int) {
        val props get() = about["appProperties"]!!.jsonObject.mapValues { it.value.jsonPrimitive.content }
        val name get() = about["name"]!!.jsonPrimitive.content
    }

    private class Request(val method: String, val path: String, val token: String?, val body: ByteArray)

    private val socket = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
    private var made = 0
    val base = "http://127.0.0.1:${socket.localPort}"
    val files = mutableListOf<Stored>()

    /** The tokens Drive takes. */
    var tokens = setOf("good")

    /** Set to have every call but the sign-in refused with this code and reason. */
    var refuse: Pair<Int, String>? = null

    init {
        thread(isDaemon = true) { while (!socket.isClosed) runCatching { socket.accept().use(::answer) } }
    }

    fun add(about: String, bytes: ByteArray = ByteArray(0)) =
        Stored("id$made", Json.parseToJsonElement(about).jsonObject, bytes, made++).also { files += it }

    private fun answer(s: Socket) {
        val r = read(s.getInputStream())
        val id = r.path.substringBefore('?').substringAfterLast('/')
        val refused = refuse
        val (code, body, header) = when {
            r.token !in tokens -> Triple(401, "{}".toByteArray(), "")
            refused != null -> Triple(refused.first, """{"error":{"errors":[{"reason":"${refused.second}"}]}}""".toByteArray(), "")
            r.path.startsWith("/drive/v3/about") -> ok("""{"user":{"emailAddress":"asha@example.com"}}""")
            r.path.startsWith("/upload/") -> add(r.body.decodeToString()).let {
                Triple(200, ByteArray(0), "Location: $base/put/${it.id}\r\n")
            }
            r.method == "PUT" -> {
                files.first { it.id == id }.bytes = r.body
                ok("{}")
            }
            r.method == "POST" -> ok("""{"id":"${add(r.body.decodeToString()).id}"}""")
            r.method == "DELETE" -> {
                files.removeAll { it.id == id }
                Triple(204, ByteArray(0), "")
            }
            "alt=media" in r.path -> Triple(200, files.first { it.id == id }.bytes, "")
            else -> list(r.path)
        }
        s.getOutputStream().run {
            write("HTTP/1.1 $code X\r\nContent-Length: ${body.size}\r\n${header}Connection: close\r\n\r\n".toByteArray())
            write(body)
            flush()
        }
    }

    private fun ok(json: String) = Triple(200, json.toByteArray(), "")

    /** Two at a time, so reading past the first page is tested. */
    private fun list(path: String): Triple<Int, ByteArray, String> {
        val args = path.substringAfter('?').split('&').associate {
            it.substringBefore('=') to
                URLDecoder.decode(it.substringAfter('='), "UTF-8")
        }
        val kind = Regex("value='(.*?)'").find(args.getValue("q"))!!.groupValues[1]
        val from = args["pageToken"]?.toInt() ?: 0
        val all = files.filter { it.props["banyan"] == kind }
        val page = all.drop(from).take(2).joinToString(",") { f ->
            val time = "2026-12-%02dT10:00:00.000Z".format(1 + f.made)
            """{"id":"${f.id}","createdTime":"$time","size":"${f.bytes.size}","appProperties":${f.about["appProperties"]}}"""
        }
        val next = if (from + 2 < all.size) """"nextPageToken":"${from + 2}",""" else ""
        return ok("""{$next"files":[$page]}""")
    }

    private fun read(input: InputStream): Request {
        fun line() = buildString {
            while (true) {
                val c = input.read()
                if (c == -1 || c == '\n'.code) break
                if (c != '\r'.code) append(c.toChar())
            }
        }
        val (method, path) = line().split(' ')
        val headers = generateSequence { line().ifEmpty { null } }.associate {
            it.substringBefore(':').lowercase() to
                it.substringAfter(": ")
        }
        val body = input.readNBytes(headers["content-length"]?.toInt() ?: 0)
        return Request(method, path, headers["authorization"]?.removePrefix("Bearer "), body)
    }

    override fun close() = socket.close()
}
