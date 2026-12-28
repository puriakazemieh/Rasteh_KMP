package com.kazemieh.support

import com.kazemieh.designsystem.Resources
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class SupportResourcesSmokeTest {

    @Test
    fun contactUsResourceReferencesAreDefined() {
        assertNotNull(Resources.String.ContactUs)
        assertNotNull(Resources.String.BackArrowDesc)
        assertEquals(Resources.String.ContactUs, Resources.String.ContactUs)
    }
}
