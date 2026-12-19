package io.github.advaithsrinivas05.banyan.data.backup

import java.io.ByteArrayOutputStream
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SealedTest {
    private val key = BackupKey.random()

    private fun seal(plain: ByteArray) = ByteArrayOutputStream().also { out ->
        SealedOutput(out, key).use { it.write(plain) }
    }.toByteArray()

    private fun open(sealed: ByteArray, with: BackupKey = key) = SealedInput(sealed.inputStream()) { _, _ -> with }.use { it.readBytes() }

    @Test
    fun opensWhatItSealedAtEveryEdgeOfAPiece() {
        listOf(0, 1, PIECE - 1, PIECE, PIECE + 1, 2 * PIECE, 2 * PIECE + 5).forEach { size ->
            val plain = Random(size).nextBytes(size)
            assertArrayEquals("$size bytes", plain, open(seal(plain)))
        }
    }

    @Test
    fun noticesPiecesCutOffMovedOrChanged() {
        val sealed = seal(Random(1).nextBytes(2 * PIECE + 5))
        val piece = PIECE + 16
        fun damaged(bytes: ByteArray) = assertThrows(BackupProblem.Damaged::class.java) { open(bytes) }
        damaged(sealed.copyOf(HEADER + 2 * piece))
        damaged(sealed.copyOf(sealed.size - 1))
        damaged(sealed.copyOf(HEADER - 1))
        damaged(sealed.clone().also { it[HEADER + piece + 9]++ })
        damaged(sealed.copyOf(HEADER + piece) + sealed.copyOfRange(HEADER, sealed.size))
    }

    @Test
    fun refusesTheWrongKeyAndAChangedHeader() {
        val sealed = seal("hello".toByteArray())
        assertThrows(BackupProblem.WrongPassword::class.java) { open(sealed, BackupKey.random()) }
        assertThrows(BackupProblem.WrongPassword::class.java) { open(sealed.clone().also { it[12]++ }) }
        assertThrows(BackupProblem.TooNew::class.java) { open(sealed.clone().also { it[6] = 2 }) }
        // Two billion rounds would keep the phone busy for hours.
        assertThrows(BackupProblem.Damaged::class.java) { open(sealed.clone().also { it[7] = 0x7F }) }
    }

    @Test
    fun makesTheStandardKeyFromAPassword() {
        // A published PBKDF2-HMAC-SHA256 test vector, so other apps can make the same key.
        val bytes = BackupKey.from("password", "salt".toByteArray(), 2).bytes
        assertEquals("ae4d0c95af6b46d32d0adff928f06dd02a303f8ef3c251dfd6e2d85a95474c43", bytes.joinToString("") { "%02x".format(it) })
        // é typed as one character or two.
        val salt = ByteArray(16)
        assertArrayEquals(BackupKey.from("caf\u00e9", salt, 2).bytes, BackupKey.from("cafe\u0301", salt, 2).bytes)
    }
}
