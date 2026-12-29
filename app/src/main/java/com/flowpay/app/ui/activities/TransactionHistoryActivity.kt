// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Flowpay

package com.flowpay.app.ui.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.flowpay.app.FlowpayApplication
import com.flowpay.app.MainActivity
import com.flowpay.app.R
import com.flowpay.app.constants.AppConstants
import com.flowpay.app.data.Transaction
import com.flowpay.app.ui.components.TransactionDetailDialog
import com.flowpay.app.ui.theme.FlowpayDarkGray
import com.flowpay.app.ui.theme.FlowpayMediumGray
import com.flowpay.app.ui.theme.FlowpayStatusError
import com.flowpay.app.ui.theme.FlowpayStatusSuccess
import com.flowpay.app.ui.theme.FlowpayTextLightGray
import com.flowpay.app.ui.theme.FlowpayTextPale
import com.flowpay.app.ui.theme.FlowpayTheme
import com.flowpay.app.ui.theme.LocalFlowpayAccentTheme
import com.flowpay.app.ui.theme.accentThemeFor
import com.flowpay.app.ui.theme.statusColor
import com.flowpay.app.utils.CurrencyFormat
import com.flowpay.app.utils.TransactionExport
import com.flowpay.app.utils.TransactionSummary
import com.flowpay.app.viewmodel.TransactionViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Utility functions
fun formatDate(timestamp: Long): String {
    val formatter = SimpleDateFormat("dd MMM, HH:mm", Locale("en", "IN"))
    return formatter.format(Date(timestamp))
}

fun formatTime(timestamp: Long): String {
    val formatter = SimpleDateFormat("hh:mm a", Locale("en", "IN"))
    return formatter.format(Date(timestamp))
}

@androidx.annotation.StringRes
fun statusLabelRes(status: String): Int = when (status.uppercase()) {
    "SUCCESS", "SUCCESSFUL", "COMPLETED" -> R.string.status_label_success
    "UNVERIFIED" -> R.string.status_label_unverified
    "NEEDS_REVIEW" -> R.string.status_label_needs_review
    "CANCELLED" -> R.string.status_label_cancelled
    "FAILED", "DECLINED" -> R.string.status_label_failed
    else -> R.string.status_label_pending
}

private enum class HistoryStatusFilter(@androidx.annotation.StringRes val labelRes: Int) {
    ALL(R.string.history_filter_all),
    SUCCESS(R.string.status_label_success),
    FAILED(R.string.status_label_failed),
    PENDING(R.string.status_label_pending),
    UNVERIFIED(R.string.status_label_unverified);

    fun matches(status: String): Boolean {
        val upper = status.uppercase(Locale.US)
        return when (this) {
            ALL -> true
            SUCCESS -> upper in setOf("SUCCESS", "SUCCESSFUL", "COMPLETED")
            FAILED -> upper in setOf("FAILED", "DECLINED", "CANCELLED")
            PENDING -> upper in setOf("PENDING", "NEEDS_REVIEW")
            UNVERIFIED -> upper == "UNVERIFIED"
        }
    }
}

private fun isSameDay(c1: Calendar, c2: Calendar): Boolean =
    c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
        c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)

class TransactionHistoryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.Theme_Flowpay)
        val settingsRepo = FlowpayApplication.from(this)?.settingsRepository
        setContent {
            val themeId = settingsRepo?.settingsFlow?.collectAsState()?.value?.accentTheme
            CompositionLocalProvider(LocalFlowpayAccentTheme provides accentThemeFor(themeId)) {
                FlowpayTheme {
                    TransactionHistoryScreen(
                        onBackClick = { finish() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionHistoryScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val transactionViewModel: TransactionViewModel = viewModel()

    var searchQuery by remember { mutableStateOf("") }
    var showSearchBar by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(HistoryStatusFilter.ALL) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }

    val allTransactions by transactionViewModel.loadAllTransactions().collectAsState(initial = emptyList())
    val isLoading by transactionViewModel.isLoading.collectAsState()
    val error by transactionViewModel.error.collectAsState()

    val summary = remember(allTransactions) {
        TransactionExport.computeSummary(allTransactions)
    }

    val filteredTransactions = remember(allTransactions, searchQuery, activeFilter) {
        allTransactions.filter { transaction ->
            val matchesStatus = activeFilter.matches(transaction.status)
            val matchesQuery = if (searchQuery.isBlank()) {
                true
            } else {
                transaction.recipientName?.contains(searchQuery, ignoreCase = true) == true ||
                    transaction.phoneNumber?.contains(searchQuery, ignoreCase = true) == true ||
                    transaction.bankName.contains(searchQuery, ignoreCase = true) ||
                    transaction.amount.contains(searchQuery, ignoreCase = true) ||
                    transaction.bankRef?.contains(searchQuery, ignoreCase = true) == true ||
                    transaction.upiId?.contains(searchQuery, ignoreCase = true) == true
            }
            matchesStatus && matchesQuery
        }
    }

    val groupToday = stringResource(R.string.history_group_today)
    val groupYesterday = stringResource(R.string.history_group_yesterday)
    val groupThisWeek = stringResource(R.string.history_group_this_week)
    val groupedTransactions = remember(filteredTransactions, groupToday, groupYesterday, groupThisWeek) {
        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val weekAgo = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -7) }
        val dateFormat = SimpleDateFormat("dd MMM", Locale("en", "IN"))

        val grouped = linkedMapOf<String, List<Transaction>>()
        filteredTransactions
            .sortedByDescending { it.timestamp }
            .groupBy { transaction ->
                val txCal = Calendar.getInstance().apply { timeInMillis = transaction.timestamp }
                when {
                    isSameDay(txCal, today) -> groupToday
                    isSameDay(txCal, yesterday) -> groupYesterday
                    txCal.after(weekAgo) -> groupThisWeek
                    else -> dateFormat.format(Date(transaction.timestamp))
                }
            }
            .forEach { (key, value) -> grouped[key] = value }
        grouped
    }

    val exportChooserTitle = stringResource(R.string.share_csv_chooser)
    val onExportCsv = {
        if (filteredTransactions.isEmpty()) {
            Toast.makeText(context, R.string.toast_nothing_to_export, Toast.LENGTH_SHORT).show()
        } else {
            val csv = TransactionExport.buildCsv(filteredTransactions)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_TEXT, csv)
                putExtra(Intent.EXTRA_SUBJECT, "flowpay_transactions.csv")
            }
            context.startActivity(Intent.createChooser(sendIntent, exportChooserTitle))
        }
    }

    val accent = LocalFlowpayAccentTheme.current

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 420.dp)
                    .align(Alignment.Center)
                    .background(Color.Black)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Compact Header
                HistoryHeaderBar(
                    showSearchBar = showSearchBar,
                    onBackClick = onBackClick,
                    onToggleSearch = { showSearchBar = !showSearchBar },
                    onExportCsv = onExportCsv
                )

                // Spending summary card
                if (allTransactions.isNotEmpty()) {
                    HistorySummaryCard(summary = summary)
                }

                // Search bar
                AnimatedVisibility(
                    visible = showSearchBar,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                stringResource(R.string.history_search_placeholder),
                                color = FlowpayTextLightGray,
                                fontSize = 14.sp
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 8.dp),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = FlowpayTextLightGray,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.history_clear),
                                        tint = FlowpayTextLightGray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = accent.primary,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = FlowpayDarkGray,
                            unfocusedContainerColor = FlowpayDarkGray
                        ),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true
                    )
                }

                // Filter chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(HistoryStatusFilter.entries) { filter ->
                        val selected = filter == activeFilter
                        FilterChip(
                            selected = selected,
                            onClick = { activeFilter = filter },
                            label = {
                                Text(
                                    text = stringResource(filter.labelRes),
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.primary.copy(alpha = 0.25f),
                                selectedLabelColor = accent.primary,
                                containerColor = FlowpayDarkGray,
                                labelColor = FlowpayTextPale
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Color.Transparent,
                                selectedBorderColor = accent.primary.copy(alpha = 0.6f)
                            )
                        )
                    }
                }

                // Transaction List
                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(32.dp),
                                color = accent.headerGradientStart,
                                strokeWidth = 3.dp
                            )
                        }
                    }
                    error != null -> {
                        HistoryStateMessage(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            iconTint = FlowpayStatusError,
                            title = stringResource(R.string.history_error_title),
                            actionLabel = stringResource(R.string.history_retry),
                            onAction = { transactionViewModel.refresh() }
                        )
                    }
                    filteredTransactions.isEmpty() -> {
                        val isFiltered = searchQuery.isNotEmpty() || activeFilter != HistoryStatusFilter.ALL
                        HistoryStateMessage(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            iconTint = FlowpayTextLightGray,
                            title = stringResource(
                                if (isFiltered) R.string.history_empty_search else R.string.history_empty_default
                            ),
                            subtitle = stringResource(
                                if (isFiltered) {
                                    R.string.history_empty_search_sub
                                } else {
                                    R.string.history_empty_default_sub
                                }
                            )
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)
                        ) {
                            groupedTransactions.forEach { (dateLabel, transactions) ->
                                item(key = "header_$dateLabel") {
                                    Text(
                                        text = dateLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FlowpayTextLightGray,
                                        letterSpacing = 0.5.sp,
                                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                                    )
                                }

                                itemsIndexed(
                                    items = transactions,
                                    key = { _, tx -> tx.transactionId }
                                ) { index, transaction ->
                                    TransactionHistoryItem(
                                        transaction = transaction,
                                        onClick = { selectedTransaction = transaction }
                                    )
                                    if (index < transactions.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 52.dp),
                                            thickness = 0.5.dp,
                                            color = FlowpayDarkGray
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedTransaction?.let { transaction ->
        TransactionDetailDialog(
            transaction = transaction,
            onDismiss = { selectedTransaction = null },
            onDelete = {
                transactionViewModel.deleteTransaction(transaction)
                selectedTransaction = null
            },
            onPayAgain = { phone, name, amount ->
                selectedTransaction = null
                val intent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                    putExtra(AppConstants.EXTRA_PAY_AGAIN_PHONE, phone)
                    putExtra(AppConstants.EXTRA_PAY_AGAIN_NAME, name)
                    putExtra(AppConstants.EXTRA_PAY_AGAIN_AMOUNT, amount.substringBefore('.').filter(Char::isDigit))
                }
                context.startActivity(intent)
            }
        )
    }
}

@Composable
private fun HistoryHeaderBar(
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
private fun HistorySummaryCard(summary: TransactionSummary) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = FlowpayDarkGray
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.history_summary_this_month),
                    fontSize = 11.sp,
                    color = FlowpayTextLightGray
                )
                Text(
                    text = stringResource(R.string.amount_rupees, CurrencyFormat.inr(summary.thisMonthPaid)),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.history_summary_total_paid),
                    fontSize = 11.sp,
                    color = FlowpayTextLightGray
                )
                Text(
                    text = stringResource(R.string.amount_rupees, CurrencyFormat.inr(summary.totalPaid)),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FlowpayTextPale
                )
            }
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
private fun HistoryStateMessage(
    modifier: Modifier = Modifier,
    iconTint: Color,
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val accent = LocalFlowpayAccentTheme.current
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(FlowpayMediumGray),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            subtitle?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = it, fontSize = 13.sp, color = FlowpayTextLightGray)
            }
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(onClick = onAction) {
                    Text(
                        text = actionLabel,
                        color = accent.primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionHistoryItem(
    transaction: Transaction,
    onClick: () -> Unit
) {
    val unknownLabel = stringResource(R.string.history_unknown_recipient)
    val displayName = transaction.recipientName?.takeIf { it.isNotEmpty() }
        ?: transaction.phoneNumber?.takeIf { it.isNotEmpty() }
        ?: unknownLabel
    val initial = displayName.first().uppercaseChar()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onClick() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TransactionAvatar(initial)

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = formatTime(transaction.timestamp),
                fontSize = 13.sp,
                color = FlowpayTextLightGray,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = stringResource(R.string.amount_rupees, CurrencyFormat.inr(transaction.amount)),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            StatusPill(transaction.status)
        }
    }
}

@Composable
private fun TransactionAvatar(initial: Char) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(FlowpayDarkGray),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial.toString(),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
private fun StatusPill(status: String) {
    val statusColor = statusColor(status)
    Text(
        text = stringResource(statusLabelRes(status)),
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = statusColor,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(statusColor.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}
