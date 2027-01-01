package com.kazemieh.common.auth

import kotlinx.serialization.Serializable

@Serializable
data class LoginOtpDelivery(val sent: Boolean, val retryAfterSeconds: Int)

@Serializable
data class AccountSession(
    val id: String,
    val client: String,
    val signedInAt: String,
    val lastRefreshedAt: String,
    val current: Boolean,
)
