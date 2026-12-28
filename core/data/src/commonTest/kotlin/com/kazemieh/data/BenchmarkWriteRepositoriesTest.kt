package com.kazemieh.data

import com.kazemieh.common.AppResult
import com.kazemieh.data.chattools.ChatToolsRepositoryImpl
import com.kazemieh.data.indoor.IndoorDirectoryRepositoryImpl
import com.kazemieh.data.meetup.SafeMeetupRepositoryImpl
import com.kazemieh.data.scorecard.SellerScorecardRepositoryImpl
import com.kazemieh.data.surplus.SurplusBagRepositoryImpl
import com.kazemieh.network.chattools.ChatOfferCardDto
import com.kazemieh.network.chattools.ChatToolsApi
import com.kazemieh.network.chattools.MerchantQuickReplyDto
import com.kazemieh.network.indoor.IndoorBuildingDto
import com.kazemieh.network.indoor.IndoorDirectoryApi
import com.kazemieh.network.indoor.IndoorUnitLocationDto
import com.kazemieh.network.indoor.OfflineBuildingPackDto
import com.kazemieh.network.meetup.HandoverAppointmentDto
import com.kazemieh.network.meetup.ProposeHandoverRequestDto
import com.kazemieh.network.meetup.SafeMeetupApi
import com.kazemieh.network.meetup.SafeMeetupSpotDto
import com.kazemieh.network.scorecard.GuaranteeClaimDto
import com.kazemieh.network.scorecard.OpenGuaranteeClaimRequestDto
import com.kazemieh.network.scorecard.PublicTrustBadgeDto
import com.kazemieh.network.scorecard.PublicTrustCardDto
import com.kazemieh.network.scorecard.SellerScorecardApi
import com.kazemieh.network.surplus.SurplusBagApi
import com.kazemieh.network.surplus.SurplusBagReservationDto
import com.kazemieh.network.surplus.SurplusLocalBagDto
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BenchmarkWriteRepositoriesTest {

    @Test
    fun `safe meetup repository maps spots and sends handover request verbatim`() = runTest {
        var captured: ProposeHandoverRequestDto? = null
        val api = object : SafeMeetupApi {
            override suspend fun listVerifiedSpots(clusterId: Long) = AppResult.Success(
                listOf(SafeMeetupSpotDto(11L, clusterId, "Main Gate", "Floor 1", 35.7, 51.4, true, true, "09-21")),
            )
            override suspend fun listByConversation(conversationId: Long) = AppResult.Success(emptyList<HandoverAppointmentDto>())
            override suspend fun proposeAppointment(req: ProposeHandoverRequestDto): AppResult<HandoverAppointmentDto> {
                captured = req
                return AppResult.Success(HandoverAppointmentDto(88L, req.conversationId, req.spotId, req.scheduledAt, "PROPOSED"))
            }
        }
        val repo = SafeMeetupRepositoryImpl(api)
        val spots = assertIs<AppResult.Success<*>>(repo.listVerifiedSpots(3L)).data as List<*>
        assertEquals(1, spots.size)

        val prop = assertIs<AppResult.Success<com.kazemieh.domain.meetup.HandoverAppointment>>(
            repo.proposeAppointment(12L, 11L, 7L, "2026-12-30T09:00:00Z"),
        ).data
        assertEquals(88L, prop.id)
        assertEquals(7L, captured?.sellerUserId)
        assertEquals("2026-12-30T09:00:00Z", captured?.scheduledAt)
    }

    @Test
    fun `surplus bag repository maps reservation and propagates errors`() = runTest {
        val api = object : SurplusBagApi {
            override suspend fun listToday() = AppResult.Success(
                listOf(SurplusLocalBagDto(5L, 2L, "Box", "FRESH_SURPLUS", "Today", 100, 50, 3, "18:00", "21:00")),
            )
            override suspend fun reserveBag(bagId: Long, quantity: Int): AppResult<SurplusBagReservationDto> =
                if (bagId == 5L) AppResult.Success(SurplusBagReservationDto(1L, 5L, quantity, "RESERVED"))
                else AppResult.Error("sold out", code = 409)
        }
        val repo = SurplusBagRepositoryImpl(api)
        val ok = assertIs<AppResult.Success<com.kazemieh.domain.surplus.SurplusBagReservation>>(repo.reserveBag(5L, 2)).data
        assertEquals("RESERVED", ok.status)
        assertEquals(2, ok.quantity)

        val err = assertIs<AppResult.Error>(repo.reserveBag(999L, 1))
        assertEquals(409, err.code)
    }

    @Test
    fun `chat tools repository maps quick replies and accepts offer card`() = runTest {
        val api = object : ChatToolsApi {
            override suspend fun listQuickReplies(shopLocationId: Long) =
                AppResult.Success(listOf(MerchantQuickReplyDto(1L, shopLocationId, "hi", "Hello", "Welcome")))
            override suspend fun listConversationOfferCards(conversationId: Long) =
                AppResult.Success(listOf(ChatOfferCardDto(9L, conversationId, 4L, "Item", 9000L, 1, "SENT")))
            override suspend fun acceptOfferCard(cardId: Long) =
                AppResult.Success(ChatOfferCardDto(cardId, 12L, 4L, "Item", 9000L, 1, "ACCEPTED"))
        }
        val repo = ChatToolsRepositoryImpl(api)
        val accepted = assertIs<AppResult.Success<com.kazemieh.domain.chattools.ChatOfferCard>>(repo.acceptOfferCard(9L)).data
        assertEquals("ACCEPTED", accepted.status)
        assertEquals(12L, accepted.conversationId)
    }

    @Test
    fun `indoor directory repository maps offline pack units and checksum`() = runTest {
        val api = object : IndoorDirectoryApi {
            override suspend fun listBuildings(clusterId: Long) =
                AppResult.Success(listOf(IndoorBuildingDto(2L, clusterId, "Arcade", 4, 3)))
            override suspend fun getOfflinePack(buildingId: Long) =
                AppResult.Success(
                    OfflineBuildingPackDto(
                        buildingId, "Arcade", 4, "[]", 3, "deadbeef",
                        listOf(IndoorUnitLocationDto(10L, 2, "North", "205", "Gate B", true, "Corner")),
                    ),
                )
        }
        val repo = IndoorDirectoryRepositoryImpl(api)
        val pack = assertIs<AppResult.Success<com.kazemieh.domain.indoor.OfflineBuildingPack>>(repo.getOfflinePack(2L)).data
        assertEquals("deadbeef", pack.sha256Checksum)
        assertEquals("205", pack.units.first().unitNumber)
        assertTrue(pack.units.first().hasElevatorAccess)
    }

    @Test
    fun `seller scorecard repository maps trust card badges and guarantee claim`() = runTest {
        val api = object : SellerScorecardApi {
            override suspend fun getPublicTrustCard(shopLocationId: Long) = AppResult.Success(
                PublicTrustCardDto(
                    shopLocationId, "TOP_LOCAL", 0.96, 8, 0.02, 42, 0,
                    listOf(PublicTrustBadgeDto("VERIFIED", "2026-01-01", null)),
                    listOf("Fast reply"), "2026-12-28",
                ),
            )
            override suspend fun openGuaranteeClaim(request: OpenGuaranteeClaimRequestDto) = AppResult.Success(
                GuaranteeClaimDto(15L, 3L, request.shopLocationId, request.referenceType, request.referenceId, request.reason, "OPEN", "", "2026-12-28"),
            )
            override suspend fun listMyClaims() = AppResult.Success(emptyList<GuaranteeClaimDto>())
        }
        val repo = SellerScorecardRepositoryImpl(api)
        val card = assertIs<AppResult.Success<com.kazemieh.domain.scorecard.PublicTrustCard>>(repo.getPublicTrustCard(7L)).data
        assertEquals("TOP_LOCAL", card.tier)
        assertEquals("VERIFIED", card.activeBadges.single().badgeType)

        val claim = assertIs<AppResult.Success<com.kazemieh.domain.scorecard.GuaranteeClaim>>(
            repo.openGuaranteeClaim(7L, "ORDER", 55L, "Damaged"),
        ).data
        assertEquals(15L, claim.id)
        assertEquals("ORDER", claim.referenceType)
    }
}
