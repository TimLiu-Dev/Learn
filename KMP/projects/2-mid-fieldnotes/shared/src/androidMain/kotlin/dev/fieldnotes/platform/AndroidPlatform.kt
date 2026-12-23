package dev.fieldnotes.platform

import android.content.Context
import android.util.AtomicFile
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.room3.Room
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.fieldnotes.local.AppDatabase
import dev.fieldnotes.local.buildAppDatabase
import dev.fieldnotes.model.SyncOutcome
import dev.fieldnotes.model.SyncScheduler
import dev.fieldnotes.remote.TokenStore
import dev.fieldnotes.remote.Tokens
import dev.fieldnotes.sync.SyncEngine
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.dsl.module

fun androidModule(context: Context) = module {
    single {
        Room.databaseBuilder<AppDatabase>(context, context.getDatabasePath("notes.db").absolutePath)
            .buildAppDatabase(Dispatchers.IO)
    }
    single<TokenStore> { KeystoreTokenStore(File(context.noBackupFilesDir, "session.bin")) }
    single<SyncScheduler> { WorkManagerScheduler(context) }
}

/** Encrypts tokens with a key that never leaves the Android Keystore. */
class KeystoreTokenStore(path: File) : TokenStore {
    private val file = AtomicFile(path) // a write that is interrupted leaves the old file in place

    override suspend fun read(): Tokens? = withContext(Dispatchers.IO) {
        try {
            val bytes = file.readFully()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, IV_BYTES))
            Json.decodeFromString(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES).decodeToString())
        } catch (e: FileNotFoundException) {
            null
        } catch (e: GeneralSecurityException) {
            forget() // The key is gone. Signing in again is the safe answer.
        } catch (e: IllegalArgumentException) {
            forget() // The file is damaged.
        }
    }

    override suspend fun write(tokens: Tokens?): Unit = withContext(Dispatchers.IO) {
        if (tokens == null) { file.delete(); return@withContext }
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val bytes = cipher.iv + cipher.doFinal(Json.encodeToString(tokens).encodeToByteArray())
        val stream = file.startWrite()
        try {
            stream.write(bytes)
            file.finishWrite(stream)
        } catch (e: IOException) {
            file.failWrite(stream)
            throw e
        }
    }

    private fun forget(): Tokens? { file.delete(); return null }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        val spec = KeyGenParameterSpec.Builder(ALIAS, purposes)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            .apply { init(spec) }.generateKey()
    }

    private companion object {
        const val ALIAS = "fieldnotes.session"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
    }
}

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params), KoinComponent {
    private val engine: SyncEngine by inject()

    override suspend fun doWork(): Result = when (engine.sync()) {
        is SyncOutcome.Done -> Result.success()
        SyncOutcome.TryLater -> Result.retry()
        SyncOutcome.SignedOut -> Result.failure() // Retrying cannot sign the user in.
    }
}

class WorkManagerScheduler(private val context: Context) : SyncScheduler {
    private val online = Constraints(requiredNetworkType = NetworkType.CONNECTED)

    override fun requestSync() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(online)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        // APPEND_OR_REPLACE: an edit made during an upload still gets its own run afterwards.
        WorkManager.getInstance(context).enqueueUniqueWork("sync-now", ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    fun schedulePeriodic() {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS).setConstraints(online).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("sync", ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
