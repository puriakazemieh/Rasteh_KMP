package com.kazemieh.data.marketplace.repository

import com.kazemieh.domain.authorization.SellerApplicationProgress
import com.kazemieh.domain.authorization.SellerApplicationRepository
import com.kazemieh.domain.authorization.SellerClaimDelivery
import com.kazemieh.domain.authorization.SellerDocument
import com.kazemieh.domain.authorization.StoreApplication
import com.kazemieh.domain.authorization.StoreDraft
import com.kazemieh.network.common.safeApiCall
import com.kazemieh.network.onboarding.ApplicationProgressApi
import com.kazemieh.network.onboarding.OnboardingApi
import com.kazemieh.network.onboarding.ShopApplicationRequest
import com.kazemieh.network.onboarding.ShopApplicationResponse

class SellerApplicationRepositoryImpl(
    private val onboarding: OnboardingApi,
    private val progress: ApplicationProgressApi,
) : SellerApplicationRepository {
    override suspend fun mine() = safeApiCall { progress.mine().map { it.domain() } }
    override suspend fun reviewClaims() = safeApiCall { progress.reviewClaims().map { it.domain() } }
    override suspend fun detail(id: String) = safeApiCall {
        val (application, documents, claim) = progress.detail(id)
        SellerApplicationProgress(application.domain(), application.phone,
            documents.map { SellerDocument(it.id, it.available) }, claim)
    }
    override suspend fun draft(draft: StoreDraft, key: String) = safeApiCall {
        onboarding.createDraft(ShopApplicationRequest(key, draft.name, draft.phone, draft.address)).domain()
    }
    override suspend fun submit(id: String, consented: Boolean) = safeApiCall {
        if (!consented) onboarding.consent(id)
        onboarding.submit(id).domain()
    }
    override suspend fun upload(id: String, photo: String) = safeApiCall {
        progress.upload(id, photo).let { SellerDocument(it.id, it.available) }
    }
    override suspend fun document(id: String, document: String) = safeApiCall { progress.document(id, document) }
    override suspend fun sendCode(id: String) = safeApiCall {
        progress.sendCode(id).let { SellerClaimDelivery(it.status, it.sent, it.retryAfterSeconds) }
    }
    override suspend fun verify(id: String, otp: String) = safeApiCall { progress.verify(id, otp) }
    override suspend fun approve(id: String) = safeApiCall { progress.approve(id) }

    private fun ShopApplicationResponse.domain() = StoreApplication(id, status, name, address, reviewReason, appealText)
}
