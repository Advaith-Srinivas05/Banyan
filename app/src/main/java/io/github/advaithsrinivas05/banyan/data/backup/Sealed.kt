package io.github.advaithsrinivas05.banyan.data.backup

import java.io.DataInputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.io.PushbackInputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.text.Normalizer
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

// Other apps read this layout too, so any change to it needs a new version byte.
internal val SEALED_MARK = "BANYAN".toByteArray()
private const val SEALED_VERSION: Byte = 1
private const val SALT = 16
private const val NONCE_PREFIX = 7
private const val TAG = 16
internal const val HEADER = 6 + 1 + 4 + SALT + NONCE_PREFIX
internal const val PIECE = 1 shl 20

/** How many times a password is hashed. Each guess costs this much too. */
private const val ROUNDS = 600_000

// A made-up file mustn't be able to keep the phone hashing for hours.
private const val MAX_ROUNDS = 10_000_000

/** A backup's encryption key, with the [salt] and [rounds] that make it again from its password. */
class BackupKey(val salt: ByteArray, val rounds: Int, val bytes: ByteArray) {
    companion object {
        /** The key for [password]; takes about a second. */
        fun from(password: String, salt: ByteArray = random(SALT), rounds: Int = ROUNDS): BackupKey {
            // The same letters can be typed as different code points; NFC makes them one.
            val chars = Normalizer.normalize(password, Normalizer.Form.NFC).toCharArray()
            val spec = PBEKeySpec(chars, salt, rounds, 256)
            return BackupKey(salt, rounds, SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded)
        }

        /** A key no password makes, for a copy only this phone opens. */
        fun random() = BackupKey(ByteArray(SALT), 0, random(32))

        private fun random(size: Int) = ByteArray(size).also { SecureRandom().nextBytes(it) }
    }
}

/** One piece's cipher: its nonce holds its place and whether it is the last, so pieces can't be moved or cut off. */
private fun cipher(mode: Int, key: BackupKey, header: ByteArray, index: Int, last: Boolean): Cipher {
    val nonce = ByteBuffer.allocate(12).put(header, HEADER - NONCE_PREFIX, NONCE_PREFIX).putInt(index).put(if (last) 1 else 0)
    return Cipher.getInstance("AES/GCM/NoPadding").apply {
        init(mode, SecretKeySpec(key.bytes, "AES"), GCMParameterSpec(TAG * 8, nonce.array()))
        updateAAD(header)
    }
}

/** Encrypts what is written to it into [out], in pieces. [close] writes the last one. */
internal class SealedOutput(private val out: OutputStream, private val key: BackupKey) : OutputStream() {
    private val header = ByteBuffer.allocate(HEADER)
        .put(SEALED_MARK)
        .put(SEALED_VERSION)
        .putInt(key.rounds)
        .put(key.salt)
        .put(ByteArray(NONCE_PREFIX).also { SecureRandom().nextBytes(it) })
        .array()
    private val piece = ByteArray(PIECE)
    private var filled = 0
    private var index = 0
    private var closed = false

    init {
        out.write(header)
    }

    override fun write(b: Int) = write(byteArrayOf(b.toByte()))

    override fun write(b: ByteArray, off: Int, len: Int) {
        var from = off
        while (from < off + len) {
            // A full piece waits for more to come, since the last one is marked.
            if (filled == PIECE) seal(last = false)
            val n = minOf(PIECE - filled, off + len - from)
            b.copyInto(piece, filled, from, from + n)
            filled += n
            from += n
        }
    }

    private fun seal(last: Boolean) {
        out.write(cipher(Cipher.ENCRYPT_MODE, key, header, index++, last).doFinal(piece, 0, filled))
        filled = 0
    }

    override fun close() {
        if (closed) return
        closed = true
        out.use { seal(last = true) }
    }
}

/**
 * Decrypts a file [SealedOutput] wrote. [keyFor] gives the key for the file's salt and rounds. A first piece that
 * doesn't open means [BackupProblem.WrongPassword], a later one [BackupProblem.Damaged].
 */
internal class SealedInput(source: InputStream, keyFor: (salt: ByteArray, rounds: Int) -> BackupKey) : InputStream() {
    private val input = PushbackInputStream(source)
    private val header = ByteArray(HEADER)
    private val key: BackupKey
    private var piece = ByteArray(0)
    private var at = 0
    private var index = 0
    private var last = false

    init {
        try {
            DataInputStream(input).readFully(header)
        } catch (e: EOFException) {
            throw BackupProblem.Damaged(e)
        }
        val fields = ByteBuffer.wrap(header, SEALED_MARK.size, HEADER - SEALED_MARK.size)
        if (fields.get() > SEALED_VERSION) throw BackupProblem.TooNew()
        val rounds = fields.getInt()
        if (rounds !in 0..MAX_ROUNDS) throw BackupProblem.Damaged()
        key = keyFor(ByteArray(SALT).also { fields.get(it) }, rounds)
        next()
    }

    private fun next() {
        val sealed = ByteArray(PIECE + TAG)
        var n = 0
        while (n < sealed.size) {
            val read = input.read(sealed, n, sealed.size - n)
            if (read < 0) break
            n += read
        }
        val more = input.read()
        if (more >= 0) input.unread(more)
        last = more < 0
        if (n < TAG) throw BackupProblem.Damaged()
        piece = try {
            cipher(Cipher.DECRYPT_MODE, key, header, index, last).doFinal(sealed, 0, n)
        } catch (e: AEADBadTagException) {
            throw if (index == 0) BackupProblem.WrongPassword(e) else BackupProblem.Damaged(e)
        }
        index++
        at = 0
    }

    override fun read(): Int = ByteArray(1).let { if (read(it, 0, 1) < 0) -1 else it[0].toInt() and 0xFF }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (len == 0) return 0
        while (at == piece.size) {
            if (last) return -1
            next()
        }
        val n = minOf(len, piece.size - at)
        piece.copyInto(b, off, at, at + n)
        at += n
        return n
    }

    override fun close() = input.close()
}
