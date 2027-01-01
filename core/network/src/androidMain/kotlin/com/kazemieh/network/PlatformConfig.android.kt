package com.kazemieh.network.common

actual object PlatformConfig {
    actual val clientKind = "ANDROID"
    // Android emulator alias for the locally running server.
    actual val baseUrl = "http://10.0.2.2:8080/"
}
