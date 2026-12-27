package com.kazemieh.data.meetup

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.meetup.*
import com.kazemieh.network.meetup.SafeMeetupApi

class SafeMeetupRepositoryImpl(private val api: SafeMeetupApi) : SafeMeetupRepository {
    override suspend fun listVerifiedSpots(clusterId: Long): AppResult<List<SafeMeetupSpot>> =
        api.listVerifiedSpots(clusterId).map { list ->
            list.map { SafeMeetupSpot(it.id, it.clusterId, it.titleFa, it.addressHint, it.latitude, it.longitude, it.hasCctv, it.hasSecurityDesk, it.activeHoursFa) }
        }

    override suspend fun listByConversation(conversationId: Long): AppResult<List<HandoverAppointment>> =
        api.listByConversation(conversationId).map { list ->
            list.map { HandoverAppointment(it.id, it.conversationId, it.spotId, it.scheduledAt, it.status) }
        }
}
