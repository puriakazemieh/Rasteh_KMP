package com.kazemieh.network.interaction.dto.request

import kotlinx.serialization.Serializable

@Serializable
data class SendMessageRequest(val body: String, val photo: String? = null, val requestId: String? = null)

@Serializable
data class ChatPhotoResponse(val photo: String)
