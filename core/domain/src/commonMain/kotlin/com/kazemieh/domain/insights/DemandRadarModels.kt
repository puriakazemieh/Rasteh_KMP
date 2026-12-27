package com.kazemieh.domain.insights

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class DemandRadarItem(val normalizedQuery: String = "", val searchCount: Int = 0, val zeroResultCount: Int = 0, val windowDate: String = "")
@Serializable
data class PriceCompetitivenessReport(val myPriceMinorUnits: Long = 0, val localMedianMinorUnits: Long = 0, val localMinMinorUnits: Long = 0, val diffFromMedianMinorUnits: Long = 0, val diffPercent: Int = 0, val position: String = "AT_MEDIAN")

interface DemandRadarRepository {
    suspend fun getClusterDemandRadar(clusterId: Long): AppResult<List<DemandRadarItem>>
    suspend fun benchmarkPrice(myPriceMinorUnits: Long, localPricesMinorUnits: List<Long>): AppResult<PriceCompetitivenessReport>
}
