// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Flowpay

package com.flowpay.app.payment

/**
 * Pure catalog of NPCI *99# USSD quick-action codes for offline banking.
 * Kept Android-free so every shortcode and carrier check is unit-testable.
 */
object UssdQuickCodes {

    enum class Action(val code: String) {
        CHECK_BALANCE("*99*3#"),
        MY_PROFILE("*99*4#"),
        PENDING_REQUESTS("*99*5#"),
        TRANSACTIONS("*99*6#"),
        UPI_PIN("*99*7#"),
        MENU("*99#")
    }

    /**
     * Encodes `#` as `%23` so Android's `tel:` URI parser does not strip the
     * trailing hash before handing the USSD code to the dialer.
     */
    fun encodeTelUri(code: String): String =
        "tel:" + code.replace("#", "%23")

    /**
     * Jio is VoLTE-only and does not carry GSM *99# USSD sessions.
     */
    fun isUssdSupportedForCarrier(carrierId: String?): Boolean =
        carrierId?.trim()?.lowercase() != "jio"
}
