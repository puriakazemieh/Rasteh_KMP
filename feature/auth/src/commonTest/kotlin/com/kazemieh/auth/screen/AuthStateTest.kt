package com.kazemieh.auth.screen

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuthStateTest {

    @Test
    fun defaultAuthStateStartsInPasswordModeWithEmptyFields() {
        val state = AuthState()
        assertFalse(state.isOtpMode)
        assertFalse(state.otpSent)
        assertEquals("", state.email)
        assertEquals("", state.mobile)
        assertEquals("", state.otp)
    }

    @Test
    fun authModeAndOtpFlagsCopyCleanly() {
        val otpState = AuthState().copy(isOtpMode = true, otpSent = true, mobile = "09123456789")
        assertTrue(otpState.isOtpMode)
        assertTrue(otpState.otpSent)
        assertEquals("09123456789", otpState.mobile)
    }
}
