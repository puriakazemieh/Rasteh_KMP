package com.kazemieh.network.insights

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable
data class DemandRadarItemDto(val normalizedQuery: String = "", val searchCount: Int = 0, val zeroResultCount: Int = 0, val windowDate: String = "")
@Serializable
data class BenchmarkPriceRequestDto(val myPriceMinorUnits: Long, val localPricesMinorUnits: List<Long>)
@Serializable
data class PriceCompetitivenessReportDto(val myPriceMinorUnits: Long = 0, val localMedianMinorUnits: Long = 0, val localMinMinorUnits: Long = 0, val diffFromMedianMinorUnits: Long = 0, val diffPercent: Int = 0, val position: String = "AT_MEDIAN")

interface DemandRadarApi {
    suspend fun getClusterDemandRadar(clusterId: Long): AppResult<List<DemandRadarItemDto>>
    suspend fun benchmarkPrice(req: BenchmarkPriceRequestDto): AppResult<PriceCompetitivenessReportDto>
}

class DemandRadarApiImpl(private val client: HttpClient) : DemandRadarApi {
    override suspend fun getClusterDemandRadar(clusterId: Long): AppResult<List<DemandRadarItemDto>> =
        safeApiCall { client.get("/api/v1/insights/clusters/$clusterId/demand-radar").body() }
    override suspend fun benchmarkPrice(req: BenchmarkPriceRequestDto): AppResult<PriceCompetitivenessReportDto> =
        safeApiCall {
            client.post("/api/v1/insights/price-benchmark") {
                contentType(ContentType.Application.Json)
                setBody(req)
            }.body()
        }
}
