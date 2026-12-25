package com.splitsafe.app

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** The parts that tests replace. The Android Keystore does not exist on a computer. */
object AppGraph {
    var keys: KeyHolder = KeystoreKeys
    var payments: Payments = Payments { _, _ -> }
    var server: String = "https://api.splitsafe.example"
}

fun interface Payments {
    fun pay(toUser: Long, cents: Long)
}

/** Gives a key for AES/GCM. The key never leaves the Keystore. You do not have to change this file. */
fun interface KeyHolder {
    fun key(): SecretKey
}

object KeystoreKeys : KeyHolder {
    override fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey("session", null) as SecretKey?)?.let { return it }
        val spec = KeyGenParameterSpec.Builder("session", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply { init(spec) }.generateKey()
    }
}
