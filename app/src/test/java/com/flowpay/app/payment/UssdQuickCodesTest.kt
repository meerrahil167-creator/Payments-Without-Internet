// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Flowpay

package com.flowpay.app.payment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UssdQuickCodesTest {

    @Test
    fun encodeTelUri_encodesHashCharacters() {
        assertEquals("tel:*99*3%23", UssdQuickCodes.encodeTelUri(UssdQuickCodes.Action.CHECK_BALANCE.code))
        assertEquals("tel:*99*4%23", UssdQuickCodes.encodeTelUri(UssdQuickCodes.Action.MY_PROFILE.code))
        assertEquals("tel:*99*5%23", UssdQuickCodes.encodeTelUri(UssdQuickCodes.Action.PENDING_REQUESTS.code))
        assertEquals("tel:*99*6%23", UssdQuickCodes.encodeTelUri(UssdQuickCodes.Action.TRANSACTIONS.code))
        assertEquals("tel:*99*7%23", UssdQuickCodes.encodeTelUri(UssdQuickCodes.Action.UPI_PIN.code))
        assertEquals("tel:*99%23", UssdQuickCodes.encodeTelUri(UssdQuickCodes.Action.MENU.code))
    }

    @Test
    fun isUssdSupportedForCarrier_rejectsJioCaseInsensitive() {
        assertFalse(UssdQuickCodes.isUssdSupportedForCarrier("jio"))
        assertFalse(UssdQuickCodes.isUssdSupportedForCarrier(" Jio "))
        assertTrue(UssdQuickCodes.isUssdSupportedForCarrier("airtel"))
        assertTrue(UssdQuickCodes.isUssdSupportedForCarrier("vodafone"))
        assertTrue(UssdQuickCodes.isUssdSupportedForCarrier("bsnl"))
        assertTrue(UssdQuickCodes.isUssdSupportedForCarrier(null))
        assertTrue(UssdQuickCodes.isUssdSupportedForCarrier(""))
    }
}
