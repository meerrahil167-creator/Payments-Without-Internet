// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Flowpay

package com.flowpay.app.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneNumberUtilsTest {

    @Test
    fun cleanIndianPhoneNumber_stripsCountryCodeAndFormatting() {
        assertEquals("9876543210", PhoneNumberUtils.cleanIndianPhoneNumber("+91 98765 43210"))
        assertEquals("9876543210", PhoneNumberUtils.cleanIndianPhoneNumber("91-98765-43210"))
        assertEquals("9876543210", PhoneNumberUtils.cleanIndianPhoneNumber("09876543210"))
        assertEquals("9876543210", PhoneNumberUtils.cleanIndianPhoneNumber("(98765) 43210"))
        assertEquals("98765", PhoneNumberUtils.cleanIndianPhoneNumber("98765"))
        assertEquals("", PhoneNumberUtils.cleanIndianPhoneNumber(null))
        assertEquals("", PhoneNumberUtils.cleanIndianPhoneNumber("   "))
    }
}
