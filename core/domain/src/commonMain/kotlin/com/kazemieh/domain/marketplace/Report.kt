package com.kazemieh.domain.marketplace

data class Report(
    val id: Long,
    val userId: Long,
    val targetType: String,
    val targetId: Long,
    val reason: String?,
    val status: String,
    val createdAt: String?,
    val decisionRevision: Long? = null,
    val decisions: List<ReportDecision> = emptyList(),
)

data class ReportDecision(
    val revision: Long, val previousStatus: String, val status: String,
    val actorUserId: Long?, val reason: String?, val decidedAt: String,
)
