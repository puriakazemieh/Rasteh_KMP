package com.kazemieh.domain.auth

import com.kazemieh.common.AppResult
import com.kazemieh.common.auth.AccountSession

interface AccountSessionsRepository {
    suspend fun list(): AppResult<List<AccountSession>>
    suspend fun revoke(id: String): AppResult<Unit>
}
