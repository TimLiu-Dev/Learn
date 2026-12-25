package ex18

import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * Stands for the Android Keystore, which does not exist on your computer. Do not change this file.
 * On a phone: KeyGenerator.getInstance("AES", "AndroidKeyStore"), and the key never leaves the system.
 */
class KeyHolder {
    private var key: SecretKey? = null

    fun create() { key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey() }
    fun delete() { key = null }
    fun start(cipher: Cipher, mode: Int, parameters: java.security.spec.AlgorithmParameterSpec? = null) =
        cipher.init(mode, key ?: error("There is no key"), parameters)
}
