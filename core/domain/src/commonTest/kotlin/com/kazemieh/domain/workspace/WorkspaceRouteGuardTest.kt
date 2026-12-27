package com.kazemieh.domain.workspace

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WorkspaceRouteGuardTest {
    @Test
    fun vendorRequiresExplicitShopIdAndCapability() {
        val noShop = WorkspaceContext(
            workspace = WorkspaceType.VENDOR,
            selectedShopId = null,
            capabilities = setOf(WorkspaceCapability.VENDOR_TODAY_READ),
        )
        assertFalse(WorkspaceRouteGuard.canAccess(noShop, WorkspaceCapability.VENDOR_TODAY_READ))

        val withShop = noShop.copy(selectedShopId = "shop-uuid-1")
        assertTrue(WorkspaceRouteGuard.canAccess(withShop, WorkspaceCapability.VENDOR_TODAY_READ))
        assertFalse(WorkspaceRouteGuard.canAccess(withShop, WorkspaceCapability.ADMIN_AUDIT_READ))
    }

    @Test
    fun agentCannotAccessAdminOrVendorRoutes() {
        val agent = WorkspaceContext(
            workspace = WorkspaceType.AGENT,
            capabilities = setOf(WorkspaceCapability.AGENT_CLUSTER_READ, WorkspaceCapability.AGENT_DRAFT_SYNC),
        )
        assertTrue(WorkspaceRouteGuard.canAccess(agent, WorkspaceCapability.AGENT_DRAFT_SYNC))
        assertFalse(WorkspaceRouteGuard.canAccess(agent, WorkspaceCapability.ADMIN_EXCEPTIONS_READ))
        assertFalse(WorkspaceRouteGuard.canAccess(agent, WorkspaceCapability.VENDOR_CATALOG_WRITE))
    }
}
