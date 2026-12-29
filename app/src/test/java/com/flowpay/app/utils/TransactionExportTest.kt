// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Flowpay

package com.flowpay.app.utils

import com.flowpay.app.data.Transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TransactionExportTest {

    private fun tx(
        id: String,
        amount: String,
        status: String,
        timestamp: Long,
        recipient: String? = "Alice",
        phone: String? = "9876543210",
        upiId: String? = "alice@upi",
        bankRef: String? = "123456789012"
    ) = Transaction(
        transactionId = id,
        amount = amount,
        status = status,
        bankName = "HDFC Bank",
        smsExcerpt = "",
        timestamp = timestamp,
        upiId = upiId,
        recipientName = recipient,
        phoneNumber = phone,
        bankRef = bankRef
    )

    @Test
    fun computeSummary_aggregatesTotalsAndMonthlySpend() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 20, 10, 0, 0)
        }.timeInMillis
        val lastMonth = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 5, 10, 0, 0)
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

        assertEquals(2050.0, summary.totalPaid, 0.001)
        assertEquals(1750.0, summary.thisMonthPaid, 0.001)
        assertEquals(3, summary.successCount)
        assertEquals(2, summary.failedCount)
        assertEquals(1, summary.pendingCount)
        assertEquals(1, summary.unverifiedCount)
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
            listOf(tx("t1", "250", "SUCCESS", 1700000000000L, recipient = "Store, Main"))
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
                timestamp = 1700000000000L,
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
