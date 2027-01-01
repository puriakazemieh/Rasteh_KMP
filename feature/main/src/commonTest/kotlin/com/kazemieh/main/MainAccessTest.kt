package com.kazemieh.main

import com.kazemieh.domain.authorization.Capability
import com.kazemieh.domain.authorization.CapabilitySnapshot
import kotlin.test.*

class MainAccessTest {
    @Test
    fun managementNeedsActivePlatformScope() {
        val grants = CapabilitySnapshot(capabilities = setOf(Capability.PLATFORM_ROLE_MANAGE))
        val allowed = MainState().withAccess(grants, false)
        assertTrue(allowed.isSuperAdmin && allowed.isAdmin)
        assertFalse(allowed.withAccess(null, true).isAdmin)
        assertFalse(allowed.withAccess(grants.copy(shopId = 1), true).isSuperAdmin)
        assertFalse(allowed.withAccess(null, false).isVendor)
        assertTrue(allowed.withAccess(null, true).isVendor)
    }

    @Test
    fun reviewerCannotGrantCredit() {
        val grants = CapabilitySnapshot(capabilities = setOf(Capability.SHOP_APPLICATION_REVIEW))
        val reviewer = MainState().withAccess(grants, false)
        assertTrue(reviewer.isAdmin)
        assertFalse(reviewer.isSuperAdmin)
    }
}
