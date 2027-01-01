package com.kazemieh.auth.screen

import com.kazemieh.common.AppResult
import com.kazemieh.common.AuthState
import com.kazemieh.common.auth.LoginOtpDelivery
import com.kazemieh.domain.auth.AuthRepository
import com.kazemieh.domain.auth.ForgotPasswordUseCase
import com.kazemieh.domain.auth.LoginUseCase
import com.kazemieh.domain.auth.LoginWithOtpUseCase
import com.kazemieh.domain.auth.RegisterUseCase
import com.kazemieh.domain.auth.ResetPasswordUseCase
import com.kazemieh.domain.auth.ResetPasswordWithOtpUseCase
import com.kazemieh.domain.auth.SendLoginOtpUseCase
import com.kazemieh.domain.auth.ValidateEmail
import com.kazemieh.domain.auth.ValidateMobile
import com.kazemieh.domain.auth.ValidatePassword
import com.kazemieh.domain.auth.ValidateUsername
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class OtpCooldownTest {
    @Test
    fun countdownUsesServerCooldownAndBlocksPrematureResend() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = OtpRepository()
            val viewModel = AuthViewModel(
                LoginUseCase(repository), RegisterUseCase(repository), ForgotPasswordUseCase(repository),
                ResetPasswordUseCase(repository), SendLoginOtpUseCase(repository), LoginWithOtpUseCase(repository),
                ResetPasswordWithOtpUseCase(repository), ValidateEmail(), ValidatePassword(), ValidateMobile(),
                ValidateUsername(), testScheduler.timeSource,
            )
            val effects = mutableListOf<AuthEffect>()
            backgroundScope.launch { viewModel.effect.collect { effects.add(it) } }
            viewModel.handleIntent(AuthIntent.ToggleAuthMode)
            viewModel.handleIntent(AuthIntent.OnMobileChange("09123456789"))
            viewModel.handleIntent(AuthIntent.SubmitLogin)
            runCurrent()
            assertTrue(viewModel.state.value.otpSent)
            assertEquals(7, viewModel.state.value.resendTimer)
            assertTrue(effects.isEmpty())

            advanceTimeBy(6000)
            runCurrent()
            assertEquals(1, viewModel.state.value.resendTimer)
            viewModel.handleIntent(AuthIntent.ResendOtp)
            runCurrent()
            assertEquals(1, repository.requests)

            advanceTimeBy(1000)
            runCurrent()
            assertEquals(0, viewModel.state.value.resendTimer)
            viewModel.handleIntent(AuthIntent.ResendOtp)
            runCurrent()
            assertEquals(2, repository.requests)
            assertEquals(97, viewModel.state.value.resendTimer)
            assertEquals(listOf<AuthEffect>(AuthEffect.ShowSuccess("OTP_SENT")), effects)
            advanceTimeBy(97000)
            runCurrent()
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class OtpRepository : AuthRepository {
        var requests = 0
        override val authState = MutableStateFlow<AuthState>(AuthState.Unauthenticated)

        override suspend fun sendLoginOtp(mobile: String): AppResult<LoginOtpDelivery> =
            AppResult.Success(if (++requests == 1) LoginOtpDelivery(false, 7) else LoginOtpDelivery(true, 97))

        override fun isLoggedIn() = flowOf(false)
        override suspend fun login(email: String, password: String) = error("Unused")
        override suspend fun register(email: String?, mobile: String?, password: String) = error("Unused")
        override suspend fun forgotPassword(email: String?, mobile: String?) = error("Unused")
        override suspend fun resetPassword(token: String, newPassword: String) = error("Unused")
        override suspend fun restoreSession() = error("Unused")
        override suspend fun signOut() = error("Unused")
        override suspend fun loginWithOtp(mobile: String, otpCode: String) = error("Unused")
        override suspend fun resetPasswordWithOtp(mobile: String, otpCode: String, newPassword: String) = error("Unused")
    }
}
