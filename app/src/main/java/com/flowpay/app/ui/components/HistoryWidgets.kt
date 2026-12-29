// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Flowpay

@file:Suppress("MatchingDeclarationName")

package com.flowpay.app.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flowpay.app.R
import com.flowpay.app.ui.theme.FlowpayDarkGray
import com.flowpay.app.ui.theme.FlowpayMediumGray
import com.flowpay.app.ui.theme.FlowpayStatusError
import com.flowpay.app.ui.theme.FlowpayStatusSuccess
import com.flowpay.app.ui.theme.FlowpayTextLightGray
import com.flowpay.app.ui.theme.FlowpayTextPale
import com.flowpay.app.ui.theme.LocalFlowpayAccentTheme
import com.flowpay.app.utils.CurrencyFormat
import com.flowpay.app.utils.TransactionSummary

data class HistoryMessageSpec(
    val iconTint: Color,
    val title: String,
    val subtitle: String? = null,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

@Composable
fun HistoryHeaderBar(
    showSearchBar: Boolean,
    onBackClick: () -> Unit,
    onToggleSearch: () -> Unit,
    onExportCsv: () -> Unit
) {
    val accent = LocalFlowpayAccentTheme.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(accent.headerGradientStart, accent.headerGradientEnd)
                )
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HeaderCircleButton(
                onClick = onBackClick,
                contentDescription = stringResource(R.string.history_back),
                icon = Icons.Default.ArrowBack
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.history_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 0.3.sp,
                modifier = Modifier.weight(1f)
            )
            HeaderCircleButton(
                onClick = onExportCsv,
                contentDescription = stringResource(R.string.action_export_csv),
                icon = Icons.Default.FileDownload
            )
            Spacer(modifier = Modifier.width(8.dp))
            HeaderCircleButton(
                onClick = onToggleSearch,
                contentDescription = stringResource(R.string.history_search),
                icon = Icons.Default.Search,
                active = showSearchBar
            )
        }
    }
}

@Composable
private fun HeaderCircleButton(
    onClick: () -> Unit,
    contentDescription: String,
    icon: ImageVector,
    active: Boolean = false
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (active) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.22f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun HistorySummaryCard(summary: TransactionSummary) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = FlowpayDarkGray
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SummaryMetric(
                label = stringResource(R.string.history_summary_this_month),
                value = stringResource(R.string.amount_rupees, CurrencyFormat.inr(summary.thisMonthPaid)),
                primary = true,
                modifier = Modifier.weight(1f)
            )
            SummaryMetric(
                label = stringResource(R.string.history_summary_total_paid),
                value = stringResource(R.string.amount_rupees, CurrencyFormat.inr(summary.totalPaid)),
                primary = false,
                modifier = Modifier.weight(1f)
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(R.string.history_summary_success_count, summary.successCount),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = FlowpayStatusSuccess
                )
                if (summary.failedCount > 0) {
                    Text(
                        text = stringResource(R.string.history_summary_failed_count, summary.failedCount),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = FlowpayStatusError
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(
    label: String,
    value: String,
    primary: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(text = label, fontSize = 11.sp, color = FlowpayTextLightGray)
        Text(
            text = value,
            fontSize = if (primary) 18.sp else 15.sp,
            fontWeight = if (primary) FontWeight.Bold else FontWeight.SemiBold,
            color = if (primary) Color.White else FlowpayTextPale
        )
    }
}

@Composable
fun HistoryStateMessage(
    spec: HistoryMessageSpec,
    modifier: Modifier = Modifier
) {
    val accent = LocalFlowpayAccentTheme.current
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(64.dp).clip(CircleShape).background(FlowpayMediumGray),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = spec.iconTint,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = spec.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            spec.subtitle?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = it, fontSize = 13.sp, color = FlowpayTextLightGray)
            }
            if (spec.actionLabel != null && spec.onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(onClick = spec.onAction) {
                    Text(spec.actionLabel, color = accent.primary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
