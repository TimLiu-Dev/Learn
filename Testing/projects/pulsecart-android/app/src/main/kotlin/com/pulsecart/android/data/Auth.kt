package com.pulsecart.android.data

import java.io.IOException
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/** Tokens live in memory only. This practice app has no login screen, so nothing is stored on the device. */
class TokenStore(@Volatile var accessToken: String, @Volatile var refreshToken: String)

class AccessTokenInterceptor(private val tokens: TokenStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(chain.request().withToken(tokens.accessToken))
}

/** OkHttp calls this after a 401. Returning a request means "try again with this"; null means "give up". */
class TokenAuthenticator(private val tokens: TokenStore, private val authApi: AuthApi) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.priorResponse != null) return null // the new token was refused as well: stop

        // Only one refresh at a time. A second call waits here and then finds the new token.
        synchronized(this) {
            val refusedToken = response.request.header("Authorization")?.removePrefix("Bearer ")
            if (tokens.accessToken == refusedToken && !refresh()) return null
            return response.request.withToken(tokens.accessToken)
        }
    }

    private fun refresh(): Boolean {
        val fresh = try {
            authApi.refresh(RefreshDto(tokens.refreshToken)).execute().body()
        } catch (_: IOException) {
            null
        } ?: return false
        tokens.accessToken = fresh.accessToken
        tokens.refreshToken = fresh.refreshToken
        return true
    }
}

private fun Request.withToken(token: String) = newBuilder().header("Authorization", "Bearer $token").build()
