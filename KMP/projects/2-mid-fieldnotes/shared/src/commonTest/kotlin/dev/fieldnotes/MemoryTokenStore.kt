package dev.fieldnotes

import dev.fieldnotes.remote.TokenStore
import dev.fieldnotes.remote.Tokens

class MemoryTokenStore(var tokens: Tokens?) : TokenStore {
    override suspend fun read() = tokens
    override suspend fun write(tokens: Tokens?) { this.tokens = tokens }
}
