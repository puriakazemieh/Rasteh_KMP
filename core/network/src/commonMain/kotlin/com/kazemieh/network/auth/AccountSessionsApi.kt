package com.kazemieh.network.auth

import com.kazemieh.common.auth.AccountSession
import com.kazemieh.network.common.safeApiCallRaw
import com.kazemieh.network.common.usesWebCookieSession
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AccountSessionsApi(private val client: HttpClient) {
    private val webRefresh = Mutex()

    suspend fun list(): List<AccountSession> = safeApiCallRaw {
        val response = client.get("api/auth/sessions")
        if (response.status != HttpStatusCode.Unauthorized || !usesWebCookieSession()) response
        else webRefresh.withLock {
            val latest = client.get("api/auth/sessions")
            if (latest.status != HttpStatusCode.Unauthorized) latest
            else {
                client.get("web/auth/csrf")
                if (client.post("web/auth/refresh").status.isSuccess()) client.get("api/auth/sessions") else latest
            }
        }
    }

    suspend fun revoke(id: String): Unit = safeApiCallRaw {
        require(id.matches(SESSION_ID))
        client.delete("api/auth/sessions/$id")
    }

    private companion object {
        val SESSION_ID = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
    }
}
