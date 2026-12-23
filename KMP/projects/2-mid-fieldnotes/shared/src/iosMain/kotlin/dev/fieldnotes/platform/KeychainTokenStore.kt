package dev.fieldnotes.platform

import dev.fieldnotes.remote.TokenStore
import dev.fieldnotes.remote.Tokens
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

/** Errors are IOExceptions, so a sync answers "try later". An uncaught exception would end the app. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class KeychainTokenStore : TokenStore {
    override suspend fun read(): Tokens? = withContext(Dispatchers.IO) {
        query { query ->
            CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
            memScoped {
                val result = alloc<CFTypeRefVar>()
                val status = SecItemCopyMatching(query, result.ptr)
                if (status == errSecItemNotFound) return@memScoped null
                if (status != errSecSuccess) throw IOException("Keychain read failed: $status")
                val data = CFBridgingRelease(result.value) as NSData
                val text = NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
                text?.let { Json.decodeFromString<Tokens>(it) }
            }
        }
    }

    override suspend fun write(tokens: Tokens?): Unit = withContext(Dispatchers.IO) {
        query { SecItemDelete(it) }
        if (tokens == null) return@withContext
        @Suppress("CAST_NEVER_SUCCEEDS")
        val data = (Json.encodeToString(tokens) as NSString).dataUsingEncoding(NSUTF8StringEncoding)
        query { query ->
            // AfterFirstUnlock: background sync can read it while the phone is locked.
            // ThisDeviceOnly: it is not restored onto another phone.
            CFDictionaryAddValue(query, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
            withRetained(data) { CFDictionaryAddValue(query, kSecValueData, it) }
            val status = SecItemAdd(query, null)
            if (status != errSecSuccess) throw IOException("Keychain write failed: $status")
        }
    }

    /** Builds the dictionary that identifies our item, and always releases it afterwards. */
    private fun <T> query(block: (CFMutableDictionaryRef?) -> T): T {
        val query = CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
        try {
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            withRetained("dev.fieldnotes") { CFDictionaryAddValue(query, kSecAttrService, it) }
            withRetained("session") { CFDictionaryAddValue(query, kSecAttrAccount, it) }
            return block(query)
        } finally {
            CFRelease(query)
        }
    }

    // CFBridgingRetain adds one reference and the dictionary adds its own, so we give ours back.
    private inline fun withRetained(value: Any?, block: (platform.CoreFoundation.CFTypeRef?) -> Unit) {
        val reference = CFBridgingRetain(value)
        try { block(reference) } finally { CFRelease(reference) }
    }
}
