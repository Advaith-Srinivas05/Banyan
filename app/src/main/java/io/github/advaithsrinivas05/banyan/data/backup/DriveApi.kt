package io.github.advaithsrinivas05.banyan.data.backup

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Why Drive couldn't be used. */
sealed class DriveProblem(message: String) : IOException(message) {
    class SignInNeeded : DriveProblem("Google needs you to sign in again.")

    class NotAllowed : DriveProblem("Banyan needs permission to save files in your Drive.")

    /** Drive answered with an error; the [code] is for looking it up. */
    class Refused(code: Int) : DriveProblem("Google Drive had a problem (error $code). Try again later.")

    class Full : DriveProblem("Your Google storage is full. Free up some space and try again.")
}

/** A backup in Drive. [locked] if it needs a password; [phone] is the one that made it. */
data class DriveFile(val id: String, val madeAt: Long, val size: Long, val locked: Boolean, val phone: String?)

/** The few Drive calls that backups need. All of them block. */
class DriveApi(private val token: String, private val base: String) {
    @Serializable
    private data class Metadata(
        val name: String,
        val mimeType: String,
        val appProperties: Map<String, String>,
        val parents: List<String>? = null
    )

    @Serializable
    private data class Item(
        val id: String,
        val createdTime: String = "",
        val size: Long = 0,
        val appProperties: Map<String, String> = emptyMap()
    )

    @Serializable private data class Items(val files: List<Item> = emptyList(), val nextPageToken: String? = null)

    @Serializable private data class User(val emailAddress: String)

    @Serializable private data class About(val user: User)

    /** The address of the account signed in to. */
    fun email(): String = get("/drive/v3/about?fields=${"user(emailAddress)".enc()}", About.serializer()).user.emailAddress

    /** Every backup Banyan has put in this Drive, newest first. */
    fun list(): List<DriveFile> = find("backup")
        .map {
            DriveFile(
                it.id,
                Instant.parse(it.createdTime).toEpochMilli(),
                it.size,
                it.appProperties["locked"] == "1",
                it.appProperties["phone"]
            )
        }
        .sortedByDescending { it.madeAt }

    /** Puts [file] in the Banyan folder, making the folder first if it isn't there. */
    fun upload(file: File, name: String, locked: Boolean, phone: String) {
        val folder = (find("folder").firstOrNull() ?: createFolder()).id
        val about = mapOf(KIND to "backup", "locked" to if (locked) "1" else "0", "phone" to phone)
        val start = open("/upload/drive/v3/files?uploadType=resumable", "POST")
        start.setRequestProperty("X-Upload-Content-Type", BACKUP_TYPE)
        start.setRequestProperty("X-Upload-Content-Length", file.length().toString())
        val to =
            start.send(Metadata(name, BACKUP_TYPE, about, listOf(folder))) { getHeaderField("Location") }
                ?: throw IOException("No upload address")
        val put = connect(URL(to), "PUT")
        put.doOutput = true
        put.setFixedLengthStreamingMode(file.length())
        put.use {
            file.inputStream().use { input -> outputStream.use { input.copyTo(it) } }
            check()
        }
    }

    fun download(id: String, to: File) = open("/drive/v3/files/$id?alt=media", "GET").use {
        check()
        val size = inputStream.use { input -> to.outputStream().use { input.copyTo(it) } }
        if (contentLengthLong > size) throw IOException("The download was cut off")
    }

    fun delete(id: String) = open("/drive/v3/files/$id", "DELETE").use { check() }

    private fun createFolder(): Item = open("/drive/v3/files?fields=id", "POST")
        .send(Metadata("Banyan", "application/vnd.google-apps.folder", mapOf(KIND to "folder"))) { read(Item.serializer()) }

    private fun find(kind: String): List<Item> = buildList {
        val q = "appProperties has { key='$KIND' and value='$kind' } and trashed = false".enc()
        val fields = "nextPageToken,files(id,createdTime,size,appProperties)".enc()
        var page = ""
        do {
            val items = get("/drive/v3/files?q=$q&fields=$fields&pageSize=100$page", Items.serializer())
            addAll(items.files)
            page = "&pageToken=${items.nextPageToken.orEmpty().enc()}"
        } while (items.nextPageToken != null)
    }

    private fun String.enc() = URLEncoder.encode(this, "UTF-8")

    private fun open(path: String, method: String) = connect(URL(base + path), method)

    private fun connect(url: URL, method: String) = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = method
        connectTimeout = 20_000
        readTimeout = 60_000
        // The token is for Google alone, so it is never carried on to another address.
        instanceFollowRedirects = false
        setRequestProperty("Authorization", "Bearer $token")
    }

    private fun <T> HttpURLConnection.use(block: HttpURLConnection.() -> T): T = try {
        block()
    } finally {
        disconnect()
    }

    private fun <T> HttpURLConnection.send(body: Metadata, block: HttpURLConnection.() -> T): T = use {
        doOutput = true
        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        outputStream.use { it.write(json.encodeToString(Metadata.serializer(), body).toByteArray()) }
        check()
        block()
    }

    private fun <T> get(path: String, type: KSerializer<T>): T = open(path, "GET").use {
        check()
        read(type)
    }

    private fun <T> HttpURLConnection.read(type: KSerializer<T>): T = try {
        json.decodeFromString(type, inputStream.use { it.readBytes() }.decodeToString())
    } catch (e: IllegalArgumentException) {
        throw IOException("Drive gave an answer Banyan can't read", e)
    }

    private fun HttpURLConnection.check() {
        if (responseCode in 200..299) return
        val why = errorStream?.use { it.readBytes() }?.decodeToString().orEmpty()
        throw when {
            responseCode == 401 -> DriveProblem.SignInNeeded()
            "storageQuotaExceeded" in why -> DriveProblem.Full()
            "insufficientPermissions" in why -> DriveProblem.NotAllowed()
            else -> DriveProblem.Refused(responseCode)
        }
    }

    private companion object {
        const val KIND = "banyan"
        const val BACKUP_TYPE = "application/octet-stream"
        val json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    }
}
