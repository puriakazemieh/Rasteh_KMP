package local.exchange

import com.kazemieh.network.auth.AccountSessionsApi
import com.kazemieh.network.auth.AuthApiImpl
import com.kazemieh.network.auth.dto.request.LoginRequest
import com.kazemieh.network.auth.dto.request.LoginWithOtpRequest
import com.kazemieh.network.auth.dto.request.RefreshTokenRequest
import com.kazemieh.network.auth.dto.request.RegisterRequest
import com.kazemieh.network.auth.dto.request.SendLoginOtpRequest
import com.kazemieh.network.auth.dto.response.AuthResponse
import com.kazemieh.network.common.safeApiCallRaw
import io.ktor.client.HttpClient
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.client.plugins.cookies.cookies
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.delete
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json

internal const val TEST_MOBILE = "09120000455"
internal var identityStep = ""
    private set

suspend fun checkIdentity(port: Long) {
    val clients = mutableListOf<HttpClient>()
    fun connection(token: String? = null, kind: String = "DESKTOP", cookieSession: Boolean = false): HttpClient {
        return HttpClient {
            if (cookieSession) install(HttpCookies)
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
            install(DefaultRequest) {
                url("http://127.0.0.1:$port/")
                contentType(ContentType.Application.Json)
                header("X-Rasteh-Client", kind)
                token?.let { bearerAuth(it) }
            }
        }.also { clients.add(it) }
    }

    try {
        val public = connection()
        val auth = AuthApiImpl(public)
        val password = "Test-account-only-456"
        identityStep = "registration and same-account login"
        identityStep = "register via native endpoint"
        val desktop = auth.register(RegisterRequest(null, TEST_MOBILE, password))
        identityStep = "login via native endpoint"
        val android = AuthApiImpl(connection(kind = "ANDROID")).login(LoginRequest(TEST_MOBILE, password))
        identityStep = "register other account"
        val stranger = auth.register(RegisterRequest("foreign-session@example.invalid", null, password))
        val desktopHttp = connection(desktop.accessToken)
        val androidHttp = connection(android.accessToken)
        val strangerHttp = connection(stranger.accessToken)
        val desktopSessions = AccountSessionsApi(desktopHttp)
        identityStep = "list sessions and enforce ownership"
        val desktopId = desktopSessions.list().single { it.current }.id
        val androidId = AccountSessionsApi(androidHttp).list().single { it.current }.id
        check(desktopId != androidId)
        check(desktopSessions.list().single { it.id == androidId }.client == "ANDROID")
        check(public.get("api/auth/sessions").status.value == 401)
        check(strangerHttp.delete("api/auth/sessions/$androidId").status.value == 404)

        identityStep = "OTP cooldown and expired code"
        val otpRequest = SendLoginOtpRequest(TEST_MOBILE)
        val deliveries = coroutineScope {
            val first = async { auth.sendLoginOtp(otpRequest) }
            val second = async { auth.sendLoginOtp(otpRequest) }
            listOf(first.await(), second.await())
        }
        check(deliveries.single { it.sent }.retryAfterSeconds == 97)
        check(deliveries.single { !it.sent }.retryAfterSeconds in 1..97)
        println("EXPIRE_TEST_OTP")
        val expiredCode = readln()
        check(runCatching { auth.loginWithOtp(LoginWithOtpRequest(TEST_MOBILE, expiredCode)) }.isFailure)
        check(auth.sendLoginOtp(otpRequest).let { it.sent && it.retryAfterSeconds == 97 })
        println("READ_TEST_OTP")
        val code = readln()
        identityStep = "incorrect and single-use code"
        val invalid = (if (code.first() == '9') "8" else "9") + code.drop(1)
        check(runCatching { auth.loginWithOtp(LoginWithOtpRequest(TEST_MOBILE, invalid)) }.isFailure)
        val ios = AuthApiImpl(connection(kind = "IOS")).loginWithOtp(LoginWithOtpRequest(TEST_MOBILE, code))
        check(AccountSessionsApi(connection(ios.accessToken)).list().single { it.current }.client == "IOS")
        check(runCatching { auth.loginWithOtp(LoginWithOtpRequest(TEST_MOBILE, code)) }.isFailure)

        identityStep = "rotation, authorization, and protected device revoke"
        val rotated = safeApiCallRaw<AuthResponse> {
            public.post("api/auth/refresh") { setBody(RefreshTokenRequest(android.refreshToken)) }
        }
        val rotatedHttp = connection(rotated.accessToken)
        check(AccountSessionsApi(rotatedHttp).list().single { it.current }.id == androidId)
        desktopSessions.revoke(androidId)
        check(desktopSessions.list().none { it.id == androidId })
        check(rotatedHttp.get("api/auth/sessions").status.value == 401)
        check(androidHttp.get("api/auth/sessions").status.value == 401)
        check(public.post("api/auth/refresh") { setBody(RefreshTokenRequest(rotated.refreshToken)) }.status.value == 401)

        identityStep = "cookie session and CSRF"
        val browser = connection(cookieSession = true)
        check(browser.post("web/auth/login") { setBody(LoginRequest(TEST_MOBILE, password)) }.status.value == 200)
        val browserSession = AccountSessionsApi(browser).list().single { it.current }
        check(browserSession.client == "WEB")
        check(browser.delete("api/auth/sessions/$desktopId").status.value == 403)
        check(browser.get("web/auth/csrf").status.value == 200)
        val csrf = browser.cookies("http://127.0.0.1:$port/").single { it.name == "XSRF-TOKEN" }.value
        check(browser.delete("api/auth/sessions/$desktopId") { header("X-XSRF-TOKEN", csrf) }.status.value == 204)
        check(desktopHttp.get("api/auth/sessions").status.value == 401)

        identityStep = "current session revocation"
        val iosHttp = connection(ios.accessToken)
        val iosSessions = AccountSessionsApi(iosHttp)
        iosSessions.revoke(iosSessions.list().single { it.current }.id)
        check(iosHttp.get("api/auth/sessions").status.value == 401)
        check(AccountSessionsApi(browser).list().single { it.current }.id == browserSession.id)
    } finally {
        clients.forEach { it.close() }
    }
}
