// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Flowpay

package com.flowpay.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flowpay.app.R
import com.flowpay.app.payment.UssdQuickCodes
import com.flowpay.app.ui.theme.FlowpayAccentGreenBright
import com.flowpay.app.ui.theme.FlowpayDarkGray
import com.flowpay.app.ui.theme.FlowpayMediumGray
import com.flowpay.app.ui.theme.FlowpayStatusWarning
import com.flowpay.app.ui.theme.FlowpayTextGray
import com.flowpay.app.ui.theme.FlowpayTextPale
import com.flowpay.app.ui.theme.LocalFlowpayAccentTheme

@Composable
fun RailReadinessBadges(
    isUssdReady: Boolean,
    isUpi123Ready: Boolean,
    onClick: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RailStatusPill(
            label = stringResource(
                if (isUssdReady) R.string.home_rail_ussd_ready else R.string.home_rail_ussd_setup
            ),
            ready = isUssdReady,
            onClick = onClick
        )
        RailStatusPill(
            label = stringResource(
                if (isUpi123Ready) R.string.home_rail_123_ready else R.string.home_rail_123_setup
            ),
            ready = isUpi123Ready,
            onClick = onClick
        )
    }
}

@Composable
private fun RailStatusPill(
    label: String,
    ready: Boolean,
    onClick: () -> Unit
) {
    val dotColor = if (ready) FlowpayAccentGreenBright else FlowpayStatusWarning
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.22f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
        Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color.White, maxLines = 1)
    }
}

@Composable
fun QuickPayRecipientsRow(
    payees: List<Pair<String, String>>,
    onSelect: (phone: String, name: String) -> Unit
) {
    val accent = LocalFlowpayAccentTheme.current
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text(
            text = stringResource(R.string.home_quick_pay),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = FlowpayTextPale,
            modifier = Modifier.padding(bottom = 10.dp, start = 4.dp)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(payees, key = { it.first }) { (phone, name) ->
                val initial = name.firstOrNull()?.uppercaseChar() ?: '?'
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(64.dp).clickable { onSelect(phone, name) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(accent.primary.copy(alpha = 0.18f))
                            .border(1.dp, accent.primary.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(initial.toString(), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = accent.primary)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = name,
                        fontSize = 11.sp,
                        color = FlowpayTextPale,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun QuickUssdActionsCard(
    carrierId: String,
    onAction: (UssdQuickCodes.Action) -> Unit
) {
    val supported = UssdQuickCodes.isUssdSupportedForCarrier(carrierId)
    val tiles = listOf(
        Triple(Icons.Default.AccountBalance, R.string.home_quick_action_balance, UssdQuickCodes.Action.CHECK_BALANCE),
        Triple(Icons.Default.Pin, R.string.home_quick_action_pin, UssdQuickCodes.Action.UPI_PIN),
        Triple(Icons.Default.Person, R.string.home_quick_action_profile, UssdQuickCodes.Action.MY_PROFILE),
        Triple(Icons.Default.Dialpad, R.string.home_quick_action_menu, UssdQuickCodes.Action.MENU)
    )
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = FlowpayDarkGray),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.home_quick_actions),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            if (!supported) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.home_quick_action_jio_note),
                    fontSize = 11.sp,
                    color = FlowpayStatusWarning
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tiles.forEach { (icon, labelRes, action) ->
                    QuickUssdTile(
                        icon = icon,
                        label = stringResource(labelRes),
                        enabled = supported,
                        onClick = { onAction(action) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickUssdTile(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (enabled) LocalFlowpayAccentTheme.current.primary else FlowpayTextGray
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(FlowpayMediumGray.copy(alpha = if (enabled) 0.7f else 0.35f))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (enabled) Color.White else FlowpayTextGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
