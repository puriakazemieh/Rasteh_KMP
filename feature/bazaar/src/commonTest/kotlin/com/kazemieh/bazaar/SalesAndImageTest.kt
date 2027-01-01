package com.kazemieh.bazaar

import com.kazemieh.domain.marketplace.Order
import com.kazemieh.domain.marketplace.OrderItem
import kotlin.test.*
import kotlin.time.Instant

class SalesAndImageTest {
    private val order = Order(1, 1, "shop", 2, null, "COMPLETED", 40.0, null, "2026-10-01T23:10:00Z",
        listOf(OrderItem(1, 1, "item", 20.0, 2, 40.0)))

    @Test
    fun onlyPermittedFulfillmentStepsAppear() {
        val path = listOf("PENDING", "CONFIRMED", "PREPARING", "READY", "COMPLETED")
        for ((before, after) in path.zipWithNext()) assertEquals(after, order.copy(status = before).nextFulfillment())
        for (terminal in listOf("COMPLETED", "CANCELLED", "UNKNOWN")) assertNull(order.copy(status = terminal).nextFulfillment())
    }

    @Test
    fun countsOnlyCompletedSalesInTehranDateWindow() {
        val report = salesPeriod(listOf(order, order.copy(createdAt = "2026-10-01T19:10:00Z"),
            order.copy(status = "READY"), order.copy(status = "CANCELLED"), order.copy(createdAt = "bad")),
            7, Instant.parse("2026-10-08T08:00:00Z"))
        assertEquals(listOf(40L, 0L, 0L, 0L, 0L, 0L, 0L), report.revenue)
        assertEquals(40L, report.sales)
        assertEquals(2, report.units)
        assertTrue(report.missing)
        assertEquals(listOf(1, 0, 0, 0, 0, 0, 0), report.counts)
    }

    @Test
    fun mediaPreflightRejectsTruncatedAndOversizedDimensions() {
        assertFalse(ByteArray(12).supportedPhoto())
        val header = ByteArray(28)
        header[0] = 0x89.toByte()
        header[1] = 0x50
        header[2] = 0x4e
        header[3] = 0x47
        header[18] = 0x20
        header[22] = 0x20
        assertFalse(header.supportedPhoto())
        header[18] = 1
        header[22] = 1
        assertTrue(header.supportedPhoto())
        header[16] = 1
        assertFalse(header.supportedPhoto())
    }
}
