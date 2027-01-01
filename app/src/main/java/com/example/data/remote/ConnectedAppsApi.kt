package com.example.data.remote

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URI

data class ConnectedOAuthGrant(
    val grantId: String,
    val clientId: String,
    val clientName: String,
    val scopes: List<String>,
    val createdAtMillis: Long,
    val lastUsedAtMillis: Long,
    val expiresAtMillis: Long
)

data class ConnectedPat(
    val tokenId: String,
    val name: String,
    val prefix: String,
    val scopes: List<String>,
    val createdAtMillis: Long,
    val expiresAtMillis: Long,
    val revoked: Boolean
)

data class ConnectedAppsSnapshot(
    val grants: List<ConnectedOAuthGrant>,
    val tokens: List<ConnectedPat>
)

data class CreatedPatResult(
    val token: ConnectedPat,
    val plaintextToken: String
)

object ConnectedAppsApi {
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000

    fun normalizeAndValidateBaseUrl(raw: String): Result<String> {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter your Pocketwise MCP server URL."))
        }
        return runCatching {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase().orEmpty()
            val host = uri.host?.lowercase().orEmpty()
            if (host.isEmpty()) {
                throw IllegalArgumentException("Enter a valid URL (e.g. https://your-project.vercel.app).")
            }
            if (uri.userInfo != null || uri.query != null || uri.fragment != null) {
                throw IllegalArgumentException("Server URL must not include credentials, query, or fragment.")
            }
            val isLocal = host == "localhost" || host == "127.0.0.1"
            if (scheme != "https" && !(scheme == "http" && isLocal)) {
                throw IllegalArgumentException("Server URL must start with https:// (http:// only for localhost).")
            }
            trimmed
        }
    }

    private suspend fun getFreshIdToken(): String {
        val user = Firebase.auth.currentUser
            ?: throw IllegalStateException("Sign in to manage connected apps.")
        val result = user.getIdToken(true).await()
        return result.token
            ?: throw IllegalStateException("Could not obtain sign-in token. Please try again.")
    }

    suspend fun fetchConnectedApps(rawBaseUrl: String): Result<ConnectedAppsSnapshot> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = normalizeAndValidateBaseUrl(rawBaseUrl).getOrThrow()
                val idToken = getFreshIdToken()
                val json = requestJson(
                    url = "$baseUrl/api/apps",
                    method = "GET",
                    idToken = idToken,
                    body = null
                )
                val grantsArr = json.optJSONArray("grants") ?: JSONArray()
                val grants = buildList {
                    for (i in 0 until grantsArr.length()) {
                        val o = grantsArr.optJSONObject(i) ?: continue
                        add(
                            ConnectedOAuthGrant(
                                grantId = o.optString("grantId"),
                                clientId = o.optString("clientId"),
                                clientName = o.optString("clientName").ifBlank { o.optString("clientId") },
                                scopes = o.optJSONArray("scopes").toStringList(),
                                createdAtMillis = o.optLong("createdAtMillis", 0L),
                                lastUsedAtMillis = o.optLong("lastUsedAtMillis", 0L),
                                expiresAtMillis = o.optLong("expiresAtMillis", 0L)
                            )
                        )
                    }
                }
                val tokensArr = json.optJSONArray("tokens") ?: JSONArray()
                val tokens = buildList {
                    for (i in 0 until tokensArr.length()) {
                        val o = tokensArr.optJSONObject(i) ?: continue
                        add(
                            ConnectedPat(
                                tokenId = o.optString("tokenId"),
                                name = o.optString("name").ifBlank { "Personal token" },
                                prefix = o.optString("prefix"),
                                scopes = o.optJSONArray("scopes").toStringList(),
                                createdAtMillis = o.optLong("createdAtMillis", 0L),
                                expiresAtMillis = o.optLong("expiresAtMillis", 0L),
                                revoked = o.optBoolean("revoked", false)
                            )
                        )
                    }
                }
                ConnectedAppsSnapshot(grants = grants, tokens = tokens)
            }
        }

    suspend fun createPat(
        rawBaseUrl: String,
        name: String,
        scopes: List<String>,
        expiresInDays: Int
    ): Result<CreatedPatResult> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeAndValidateBaseUrl(rawBaseUrl).getOrThrow()
            val idToken = getFreshIdToken()
            val payload = JSONObject()
                .put("action", "create_pat")
                .put("name", name.trim())
                .put("scopes", JSONArray(scopes))
                .put("expiresInDays", expiresInDays)
            val json = requestJson(
                url = "$baseUrl/api/apps",
                method = "POST",
                idToken = idToken,
                body = payload
            )
            val tokenObj = json.getJSONObject("token")
            val plaintext = json.getString("plaintextToken")
            CreatedPatResult(
                token = ConnectedPat(
                    tokenId = tokenObj.optString("tokenId"),
                    name = tokenObj.optString("name"),
                    prefix = tokenObj.optString("prefix"),
                    scopes = tokenObj.optJSONArray("scopes").toStringList(),
                    createdAtMillis = tokenObj.optLong("createdAtMillis", 0L),
                    expiresAtMillis = tokenObj.optLong("expiresAtMillis", 0L),
                    revoked = tokenObj.optBoolean("revoked", false)
                ),
                plaintextToken = plaintext
            )
        }
    }

    suspend fun revokeGrant(rawBaseUrl: String, grantId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = normalizeAndValidateBaseUrl(rawBaseUrl).getOrThrow()
                val idToken = getFreshIdToken()
                val payload = JSONObject()
                    .put("action", "revoke_grant")
                    .put("grantId", grantId)
                requestJson(
                    url = "$baseUrl/api/apps",
                    method = "POST",
                    idToken = idToken,
                    body = payload
                )
                Unit
            }
        }

    suspend fun revokePat(rawBaseUrl: String, tokenId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = normalizeAndValidateBaseUrl(rawBaseUrl).getOrThrow()
                val idToken = getFreshIdToken()
                val payload = JSONObject()
                    .put("action", "revoke_pat")
                    .put("tokenId", tokenId)
                requestJson(
                    url = "$baseUrl/api/apps",
                    method = "POST",
                    idToken = idToken,
                    body = payload
                )
                Unit
            }
        }

    private fun requestJson(
        url: String,
        method: String,
        idToken: String,
        body: JSONObject?
    ): JSONObject {
        val conn = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $idToken")
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        try {
            if (body != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body.toString())
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = if (stream != null) {
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            } else {
                ""
            }
            val json = runCatching { JSONObject(text.ifBlank { "{}" }) }.getOrElse { JSONObject() }
            if (code !in 200..299) {
                val message = json.optString("error").ifBlank { "Server returned HTTP $code." }
                throw IllegalStateException(message)
            }
            return json
        } finally {
            conn.disconnect()
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val s = optString(i)
                if (s.isNotBlank()) add(s)
            }
        }
    }
}
