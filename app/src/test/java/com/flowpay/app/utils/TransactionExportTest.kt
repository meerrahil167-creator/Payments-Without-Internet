// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Flowpay

package com.flowpay.app.utils

import com.flowpay.app.data.Transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TransactionExportTest {

    private companion object {
        const val TEST_YEAR = 2026
        const val DAY_DEC = 20
        const val DAY_NOV = 5
        const val HOUR_MORNING = 10
        const val EXPECTED_TOTAL = 2050.0
        const val EXPECTED_MONTH = 1750.0
        const val EXPECTED_SUCCESS = 3
        const val EXPECTED_FAILED = 2
        const val EXPECTED_PENDING = 1
        const val EXPECTED_UNVERIFIED = 1
        const val DELTA = 0.001
        const val SAMPLE_TIMESTAMP = 1_700_000_000_000L
    }

    private fun tx(
        id: String,
        amount: String,
        status: String,
        timestamp: Long,
        recipient: String? = "Alice"
    ) = Transaction(
        transactionId = id,
        amount = amount,
        status = status,
        bankName = "HDFC Bank",
        smsExcerpt = "",
        timestamp = timestamp,
        upiId = "alice@upi",
        recipientName = recipient,
        phoneNumber = "9876543210",
        bankRef = "123456789012"
    )

    @Test
    fun computeSummary_aggregatesTotalsAndMonthlySpend() {
        val now = Calendar.getInstance().apply {
            set(TEST_YEAR, Calendar.DECEMBER, DAY_DEC, HOUR_MORNING, 0, 0)
        }.timeInMillis
        val lastMonth = Calendar.getInstance().apply {
            set(TEST_YEAR, Calendar.NOVEMBER, DAY_NOV, HOUR_MORNING, 0, 0)
        }.timeInMillis

        val summary = TransactionExport.computeSummary(
            listOf(
                tx("1", "500", "SUCCESS", now),
                tx("2", "1,250", "COMPLETED", now),
                tx("3", "300", "SUCCESS", lastMonth),
                tx("4", "999", "FAILED", now),
                tx("5", "200", "CANCELLED", now),
                tx("6", "100", "PENDING", now),
                tx("7", "50", "UNVERIFIED", now)
            ),
            nowMillis = now
        )

        assertEquals(EXPECTED_TOTAL, summary.totalPaid, DELTA)
        assertEquals(EXPECTED_MONTH, summary.thisMonthPaid, DELTA)
        assertEquals(EXPECTED_SUCCESS, summary.successCount)
        assertEquals(EXPECTED_FAILED, summary.failedCount)
        assertEquals(EXPECTED_PENDING, summary.pendingCount)
        assertEquals(EXPECTED_UNVERIFIED, summary.unverifiedCount)
    }

    @Test
    fun escapeCsv_quotesCommasAndNeutralizesFormulas() {
        assertEquals("plain", TransactionExport.escapeCsv("plain"))
        assertEquals("\"a,b\"", TransactionExport.escapeCsv("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", TransactionExport.escapeCsv("say \"hi\""))
        assertEquals("\"'=SUM(A1)\"", TransactionExport.escapeCsv("=SUM(A1)"))
        assertEquals("\"'+919876543210\"", TransactionExport.escapeCsv("+919876543210"))
    }

    @Test
    fun buildCsv_containsHeaderAndRowData() {
        val csv = TransactionExport.buildCsv(
            listOf(tx("t1", "250", "SUCCESS", SAMPLE_TIMESTAMP, recipient = "Store, Main"))
        )
        val lines = csv.trim().lines()
        assertEquals(2, lines.size)
        assertTrue(lines[0].startsWith("Date,Status,Type,Amount (INR)"))
        assertTrue(lines[1].contains("\"Store, Main\""))
        assertTrue(lines[1].contains("HDFC Bank"))
    }

    @Test
    fun buildReceiptText_includesCoreFields() {
        val receipt = TransactionExport.buildReceiptFromData(
            ReceiptData(
                status = "SUCCESS",
                amount = "1500",
                bankName = "SBI",
                reference = "998877665544",
                timestamp = SAMPLE_TIMESTAMP,
                recipientName = "Chai Shop",
                phoneNumber = "9876543210",
                upiId = "chai@sbi"
            )
        )
        assertTrue(receipt.contains("Flowpay Payment Receipt"))
        assertTrue(receipt.contains("Status: SUCCESS"))
        assertTrue(receipt.contains("Chai Shop"))
        assertTrue(receipt.contains("9876543210"))
        assertTrue(receipt.contains("chai@sbi"))
        assertTrue(receipt.contains("998877665544"))
    }
}
