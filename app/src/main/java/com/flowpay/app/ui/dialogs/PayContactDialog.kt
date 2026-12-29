// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Flowpay

package com.flowpay.app.ui.dialogs

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PermContactCalendar
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flowpay.app.PermissionExplanationDialog
import com.flowpay.app.R
import com.flowpay.app.constants.AppConstants
import com.flowpay.app.managers.PermissionManager
import com.flowpay.app.payment.Upi123CallStringBuilder
import com.flowpay.app.payment.messageFor
import com.flowpay.app.ui.theme.FlowpayDarkGray
import com.flowpay.app.ui.theme.FlowpayLightGray
import com.flowpay.app.ui.theme.FlowpayMediumGray
import com.flowpay.app.ui.theme.FlowpayOutlineGray
import com.flowpay.app.ui.theme.FlowpayStatusError
import com.flowpay.app.ui.theme.FlowpayTextGray
import com.flowpay.app.ui.theme.FlowpayTextLightGray
import com.flowpay.app.ui.theme.FlowpayTextPale
import com.flowpay.app.ui.theme.LocalFlowpayAccentTheme
import com.flowpay.app.utils.CurrencyFormat
import com.flowpay.app.utils.PhoneNumberUtils
import com.flowpay.app.utils.findComponentActivity

private const val MOBILE_DIGITS = 10
private const val AMOUNT_MAX_LEN = 6

data class PayContactConfig(
    val initialPhone: String = "",
    val initialName: String? = null,
    val initialAmount: String = "",
    val recentPayees: List<Pair<String, String>> = emptyList()
)

@Composable
fun PayContactDialog(
    config: PayContactConfig,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    val context = LocalContext.current
    val hostActivity = remember(context) { context.findComponentActivity() }
    val permissionManager = remember(hostActivity) { hostActivity?.let { PermissionManager(it) } }
    var phone by remember(config.initialPhone) {
        mutableStateOf(PhoneNumberUtils.cleanIndianPhoneNumber(config.initialPhone))
    }
    var amount by remember(config.initialAmount) {
        mutableStateOf(config.initialAmount.filter(Char::isDigit).take(AMOUNT_MAX_LEN))
    }
    var contactName by remember(config.initialName) { mutableStateOf(config.initialName) }
    var showPicker by remember { mutableStateOf(false) }
    var showPermDialog by remember { mutableStateOf(false) }
    val isOverCap = (amount.toLongOrNull() ?: 0L) > AppConstants.UPI123PAY_MAX_AMOUNT.toLong()
    val canTransfer = phone.length == MOBILE_DIGITS && amount.isNotEmpty() && amount != "0" && !isOverCap
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) showPicker = true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FlowpayDarkGray,
        title = { DialogTitle() },
        text = {
            PayContactDialogFields(
                phone = phone,
                amount = amount,
                contactName = contactName,
                recentPayees = config.recentPayees,
                isOverCap = isOverCap,
                onPhoneChange = {
                    phone = PhoneNumberUtils.cleanIndianPhoneNumber(it)
                    contactName = null
                },
                onAmountChange = { if (it.all(Char::isDigit) && it.length <= AMOUNT_MAX_LEN) amount = it },
                onSelectPayee = { num, name ->
                    phone = num
                    contactName = name.takeIf { it != num }
                },
                onPickContact = {
                    handlePickContact(context, permissionManager, { showPicker = true }, { showPermDialog = true })
                }
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(phone, amount) }, enabled = canTransfer) {
                Text(
                    stringResource(R.string.action_transfer),
                    color = if (canTransfer) LocalFlowpayAccentTheme.current.accent else FlowpayTextGray
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = FlowpayTextLightGray)
            }
        }
    )

    PayContactAuxiliaryDialogs(
        showPicker = showPicker,
        showPermDialog = showPermDialog,
        onPickerDismiss = { showPicker = false },
        onContactSelected = { contact ->
            phone = PhoneNumberUtils.cleanIndianPhoneNumber(contact.phoneNumber)
            contactName = contact.name
            showPicker = false
        },
        onPermDismiss = { showPermDialog = false },
        onPermConfirm = {
            showPermDialog = false
            permLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    )
}

private fun handlePickContact(
    context: android.content.Context,
    permissionManager: PermissionManager?,
    onShowPicker: () -> Unit,
    onRequestPerm: () -> Unit
) {
    when {
        permissionManager == null -> Toast.makeText(
            context.applicationContext,
            R.string.home_contacts_unavailable,
            Toast.LENGTH_SHORT
        ).show()
        permissionManager.hasContactPermission() -> onShowPicker()
        else -> onRequestPerm()
    }
}

@Composable
private fun DialogTitle() {
    Text(
        text = stringResource(R.string.home_pay_contact),
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold
    )
}

@Suppress("LongParameterList")
@Composable
private fun PayContactDialogFields(
    phone: String,
    amount: String,
    contactName: String?,
    recentPayees: List<Pair<String, String>>,
    isOverCap: Boolean,
    onPhoneChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onSelectPayee: (String, String) -> Unit,
    onPickContact: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (recentPayees.isNotEmpty()) {
            RecentPayeesStrip(recentPayees, phone, onSelectPayee)
        }
        contactName?.let { SelectedContactBanner(it) }
        PhoneInputRow(phone, onPhoneChange, onPickContact)
        AmountInputField(amount, isOverCap, onAmountChange)
        QuickAmountsRow(amount, onAmountChange)
        AmountHelperText(isOverCap)
    }
}

@Suppress("LongParameterList")
@Composable
private fun PayContactAuxiliaryDialogs(
    showPicker: Boolean,
    showPermDialog: Boolean,
    onPickerDismiss: () -> Unit,
    onContactSelected: (Contact) -> Unit,
    onPermDismiss: () -> Unit,
    onPermConfirm: () -> Unit
) {
    if (showPicker) {
        ContactPickerDialog(onDismiss = onPickerDismiss, onContactSelected = onContactSelected)
    }
    if (showPermDialog) {
        PermissionExplanationDialog(
            title = stringResource(R.string.home_contacts_perm_title),
            message = stringResource(R.string.home_contacts_perm_message),
            confirmButtonText = stringResource(R.string.action_grant),
            onConfirm = onPermConfirm,
            onDismiss = onPermDismiss
        )
    }
}

@Composable
private fun RecentPayeesStrip(
    payees: List<Pair<String, String>>,
    selectedPhone: String,
    onSelect: (String, String) -> Unit
) {
    val accent = LocalFlowpayAccentTheme.current
    Text(
        text = stringResource(R.string.home_recent_payees),
        color = FlowpayTextLightGray,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(payees, key = { it.first }) { (num, name) ->
            val selected = selectedPhone == num
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) accent.accent.copy(alpha = 0.25f) else FlowpayMediumGray,
                modifier = Modifier.clickable { onSelect(num, name) }
            ) {
                Text(
                    text = name,
                    color = if (selected) accent.accent else FlowpayTextPale,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun SelectedContactBanner(name: String) {
    val accent = LocalFlowpayAccentTheme.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = accent.accent.copy(alpha = 0.15f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Person, contentDescription = null, tint = accent.accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.home_sending_to, name),
                color = accent.accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PhoneInputRow(
    phoneNumber: String,
    onPhoneChange: (String) -> Unit,
    onPickContact: () -> Unit
) {
    val accent = LocalFlowpayAccentTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        OutlinedTextField(
            value = phoneNumber,
            onValueChange = onPhoneChange,
            label = { Text(stringResource(R.string.home_field_mobile_label), color = FlowpayTextLightGray) },
            placeholder = { Text(stringResource(R.string.home_field_mobile_hint), color = FlowpayTextGray) },
            trailingIcon = {
                if (phoneNumber.isNotEmpty()) {
                    IconButton(onClick = { onPhoneChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.home_cd_clear),
                            tint = FlowpayTextLightGray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.weight(1f),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = FlowpayOutlineGray,
                unfocusedBorderColor = FlowpayLightGray,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent
            )
        )
        IconButton(
            onClick = onPickContact,
            modifier = Modifier
                .padding(top = 8.dp)
                .size(48.dp)
                .background(accent.accent.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
        ) {
            Icon(
                imageVector = Icons.Default.PermContactCalendar,
                contentDescription = stringResource(R.string.home_cd_select_contact),
                tint = accent.accent
            )
        }
    }
}

@Composable
private fun AmountInputField(
    amount: String,
    isOverCap: Boolean,
    onAmountChange: (String) -> Unit
) {
    OutlinedTextField(
        value = amount,
        onValueChange = onAmountChange,
        label = { Text(stringResource(R.string.home_field_amount_label), color = FlowpayTextLightGray) },
        placeholder = { Text(stringResource(R.string.home_field_amount_hint), color = FlowpayTextGray) },
        trailingIcon = {
            if (amount.isNotEmpty()) {
                IconButton(onClick = { onAmountChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.home_cd_clear),
                        tint = FlowpayTextLightGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        isError = isOverCap,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = if (isOverCap) FlowpayStatusError else FlowpayOutlineGray,
            unfocusedBorderColor = if (isOverCap) FlowpayStatusError else FlowpayLightGray,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
        )
    )
}

@Composable
private fun QuickAmountsRow(
    selectedAmount: String,
    onSelect: (String) -> Unit
) {
    val accent = LocalFlowpayAccentTheme.current
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(AppConstants.QUICK_PAY_AMOUNTS) { preset ->
            val selected = selectedAmount == preset
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) accent.accent.copy(alpha = 0.25f) else FlowpayMediumGray,
                modifier = Modifier.clickable { onSelect(preset) }
            ) {
                Text(
                    text = stringResource(R.string.amount_rupees, CurrencyFormat.inr(preset)),
                    color = if (selected) accent.accent else FlowpayTextPale,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun AmountHelperText(isOverCap: Boolean) {
    val context = LocalContext.current
    if (isOverCap) {
        Text(
            text = Upi123CallStringBuilder.Reason.AMOUNT_ABOVE_CAP.messageFor(context),
            color = FlowpayStatusError,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
    } else {
        Text(
            text = stringResource(
                R.string.home_cap_helper,
                CurrencyFormat.inr(AppConstants.UPI123PAY_MAX_AMOUNT)
            ),
            color = FlowpayTextLightGray,
            fontSize = 11.sp
        )
    }
}
