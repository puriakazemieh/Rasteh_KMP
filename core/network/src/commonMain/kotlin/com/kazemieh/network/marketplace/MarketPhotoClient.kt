package com.kazemieh.network.marketplace

import com.kazemieh.network.common.PlatformConfig
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.*
import io.ktor.utils.io.readRemaining
import kotlinx.coroutines.CancellationException
import kotlinx.io.readByteArray

/** Independent of the authenticated client. Only catalog images are requested. */
class MarketPhotoClient {
    private val client by lazy {
        HttpClient {
            followRedirects = false
            install(HttpTimeout) { requestTimeoutMillis = 6500 }
        }
    }

    suspend fun photo(path: String): ByteArray? = try {
        val origin = Url(PlatformConfig.baseUrl)
        val url = if (path.startsWith("/") && !path.startsWith("//")) {
            Url(PlatformConfig.baseUrl.trimEnd('/') + path)
        } else Url(path)
        val sameOrigin = url.protocol == origin.protocol && url.host == origin.host && url.port == origin.port
        if ((!sameOrigin && url.protocol != URLProtocol.HTTPS) || url.user != null || url.password != null) null
        else client.prepareGet(url).execute { response ->
            val limit = 4_194_304L
            if (!response.status.isSuccess() || (response.contentLength() ?: 0) > limit) null
            else response.bodyAsChannel().readRemaining(limit + 1).readByteArray().takeIf { it.size in 1..limit }
        }
    } catch (cancel: CancellationException) {
        throw cancel
    } catch (_: Exception) {
        null
    }
}
