package com.ark.filemanager.vault

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.InputStream
import java.io.OutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.CipherOutputStream
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-256-GCM encryption backed by Android Keystore.
 * Key never leaves the secure hardware element.
 *
 * Wire format: [12-byte random IV][GCM ciphertext + 16-byte auth tag]
 */
object VaultCrypto {

    private const val KEY_ALIAS        = "ark_vault_key_v1"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION   = "AES/GCM/NoPadding"
    private const val GCM_IV_LENGTH    = 12
    private const val GCM_TAG_BITS     = 128

    // ─── Key Management ───────────────────────────────────────────────────────
    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()

        return KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE
        ).apply { init(spec) }.generateKey()
    }

    // ─── Encrypt ──────────────────────────────────────────────────────────────
    fun encrypt(input: InputStream, output: OutputStream) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        output.write(cipher.iv)                        // prepend 12-byte IV
        CipherOutputStream(output, cipher).use { cos ->
            input.copyTo(cos, bufferSize = 65_536)
        }
    }

    // ─── Decrypt ──────────────────────────────────────────────────────────────
    fun decrypt(input: InputStream, output: OutputStream) {
        val iv = ByteArray(GCM_IV_LENGTH).also { buf ->
            var read = 0
            while (read < GCM_IV_LENGTH) {
                val n = input.read(buf, read, GCM_IV_LENGTH - read)
                if (n == -1) break
                read += n
            }
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        val buffer = ByteArray(65_536)
        while (true) {
            val count = input.read(buffer)
            if (count == -1) break
            cipher.update(buffer, 0, count)?.let { output.write(it) }
        }
        cipher.doFinal()?.let { output.write(it) }
    }
}