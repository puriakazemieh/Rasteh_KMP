package com.kazemieh.network.marketplace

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

interface MarketplaceApi {
    suspend fun getRastehs(): List<RastehResponse>
    suspend fun getLocationsByRasteh(rastehId: Long): List<LocationResponse>
    suspend fun getLocation(id: Long): LocationResponse
    suspend fun getCities(query: String?): List<CityResponse>

    suspend fun registerShop(request: CreateShopRequest): ShopResponse
    suspend fun updateShopProfile(
        id: Long, request: com.kazemieh.network.marketplace.dto.request.EditShopProfileRequest,
    ): ShopResponse

    suspend fun getMyShops(): List<ShopResponse>
    suspend fun getShop(id: Long): ShopResponse

    // فهرستِ فروشگاه‌های محل (rastehSearch)
    suspend fun getShopsByLocation(locationId: Long, rastehId: Long?): List<ShopResponse>

    // کاتالوگ
    suspend fun getProductsByShop(shopId: Long): List<ProductResponse>
    suspend fun getProductsByLocation(locationId: Long): List<ProductResponse>
    suspend fun getProduct(id: Long): ProductResponse
    suspend fun compareProducts(id: Long, point: com.kazemieh.common.discovery.MarketPoint?): List<ProductResponse>

    suspend fun getOtherSellers(id: Long): List<ProductResponse>

    // مدیریتِ کالا (ونـدور)
    suspend fun getMyShopProducts(shopId: Long): List<ProductResponse>
    suspend fun createProduct(request: CreateProductRequest, publicationId: String? = null): ProductResponse
    suspend fun updateProduct(id: Long, request: UpdateProductRequest): ProductResponse
    suspend fun deleteProduct(id: Long)

    // نظرات
    suspend fun getReviews(shopId: Long): List<ReviewResponse>
    suspend fun createReview(request: CreateReviewRequest): ReviewResponse

    // جست‌وجو
    suspend fun searchShops(query: String?, rastehId: Long?, locationId: Long?, type: String?, sort: String?): List<ShopResponse>
    suspend fun searchProducts(query: String?, shopId: Long?, condition: String?, minPrice: Long?, maxPrice: Long?, sort: String?, cityId: Long? = null, categoryId: Long? = null, freshOnly: Boolean = false, neighborhoodIds: List<String> = emptyList()): List<ProductResponse>

    // سفارش
    suspend fun createOrder(request: CreateOrderRequest): OrderResponse
    suspend fun getMyOrders(): List<OrderResponse>
    suspend fun getOrder(id: Long): OrderResponse
    suspend fun getVendorOrders(shopId: Long): List<OrderResponse>
    suspend fun updateOrderStatus(id: Long, request: UpdateOrderStatusRequest): OrderResponse

    // گزارشِ تخلف
    suspend fun createReport(request: com.kazemieh.network.marketplace.dto.request.CreateReportRequest): com.kazemieh.network.marketplace.dto.response.ReportResponse

    // admin
    suspend fun getAdminShops(status: String): List<ShopResponse>

    // ادمین: گزارش‌ها + مدیریتِ راسته/محل
    suspend fun getAdminReports(status: String?): List<com.kazemieh.network.marketplace.dto.response.ReportResponse>
    suspend fun getAdminReport(id: Long): com.kazemieh.network.marketplace.dto.response.ReportResponse

    suspend fun resolveReport(id: Long, status: String, reason: String?, expectedRevision: Long?): com.kazemieh.network.marketplace.dto.response.ReportResponse
    suspend fun adminCreateRasteh(request: com.kazemieh.network.marketplace.dto.request.CreateRastehRequest): RastehResponse

    suspend fun adminUpdateRasteh(id: Long, request: com.kazemieh.network.marketplace.dto.request.CreateRastehRequest): RastehResponse
    suspend fun adminCreateLocation(request: com.kazemieh.network.marketplace.dto.request.CreateLocationRequest): LocationResponse
    suspend fun adminMapLocation(rastehId: Long, locationId: Long)
    suspend fun approveShop(id: Long, expectedRevision: Long?): ShopResponse
    suspend fun rejectShop(id: Long, reason: String, expectedRevision: Long?): ShopResponse
    suspend fun suspendShop(id: Long, expectedRevision: Long?): ShopResponse
}
