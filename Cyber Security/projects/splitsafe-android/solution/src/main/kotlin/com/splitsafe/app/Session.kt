package com.splitsafe.app

import android.content.Context
import android.util.Base64
import android.util.Log
import java.io.File
import java.security.GeneralSecurityException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

/** Keeps the login of the user, also after a restart. */
class Session(private val context: Context) {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    fun login(token: String) {
        Log.d("Session", "login")
        val cipher = Cipher.getInstance(AES_GCM).apply { init(Cipher.ENCRYPT_MODE, AppGraph.keys.key()) }
        val sealed = cipher.iv + cipher.doFinal(token.toByteArray())
        prefs.edit().putString("token", Base64.encodeToString(sealed, Base64.NO_WRAP)).apply()
    }

    /** null: not logged in. Also when the key is gone, or somebody changed the file. */
    fun token(): String? = try {
        prefs.getString("token", null)?.let { Base64.decode(it, Base64.NO_WRAP) }?.takeIf { it.size > IV }?.let { sealed ->
            val cipher = Cipher.getInstance(AES_GCM).apply { init(Cipher.DECRYPT_MODE, AppGraph.keys.key(), GCMParameterSpec(128, sealed, 0, IV)) }
            String(cipher.doFinal(sealed, IV, sealed.size - IV))
        }
    } catch (_: GeneralSecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    /** After this, nothing of the user is left on the device. */
    fun logout() {
        prefs.edit().clear().commit()
        File(context.filesDir, "exports").deleteRecursively()
        context.cacheDir.listFiles().orEmpty().forEach { it.deleteRecursively() }
    }

    private companion object {
        const val AES_GCM = "AES/GCM/NoPadding"
        const val IV = 12
    }
}
