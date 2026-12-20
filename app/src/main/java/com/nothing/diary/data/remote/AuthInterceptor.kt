package com.nothing.diary.data.remote

import com.nothing.diary.data.local.SessionManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Injects persisted WebView cookies, Bearer JWT (aupd_token), and MES/Mosreg headers
 * into outgoing Retrofit/OkHttp requests.
 */
class AuthInterceptor(
    private val sessionManager: SessionManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val builder = original.newBuilder()
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            )
            .header("Accept", "application/json, text/plain, */*")
            .header("Origin", "https://authedu.mosreg.ru")

        if (original.header("Referer") == null) {
            builder.header("Referer", "https://authedu.mosreg.ru/diary/")
        }

        if (original.header("Profile-Type") == null) {
            builder.header("Profile-Type", "student")
        }
        if (original.header("X-Mes-RoleId") == null) {
            builder.header("X-Mes-RoleId", "1")
        }
        if (original.header("X-Mes-Role") == null) {
            builder.header("X-Mes-Role", "student")
        }
        if (original.header("X-mes-subsystem") == null && original.header("X-Mes-Subsystem") == null) {
            builder.header("X-mes-subsystem", "familyweb")
        }

        val isTrustedDestination = original.url.isHttps && isTrustedMosregHost(original.url.host)
        if (isTrustedDestination) {
            val token = sessionManager.getToken()?.takeIf { it.isNotBlank() }
            val tokenPair = token?.let { "aupd_token=$it; aupdtoken=$it" }
            val mergedCookies = SessionManager.mergeCookieStrings(sessionManager.getCookies(), tokenPair)
            if (!mergedCookies.isNullOrBlank()) {
                builder.header("Cookie", mergedCookies)
            }

            if (token != null) {
                builder.header("Authorization", "Bearer $token")
                builder.header("Auth-Token", token)
            }

            sessionManager.getProfileId()?.takeIf { it.isNotBlank() }?.let { profileId ->
                builder.header("Profile-Id", profileId)
            }
        }

        val response = chain.proceed(builder.build())
        if (isTrustedDestination) {
            val setCookies = response.headers("Set-Cookie")
            if (setCookies.isNotEmpty()) {
                sessionManager.updateCookiesFromSetCookie(setCookies)
            }
        }
        return response
    }

    private fun isTrustedMosregHost(host: String): Boolean {
        return host.equals("authedu.mosreg.ru", ignoreCase = true) ||
            host.endsWith(".mosreg.ru", ignoreCase = true)
    }
}
