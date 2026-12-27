package com.kazemieh.data.insights

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.insights.*
import com.kazemieh.network.insights.*

class DemandRadarRepositoryImpl(private val api: DemandRadarApi) : DemandRadarRepository {
    override suspend fun getClusterDemandRadar(clusterId: Long): AppResult<List<DemandRadarItem>> =
        api.getClusterDemandRadar(clusterId).map { list -> list.map { DemandRadarItem(it.normalizedQuery, it.searchCount, it.zeroResultCount, it.windowDate) } }
    override suspend fun benchmarkPrice(myPriceMinorUnits: Long, localPricesMinorUnits: List<Long>): AppResult<PriceCompetitivenessReport> =
        api.benchmarkPrice(BenchmarkPriceRequestDto(myPriceMinorUnits, localPricesMinorUnits)).map {
            PriceCompetitivenessReport(it.myPriceMinorUnits, it.localMedianMinorUnits, it.localMinMinorUnits, it.diffFromMedianMinorUnits, it.diffPercent, it.position)
        }
}
