package com.kazemieh.data.auth.repository

import com.kazemieh.domain.auth.AccountSessionsRepository
import com.kazemieh.network.auth.AccountSessionsApi
import com.kazemieh.network.common.safeApiCall

class AccountSessionsRepositoryImpl(private val api: AccountSessionsApi) : AccountSessionsRepository {
    override suspend fun list() = safeApiCall { api.list() }

    override suspend fun revoke(id: String) = safeApiCall { api.revoke(id) }
}
