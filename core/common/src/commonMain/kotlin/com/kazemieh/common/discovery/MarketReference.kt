package com.kazemieh.common.discovery

import kotlinx.serialization.Serializable

data class MarketPoint(val lat: Double, val lng: Double) {
    val valid: Boolean get() = lat in -90.0..90.0 && lng in -180.0..180.0
}

@Serializable
data class NeighborhoodItem(val id: String, val name: String, val cityId: Long, val city: String) {
    val label get() = "$city · $name"
}

@Serializable
data class NeighborhoodPage(val items: List<NeighborhoodItem>, val nextOffset: Int?)

@Serializable
data class MarketRouteStep(val title: String, val instruction: String, val distanceMeters: Int? = null)

@Serializable
data class MarketRoute(val source: String, val steps: List<MarketRouteStep>)

@Serializable
data class ComparisonSpec(val key: String, val label: String, val value: String)

@Serializable
data class SavedMarketFilters(
    val cityId: Long? = null,
    val categoryId: Long? = null,
    val minimum: Long? = null,
    val maximum: Long? = null,
    val sort: String? = null,
    val freshOnly: Boolean = false,
    val condition: String? = null,
    val neighborhoodIds: List<String> = emptyList(),
)
