// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Flowpay

package com.flowpay.app.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.flowpay.app.R
import com.flowpay.app.data.Transaction
import com.flowpay.app.ui.theme.FlowpayDarkGray
import com.flowpay.app.ui.theme.FlowpayLightGray
import com.flowpay.app.ui.theme.FlowpayMediumGray
import com.flowpay.app.ui.theme.FlowpaySurfaceDim
import com.flowpay.app.ui.theme.FlowpayTextLightGray
import com.flowpay.app.ui.theme.FlowpayTextPale
import com.flowpay.app.ui.theme.LocalFlowpayAccentTheme
import com.flowpay.app.ui.theme.statusColor
import com.flowpay.app.utils.CurrencyFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TransactionDetailDialog(
    transaction: Transaction,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onPayAgain: ((phone: String, name: String?, amount: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val copyAndToast: (String) -> Unit = { value ->
        clipboardManager.setText(AnnotatedString(value))
        Toast.makeText(context, R.string.toast_copied, Toast.LENGTH_SHORT).show()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.fillMaxWidth(), color = FlowpaySurfaceDim, shape = RoundedCornerShape(24.dp)) {
            Column(
                modifier = Modifier.padding(24.dp).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DetailDialogHeader(onDismiss = onDismiss)
                Spacer(modifier = Modifier.height(24.dp))
                DetailAmountAndStatus(transaction = transaction)
                Spacer(modifier = Modifier.height(24.dp))
                DetailFieldsCard(transaction = transaction, onCopy = copyAndToast)
                if (transaction.smsExcerpt.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    TransactionSmsExcerptCard(excerpt = transaction.smsExcerpt)
                }
                Spacer(modifier = Modifier.height(16.dp))
                TransactionDetailActionRow(transaction = transaction, onPayAgain = onPayAgain)
                if (onDelete != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    TransactionDeleteButton(onClick = { showDeleteConfirm = true })
                }
            }
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        DeleteTransactionConfirmDialog(
            onConfirm = {
                showDeleteConfirm = false
                onDelete()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun DetailDialogHeader(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier.width(40.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(FlowpayLightGray)
    )
    Spacer(modifier = Modifier.height(16.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.detail_title),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(FlowpayDarkGray)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.detail_close),
                tint = FlowpayTextLightGray,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun DetailAmountAndStatus(transaction: Transaction) {
    val accent = LocalFlowpayAccentTheme.current
    val color = statusColor(transaction.status)
    Text(
        text = stringResource(R.string.amount_rupees, CurrencyFormat.inr(transaction.amount)),
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold,
        color = accent.headerGradientStart,
        textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(8.dp))
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = transaction.status.lowercase().replaceFirstChar { it.uppercase() },
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
    statusExplainerText(transaction.status)?.let { explainer ->
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = explainer,
            fontSize = 12.sp,
            color = FlowpayTextPale,
            textAlign = TextAlign.Center,
            lineHeight = 16.sp,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

@Composable
private fun DetailFieldsCard(
    transaction: Transaction,
    onCopy: (String) -> Unit
) {
    Surface(modifier = Modifier.fillMaxWidth(), color = FlowpayDarkGray, shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (!transaction.bankRef.isNullOrEmpty()) {
                DetailRow(stringResource(R.string.label_bank_reference), transaction.bankRef) {
                    onCopy(transaction.bankRef)
                }
                DetailDivider()
            }
            DetailRow(stringResource(R.string.label_bank), transaction.bankName) { onCopy(transaction.bankName) }
            if (!transaction.recipientName.isNullOrEmpty()) {
                DetailDivider()
                DetailRow(stringResource(R.string.detail_label_recipient), transaction.recipientName) {
                    onCopy(transaction.recipientName)
                }
            }
            if (!transaction.phoneNumber.isNullOrEmpty()) {
                DetailDivider()
                DetailRow(stringResource(R.string.detail_label_phone_number), transaction.phoneNumber) {
                    onCopy(transaction.phoneNumber)
                }
            }
            if (!transaction.upiId.isNullOrEmpty()) {
                DetailDivider()
                DetailRow(stringResource(R.string.label_upi_id), transaction.upiId) { onCopy(transaction.upiId) }
            }
            DetailDivider()
            val formattedDate = formatFullDate(transaction.timestamp)
            DetailRow(stringResource(R.string.label_date_time), formattedDate) { onCopy(formattedDate) }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, fontSize = 12.sp, color = FlowpayTextLightGray)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(FlowpayMediumGray)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onCopy
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = stringResource(R.string.detail_cd_copy),
                modifier = Modifier.size(14.dp),
                tint = FlowpayTextLightGray
            )
        }
    }
}

@Composable
private fun DetailDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 2.dp),
        thickness = 0.5.dp,
        color = FlowpayMediumGray
    )
}

@Composable
private fun statusExplainerText(status: String): String? = when (status.uppercase()) {
    "PENDING" -> stringResource(R.string.status_explainer_pending)
    "UNVERIFIED" -> stringResource(R.string.status_explainer_unverified)
    "NEEDS_REVIEW" -> stringResource(R.string.status_explainer_needs_review)
    "CANCELLED" -> stringResource(R.string.status_explainer_cancelled)
    "FAILED" -> stringResource(R.string.status_explainer_failed)
    else -> null
}

private fun formatFullDate(timestamp: Long): String {
    val formatter = SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale("en", "IN"))
    return formatter.format(Date(timestamp))
}
