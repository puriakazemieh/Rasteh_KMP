package com.kazemieh.network.interaction.dto.request

import kotlinx.serialization.Serializable

@Serializable
data class StartConversationRequest(val shopId: Long, val productId: Long? = null)
