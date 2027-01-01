package com.kazemieh.network.marketplace

import com.kazemieh.network.common.safeApiCallRaw
import com.kazemieh.network.marketplace.dto.request.CreateOrderRequest
import com.kazemieh.network.marketplace.dto.request.CreateProductRequest
import com.kazemieh.network.marketplace.dto.request.CreateReviewRequest
import com.kazemieh.network.marketplace.dto.request.CreateShopRequest
import com.kazemieh.network.marketplace.dto.request.UpdateOrderStatusRequest
import com.kazemieh.network.marketplace.dto.request.UpdateProductRequest
import com.kazemieh.network.marketplace.dto.response.CityResponse
import com.kazemieh.network.marketplace.dto.response.LocationResponse
import com.kazemieh.network.marketplace.dto.response.OrderResponse
import com.kazemieh.network.marketplace.dto.response.ProductResponse
import com.kazemieh.network.marketplace.dto.response.RastehResponse
import com.kazemieh.network.marketplace.dto.response.ReviewResponse
import com.kazemieh.network.marketplace.dto.response.ShopResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

class MarketplaceApiImpl(
    private val client: HttpClient
) : MarketplaceApi {

    override suspend fun getRastehs(): List<RastehResponse> = safeApiCallRaw {
        client.get("/api/rastehs")
    }

    override suspend fun getLocationsByRasteh(rastehId: Long): List<LocationResponse> = safeApiCallRaw {
        client.get("/api/rastehs/$rastehId/locations")
    }

    override suspend fun getLocation(id: Long): LocationResponse = safeApiCallRaw {
        client.get("/api/locations/$id")
    }

    override suspend fun getCities(query: String?): List<CityResponse> = safeApiCallRaw {
        client.get("/api/cities") {
            if (!query.isNullOrBlank()) parameter("query", query)
        }
    }

    override suspend fun registerShop(request: CreateShopRequest): ShopResponse = safeApiCallRaw {
        client.post("/api/shops") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    override suspend fun updateShopProfile(
        id: Long, request: com.kazemieh.network.marketplace.dto.request.EditShopProfileRequest,
    ): ShopResponse = safeApiCallRaw {
        client.put("/api/shops/$id/profile") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    override suspend fun getMyShops(): List<ShopResponse> = safeApiCallRaw {
        client.get("/api/shops/mine")
    }

    override suspend fun getShop(id: Long): ShopResponse = safeApiCallRaw {
        client.get("/api/shops/$id")
    }

    override suspend fun getShopsByLocation(locationId: Long, rastehId: Long?): List<ShopResponse> = safeApiCallRaw {
        client.get("/api/locations/$locationId/shops") {
            if (rastehId != null) parameter("rastehId", rastehId)
        }
    }

    override suspend fun getProductsByShop(shopId: Long): List<ProductResponse> = safeApiCallRaw {
        client.get("/api/products") {
            parameter("shopId", shopId)
        }
    }

    override suspend fun getProductsByLocation(locationId: Long): List<ProductResponse> = safeApiCallRaw {
        client.get("/api/search/products") { parameter("locationId", locationId) }
    }

    override suspend fun getProduct(id: Long): ProductResponse = safeApiCallRaw {
        client.get("/api/products/$id")
    }

    override suspend fun compareProducts(id: Long, point: com.kazemieh.common.discovery.MarketPoint?): List<ProductResponse> = safeApiCallRaw {
        client.get("/api/products/$id/comparison") {
            point?.let { parameter("lat", it.lat); parameter("lng", it.lng) }
        }
    }

    override suspend fun getOtherSellers(id: Long): List<ProductResponse> = safeApiCallRaw {
        client.get("/api/products/$id/other-sellers")
    }

    override suspend fun createReport(request: com.kazemieh.network.marketplace.dto.request.CreateReportRequest): com.kazemieh.network.marketplace.dto.response.ReportResponse = safeApiCallRaw {
        client.post("/api/reports") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    override suspend fun getAdminReports(status: String?): List<com.kazemieh.network.marketplace.dto.response.ReportResponse> = safeApiCallRaw {
        client.get("/api/admin/reports") { if (status != null) parameter("status", status) }
    }

    override suspend fun getAdminReport(id: Long): com.kazemieh.network.marketplace.dto.response.ReportResponse = safeApiCallRaw {
        client.get("/api/admin/reports/$id")
    }

    override suspend fun resolveReport(id: Long, status: String, reason: String?, expectedRevision: Long?): com.kazemieh.network.marketplace.dto.response.ReportResponse = safeApiCallRaw {
        client.post("/api/admin/reports/$id/resolve") {
            contentType(ContentType.Application.Json)
            setBody(com.kazemieh.network.marketplace.dto.request.ResolveReportRequest(status, reason, expectedRevision))
        }
    }

    override suspend fun adminCreateRasteh(request: com.kazemieh.network.marketplace.dto.request.CreateRastehRequest): RastehResponse = safeApiCallRaw {
        client.post("/api/admin/rastehs") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    override suspend fun adminUpdateRasteh(id: Long, request: com.kazemieh.network.marketplace.dto.request.CreateRastehRequest): RastehResponse = safeApiCallRaw {
        client.put("/api/admin/rastehs/$id") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    override suspend fun adminCreateLocation(request: com.kazemieh.network.marketplace.dto.request.CreateLocationRequest): LocationResponse = safeApiCallRaw {
        client.post("/api/admin/locations") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    override suspend fun adminMapLocation(rastehId: Long, locationId: Long) = safeApiCallRaw<Unit> {
        client.post("/api/admin/rastehs/$rastehId/locations/$locationId")
    }

    override suspend fun getMyShopProducts(shopId: Long): List<ProductResponse> = safeApiCallRaw {
        client.get("/api/vendor/products/shop/$shopId")
    }

    @OptIn(kotlin.uuid.ExperimentalUuidApi::class)
    override suspend fun createProduct(request: CreateProductRequest, publicationId: String?): ProductResponse = safeApiCallRaw {
        client.post("/api/v1/offers/marketplace") {
            header("Idempotency-Key", publicationId ?: kotlin.uuid.Uuid.random().toString())
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    override suspend fun updateProduct(id: Long, request: UpdateProductRequest): ProductResponse = safeApiCallRaw {
        client.put("/api/v1/offers/marketplace/$id") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    override suspend fun deleteProduct(id: Long) = safeApiCallRaw<Unit> {
        client.delete("/api/v1/offers/marketplace/$id")
    }

    override suspend fun getReviews(shopId: Long): List<ReviewResponse> = safeApiCallRaw {
        client.get("/api/reviews") { parameter("shopId", shopId) }
    }

    override suspend fun createReview(request: CreateReviewRequest): ReviewResponse = safeApiCallRaw {
        client.post("/api/reviews") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    override suspend fun searchShops(query: String?, rastehId: Long?, locationId: Long?, type: String?, sort: String?): List<ShopResponse> = safeApiCallRaw {
        client.get("/api/search/shops") {
            if (!query.isNullOrBlank()) parameter("query", query)
            if (rastehId != null) parameter("rastehId", rastehId)
            if (locationId != null) parameter("locationId", locationId)
            if (type != null) parameter("type", type)
            if (sort != null) parameter("sort", sort)
        }
    }

    override suspend fun searchProducts(query: String?, shopId: Long?, condition: String?, minPrice: Long?, maxPrice: Long?, sort: String?, cityId: Long?, categoryId: Long?, freshOnly: Boolean, neighborhoodIds: List<String>): List<ProductResponse> = safeApiCallRaw {
        client.get("/api/search/products") {
            cityId?.let { parameter("cityId", it) }
            categoryId?.let { parameter("categoryId", it) }
            if (freshOnly) parameter("freshOnly", true)
            neighborhoodIds.forEach { parameter("neighborhoodId", it) }
            if (!query.isNullOrBlank()) parameter("query", query)
            if (shopId != null) parameter("shopId", shopId)
            if (condition != null) parameter("condition", condition)
            if (minPrice != null) parameter("minPrice", minPrice)
            if (maxPrice != null) parameter("maxPrice", maxPrice)
            if (sort != null) parameter("sort", sort)
        }
    }

    override suspend fun createOrder(request: CreateOrderRequest): OrderResponse = safeApiCallRaw {
        client.post("/api/orders") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    override suspend fun getMyOrders(): List<OrderResponse> = safeApiCallRaw {
        client.get("/api/orders/mine")
    }

    override suspend fun getOrder(id: Long): OrderResponse = safeApiCallRaw {
        client.get("/api/orders/$id")
    }

    override suspend fun getVendorOrders(shopId: Long): List<OrderResponse> = safeApiCallRaw {
        client.get("/api/vendor/orders/shop/$shopId")
    }

    override suspend fun updateOrderStatus(id: Long, request: UpdateOrderStatusRequest): OrderResponse = safeApiCallRaw {
        client.post("/api/orders/$id/status") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    override suspend fun getAdminShops(status: String): List<ShopResponse> = safeApiCallRaw {
        client.get("/api/admin/shops") {
            parameter("status", status)
        }
    }

    override suspend fun approveShop(id: Long, expectedRevision: Long?): ShopResponse = safeApiCallRaw {
        client.post("/api/admin/shops/$id/approve") {
            contentType(ContentType.Application.Json)
            setBody(com.kazemieh.network.marketplace.dto.request.ReviewShopRequest(expectedRevision = expectedRevision))
        }
    }

    override suspend fun rejectShop(id: Long, reason: String, expectedRevision: Long?): ShopResponse = safeApiCallRaw {
        client.post("/api/admin/shops/$id/reject") {
            contentType(ContentType.Application.Json)
            setBody(com.kazemieh.network.marketplace.dto.request.ReviewShopRequest(reason = reason, expectedRevision = expectedRevision))
        }
    }

    override suspend fun suspendShop(id: Long, expectedRevision: Long?): ShopResponse = safeApiCallRaw {
        client.post("/api/admin/shops/$id/suspend") {
            contentType(ContentType.Application.Json)
            setBody(com.kazemieh.network.marketplace.dto.request.ReviewShopRequest(expectedRevision = expectedRevision))
        }
    }
}
