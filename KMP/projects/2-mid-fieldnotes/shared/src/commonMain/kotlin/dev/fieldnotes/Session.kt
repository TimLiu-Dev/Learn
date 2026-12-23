package dev.fieldnotes

import dev.fieldnotes.demo.DemoServer
import dev.fieldnotes.remote.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.plugins.auth.clearAuthTokens

/** Signs in to the demo server. A real app would run its login flow here. */
class Session(private val server: DemoServer, private val store: TokenStore, private val client: HttpClient) {
    suspend fun signIn() {
        store.write(server.signIn())
        client.clearAuthTokens() // Ktor caches tokens in memory. Without this it keeps using the old ones.
    }

    suspend fun signOut() {
        store.write(null)
        client.clearAuthTokens()
    }
}
