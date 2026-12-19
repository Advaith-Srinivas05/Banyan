package io.github.advaithsrinivas05.banyan.data.db

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The SQLCipher key: 32 random bytes made once, stored in a file encrypted by a
 * non-exportable Android Keystore key. Losing the Keystore key makes the database unreadable.
 */
object DatabaseKey {
    private const val ALIAS = "banyan_db"
    private const val IV_SIZE = 12

    fun get(context: Context): ByteArray {
        val file = AtomicFile(File(context.noBackupFilesDir, "db.key"))
        val raw =
            if (file.baseFile.exists()) {
                unwrap(file.readFully())
            } else {
                ByteArray(32).also { key ->
                    SecureRandom().nextBytes(key)
                    val out = file.startWrite()
                    out.write(wrap(key))
                    file.finishWrite(out)
                }
            }
        // The x'<hex>' form is a raw key: SQLCipher skips its deliberately slow PBKDF2 step on every open.
        return "x'${raw.joinToString("") { "%02x".format(it) }}'".toByteArray()
    }

    private fun keystoreKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as SecretKey?)?.let { return it }
        val spec =
            KeyGenParameterSpec
                .Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        return KeyGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            .apply { init(spec) }
            .generateKey()
    }

    /** Encrypts [key] with the Keystore key, so only this app on this phone can read it back with [unwrap]. */
    fun wrap(key: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, keystoreKey()) }
        return cipher.iv + cipher.doFinal(key)
    }

    fun unwrap(blob: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keystoreKey(), GCMParameterSpec(128, blob, 0, IV_SIZE))
        return cipher.doFinal(blob, IV_SIZE, blob.size - IV_SIZE)
    }
}
