package app.breeze.breeze

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.security.spec.MGF1ParameterSpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource

/**
 * The logins, on this phone: one file, encrypted with a key that is made in
 * the phone's own keystore and never leaves it.
 */
class Vault(private val app: Context, private val file: File) {
    private val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun key(): SecretKey = keys.getKey(NAME, null) as SecretKey? ?: KeyGenerator.getInstance("AES", "AndroidKeyStore").run {
        init(KeyGenParameterSpec.Builder(NAME, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        generateKey()
    }

    @Synchronized
    fun keep(secrets: ByteArray) {
        val c = Cipher.getInstance(GCM).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val new = File(file.path + ".new")
        new.writeBytes(c.iv + c.doFinal(secrets))
        new.renameTo(file)
    }

    /** What there is, and of which kind: see Core.unlocked. */
    fun open(): Pair<Int, ByteArray> {
        try {
            if (file.exists()) {
                val b = file.readBytes()
                val c = Cipher.getInstance(GCM).apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, b, 0, IV)) }
                return 1 to c.doFinal(b, IV, b.size - IV)
            }
        } catch (e: Exception) {
            // The key is gone, or the file is not ours: only pairing again helps.
            Log.w("breeze", "the logins cannot be read", e)
        }
        return from2x()?.let { 2 to it } ?: (0 to ByteArray(0))
    }

    /**
     * What Breeze 2.x kept, or null: its settings as they are, and its logins,
     * each encrypted with one AES key, and that with an RSA key in the phone's
     * keystore.
     */
    private fun from2x(): ByteArray? {
        val all = JSONObject()
        for ((name, value) in app.getSharedPreferences("FlutterSharedPreferences", Context.MODE_PRIVATE).all) all.put(name, "$value")
        try {
            val wrapped = app.getSharedPreferences("FlutterSecureKeyStorage", Context.MODE_PRIVATE)
                .getString("AESVGhpcyBpcyB0aGUga2V5IGZvciBhIHNlY3VyZSBzdG9yYWdlIEFFUyBLZXkK", null)
            val rsa = keys.getKey(app.packageName + ".FlutterSecureStoragePluginKeyOAEP", null)
            if (wrapped != null && rsa != null) {
                val aes = Cipher.getInstance("RSA/ECB/OAEPPadding", "AndroidKeyStoreBCWorkaround").run {
                    init(Cipher.UNWRAP_MODE, rsa, OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT))
                    unwrap(Base64.decode(wrapped, Base64.DEFAULT), "AES", Cipher.SECRET_KEY)
                }
                for ((name, value) in app.getSharedPreferences("FlutterSecureStorage", Context.MODE_PRIVATE).all) {
                    if (value !is String || !name.startsWith(BEFORE)) continue
                    val b = Base64.decode(value, Base64.DEFAULT)
                    val c = Cipher.getInstance(GCM).apply { init(Cipher.DECRYPT_MODE, aes, GCMParameterSpec(128, b, 0, IV)) }
                    all.put(name.removePrefix(BEFORE), String(c.doFinal(b, IV, b.size - IV)))
                }
            }
        } catch (e: Exception) {
            Log.w("breeze", "what 2.x kept cannot be read", e)
        }
        return if (all.length() == 0) null else all.toString().toByteArray()
    }

    private companion object {
        const val NAME = "breeze.logins"
        const val GCM = "AES/GCM/NoPadding"
        const val IV = 12
        const val BEFORE = "VGhpcyBpcyB0aGUgcHJlZml4IGZvciBhIHNlY3VyZSBzdG9yYWdlCg_"
    }
}
