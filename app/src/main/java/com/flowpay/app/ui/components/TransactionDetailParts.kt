// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Flowpay

package com.flowpay.app.ui.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flowpay.app.R
import com.flowpay.app.data.Transaction
import com.flowpay.app.ui.theme.FlowpayDarkGray
import com.flowpay.app.ui.theme.FlowpayStatusError
import com.flowpay.app.ui.theme.FlowpayTextLightGray
import com.flowpay.app.ui.theme.FlowpayTextPale
import com.flowpay.app.ui.theme.LocalFlowpayAccentTheme
import com.flowpay.app.utils.TransactionExport

@Composable
fun TransactionDetailActionRow(
    transaction: Transaction,
    onPayAgain: ((phone: String, name: String?, amount: String) -> Unit)?
) {
    val context = LocalContext.current
    val accent = LocalFlowpayAccentTheme.current
    val shareChooserTitle = stringResource(R.string.share_receipt_chooser)
    val phone = transaction.phoneNumber?.takeIf { it.isNotBlank() }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ActionChipButton(
            label = stringResource(R.string.action_share),
            icon = Icons.Default.Share,
            containerColor = FlowpayDarkGray,
            contentColor = Color.White,
            modifier = Modifier.weight(1f),
            onClick = {
                val receipt = TransactionExport.buildReceiptText(transaction)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, receipt)
                }
                context.startActivity(Intent.createChooser(sendIntent, shareChooserTitle))
            }
        )
        if (onPayAgain != null && phone != null) {
            ActionChipButton(
                label = stringResource(R.string.action_pay_again),
                icon = Icons.Default.Replay,
                containerColor = accent.primary.copy(alpha = 0.2f),
                contentColor = accent.primary,
                modifier = Modifier.weight(1f),
                onClick = { onPayAgain(phone, transaction.recipientName, transaction.amount) }
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun ActionChipButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TransactionSmsExcerptCard(excerpt: String) {
    Surface(modifier = Modifier.fillMaxWidth(), color = FlowpayDarkGray, shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(R.string.detail_bank_confirmation),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = FlowpayTextLightGray
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = excerpt,
                fontSize = 12.sp,
                color = FlowpayTextLightGray,
                fontFamily = FontFamily.Monospace,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun TransactionDeleteButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FlowpayStatusError.copy(alpha = 0.1f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick
            )
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.detail_delete_transaction),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = FlowpayStatusError
        )
    }
}

@Composable
fun DeleteTransactionConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FlowpayDarkGray,
        titleContentColor = Color.White,
        textContentColor = FlowpayTextPale,
        title = {
            Text(
                stringResource(R.string.detail_delete_confirm_title),
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp
            )
        },
        text = { Text(stringResource(R.string.detail_delete_confirm_body), fontSize = 14.sp, lineHeight = 20.sp) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.action_delete),
                    color = FlowpayStatusError,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = FlowpayTextLightGray)
            }
        }
    )
}
