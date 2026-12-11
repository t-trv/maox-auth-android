package vn.maox.auth.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Lưu token mã hoá AES-GCM, khoá nằm trong Android Keystore (không rời thiết bị). */
class TokenStore(context: Context) {
    private val prefs = context.getSharedPreferences("maox_session", Context.MODE_PRIVATE)

    var access: String? = read("access")
        private set
    var refresh: String? = read("refresh")
        private set
    var mustChangePassword: Boolean = read("must_change") == "1"
        private set

    fun save(access: String, refresh: String, mustChange: Boolean) {
        this.access = access
        this.refresh = refresh
        mustChangePassword = mustChange
        prefs.edit()
            .putString("access", encrypt(access))
            .putString("refresh", encrypt(refresh))
            .putString("must_change", encrypt(if (mustChange) "1" else "0"))
            .apply()
    }

    fun clear() {
        access = null
        refresh = null
        mustChangePassword = false
        prefs.edit().clear().apply()
    }

    private fun read(name: String): String? = prefs.getString(name, null)?.let { runCatching { decrypt(it) }.getOrNull() }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: String): String {
        val c = Cipher.getInstance(TRANSFORM).apply { init(Cipher.ENCRYPT_MODE, key()) }
        return Base64.encodeToString(c.iv + c.doFinal(plain.toByteArray()), Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String {
        val raw = Base64.decode(stored, Base64.NO_WRAP)
        val c = Cipher.getInstance(TRANSFORM).apply {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, raw, 0, IV_LEN))
        }
        return String(c.doFinal(raw, IV_LEN, raw.size - IV_LEN))
    }

    private companion object {
        const val ALIAS = "maox_tokens"
        const val TRANSFORM = "AES/GCM/NoPadding"
        const val IV_LEN = 12
    }
}
