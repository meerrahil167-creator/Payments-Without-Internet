// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Flowpay

package com.flowpay.app.utils

import com.flowpay.app.data.Transaction
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Aggregate metrics for the transaction history summary card.
 */
data class TransactionSummary(
    val totalPaid: Double,
    val thisMonthPaid: Double,
    val successCount: Int,
    val failedCount: Int,
    val pendingCount: Int,
    val unverifiedCount: Int
)

/**
 * Value object for generating a receipt from Intent extras on the result screen.
 */
data class ReceiptData(
    val status: String,
    val amount: String,
    val bankName: String,
    val reference: String,
    val timestamp: Long,
    val recipientName: String? = null,
    val phoneNumber: String? = null,
    val upiId: String? = null
)

/**
 * Pure export and summary utilities for Flowpay transactions.
 * Generates RFC-4180 CSV rows and plain-text shareable payment receipts
 * without touching storage or network APIs.
 */
object TransactionExport {

    private val SUCCESS_STATUSES = setOf("SUCCESS", "SUCCESSFUL", "COMPLETED")
    private val FAILED_STATUSES = setOf("FAILED", "DECLINED", "CANCELLED")
    private val PENDING_STATUSES = setOf("PENDING", "NEEDS_REVIEW")

    private const val CSV_HEADER = "Date,Status,Type,Amount (INR),Recipient,Phone,UPI ID,Bank,Bank Ref"

    fun computeSummary(
        transactions: List<Transaction>,
        nowMillis: Long = System.currentTimeMillis()
    ): TransactionSummary {
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val currentYear = nowCal.get(Calendar.YEAR)
        val currentMonth = nowCal.get(Calendar.MONTH)

        var totalPaid = 0.0
        var thisMonthPaid = 0.0
        var successCount = 0
        var failedCount = 0
        var pendingCount = 0
        var unverifiedCount = 0

        for (tx in transactions) {
            val status = tx.status.uppercase(Locale.US)
            when (status) {
                in SUCCESS_STATUSES -> {
                    successCount++
                    val amt = tx.amount.replace(",", "").toDoubleOrNull() ?: 0.0
                    totalPaid += amt
                    val txCal = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
                    if (txCal.get(Calendar.YEAR) == currentYear &&
                        txCal.get(Calendar.MONTH) == currentMonth
                    ) {
                        thisMonthPaid += amt
                    }
                }
                in FAILED_STATUSES -> failedCount++
                in PENDING_STATUSES -> pendingCount++
                else -> unverifiedCount++
            }
        }

        return TransactionSummary(
            totalPaid = totalPaid,
            thisMonthPaid = thisMonthPaid,
            successCount = successCount,
            failedCount = failedCount,
            pendingCount = pendingCount,
            unverifiedCount = unverifiedCount
        )
    }

    fun buildCsv(transactions: List<Transaction>): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale("en", "IN"))
        val sb = StringBuilder()
        sb.appendLine(CSV_HEADER)
        for (tx in transactions) {
            val fields = listOf(
                dateFormat.format(Date(tx.timestamp)),
                tx.status,
                tx.transactionType,
                tx.amount,
                tx.recipientName.orEmpty(),
                tx.phoneNumber.orEmpty(),
                tx.upiId.orEmpty(),
                tx.bankName,
                tx.bankRef.orEmpty()
            )
            sb.appendLine(fields.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString()
    }

    fun buildReceiptText(
        transaction: Transaction,
        locale: Locale = Locale("en", "IN")
    ): String {
        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", locale)
        val lines = mutableListOf<String>()
        lines.add("Flowpay Payment Receipt")
        lines.add("-----------------------")
        lines.add("Status: ${transaction.status}")
        lines.add("Amount: ₹${CurrencyFormat.inr(transaction.amount)}")
        transaction.recipientName?.takeIf { it.isNotBlank() }?.let {
            lines.add("To/From: $it")
        }
        transaction.phoneNumber?.takeIf { it.isNotBlank() }?.let {
            lines.add("Phone: $it")
        }
        transaction.upiId?.takeIf { it.isNotBlank() }?.let {
            lines.add("UPI ID: $it")
        }
        lines.add("Bank: ${transaction.bankName}")
        val ref = transaction.bankRef?.takeIf { it.isNotBlank() }
            ?: transaction.transactionId.substringBeforeLast('_').ifBlank { transaction.transactionId }
        lines.add("Ref: $ref")
        lines.add("Date: ${dateFormat.format(Date(transaction.timestamp))}")
        return lines.joinToString("\n")
    }

    fun buildReceiptFromData(data: ReceiptData): String = buildReceiptText(
        Transaction(
            transactionId = data.reference,
            amount = data.amount,
            status = data.status,
            bankName = data.bankName,
            smsExcerpt = "",
            timestamp = data.timestamp,
            upiId = data.upiId,
            recipientName = data.recipientName,
            phoneNumber = data.phoneNumber,
            bankRef = data.reference.takeIf { it.isNotBlank() && it != "N/A" }
        )
    )

    internal fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') ||
            value.contains('\n') || value.contains('\r')
        // Guard against spreadsheet formula injection (=, +, -, @)
        val safe = if (value.isNotEmpty() && value[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$value"
        } else {
            value
        }
        return if (needsQuotes || safe != value) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else {
            safe
        }
    }
}
