package com.kazemieh.domain.auth

import com.kazemieh.common.auth.LoginOtpDelivery

import com.kazemieh.common.AppResult

class SendLoginOtpUseCase(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(mobile: String): AppResult<LoginOtpDelivery> {
        return repository.sendLoginOtp(mobile)
    }
}
