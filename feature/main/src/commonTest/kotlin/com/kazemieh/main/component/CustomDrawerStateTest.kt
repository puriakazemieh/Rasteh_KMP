package com.kazemieh.main.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CustomDrawerStateTest {

    @Test
    fun isOpenedReflectsStateAccurately() {
        assertTrue(CustomDrawerState.Opened.isOpened())
        assertFalse(CustomDrawerState.Closed.isOpened())
    }

    @Test
    fun oppositeTogglesBetweenOpenedAndClosed() {
        assertEquals(CustomDrawerState.Closed, CustomDrawerState.Opened.opposite())
        assertEquals(CustomDrawerState.Opened, CustomDrawerState.Closed.opposite())
        assertEquals(CustomDrawerState.Opened, CustomDrawerState.Opened.opposite().opposite())
    }
}
