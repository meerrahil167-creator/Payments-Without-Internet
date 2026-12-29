// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Flowpay

package com.flowpay.app.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.flowpay.app.R
import com.flowpay.app.constants.AppConstants
import com.flowpay.app.ui.theme.FlowpayAccentTheme
import com.flowpay.app.ui.theme.FlowpayDarkGray
import com.flowpay.app.ui.theme.FlowpayMediumGray
import com.flowpay.app.ui.theme.FlowpayStatusError
import com.flowpay.app.ui.theme.FlowpayTextGray
import com.flowpay.app.ui.theme.FlowpayTextLightGray
import com.flowpay.app.ui.theme.LocalFlowpayAccentTheme
import com.flowpay.app.ui.theme.accentThemeOptions

private const val TIMEOUT_SHORT = 15
private const val TIMEOUT_DEFAULT = 30
private const val TIMEOUT_LONG = 45
private const val TIMEOUT_MAX = 60
private const val SERVICE_NUMBER_MAX_LEN = 12
private val USSD_TIMEOUT_OPTIONS = listOf(TIMEOUT_SHORT, TIMEOUT_DEFAULT, TIMEOUT_LONG, TIMEOUT_MAX)
private val SERVICE_NUMBER_REGEX = Regex("^0?[1-9][0-9]{9,11}$")

@androidx.annotation.StringRes
fun accentThemeLabelRes(id: String): Int = when (id) {
    "emerald" -> R.string.theme_emerald
    "violet" -> R.string.theme_violet
    "amber" -> R.string.theme_amber
    else -> R.string.theme_blue
}

@Composable
fun ServiceNumberDialog(
    currentNumber: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalFlowpayAccentTheme.current
    var input by remember { mutableStateOf(currentNumber) }
    val isValid = SERVICE_NUMBER_REGEX.matches(input.filter(Char::isDigit))

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FlowpayDarkGray,
        title = {
            Text(
                text = stringResource(R.string.settings_upi_service_number_dialog),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        },
        text = {
            ServiceNumberDialogBody(
                input = input,
                isValid = isValid,
                onInputChange = { input = it }
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(input.filter(Char::isDigit)) }, enabled = isValid) {
                Text(
                    text = stringResource(R.string.action_save),
                    color = if (isValid) accent.primary else FlowpayTextGray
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

@Composable
private fun ServiceNumberDialogBody(
    input: String,
    isValid: Boolean,
    onInputChange: (String) -> Unit
) {
    val accent = LocalFlowpayAccentTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = input,
            onValueChange = { if (it.length <= SERVICE_NUMBER_MAX_LEN && it.all(Char::isDigit)) onInputChange(it) },
            placeholder = {
                Text(
                    text = stringResource(
                        R.string.settings_upi_service_number_hint,
                        AppConstants.DEFAULT_UPI_SERVICE_NUMBER
                    ),
                    color = FlowpayTextGray,
                    fontSize = 13.sp
                )
            },
            isError = input.isNotEmpty() && !isValid,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        if (input.isNotEmpty() && !isValid) {
            Text(
                text = stringResource(R.string.settings_upi_service_number_error),
                color = FlowpayStatusError,
                fontSize = 12.sp
            )
        }
        TextButton(
            onClick = { onInputChange(AppConstants.DEFAULT_UPI_SERVICE_NUMBER) },
            contentPadding = PaddingValues(0.dp)
        ) {
            Text(stringResource(R.string.action_reset_default), color = accent.primary, fontSize = 13.sp)
        }
    }
}

@Composable
fun TimeoutPickerDialog(
    selectedSeconds: Int,
    onSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalFlowpayAccentTheme.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = FlowpayDarkGray) {
            Column(modifier = Modifier.padding(vertical = 20.dp)) {
                Text(
                    text = stringResource(R.string.settings_ussd_timeout_dialog),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                USSD_TIMEOUT_OPTIONS.forEachIndexed { index, seconds ->
                    OptionRow(
                        label = stringResource(R.string.settings_ussd_timeout_value, seconds),
                        selected = seconds == selectedSeconds,
                        accentColor = accent.primary,
                        showDivider = index < USSD_TIMEOUT_OPTIONS.lastIndex,
                        onClick = { onSelected(seconds) }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End).padding(horizontal = 12.dp)) {
                    Text(stringResource(R.string.action_cancel), color = FlowpayTextLightGray)
                }
            }
        }
    }
}

@Composable
fun AccentThemePickerDialog(
    selectedThemeId: String,
    onThemeSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = FlowpayDarkGray) {
            Column(modifier = Modifier.padding(vertical = 20.dp)) {
                Text(
                    text = stringResource(R.string.settings_accent_theme_dialog),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                accentThemeOptions.forEachIndexed { index, option ->
                    ThemeOptionRow(
                        option = option,
                        selected = option.id == selectedThemeId,
                        showDivider = index < accentThemeOptions.lastIndex,
                        onClick = { onThemeSelected(option.id) }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End).padding(horizontal = 12.dp)) {
                    Text(stringResource(R.string.action_cancel), color = FlowpayTextLightGray)
                }
            }
        }
    }
}

@Composable
private fun OptionRow(
    label: String,
    selected: Boolean,
    accentColor: Color,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) accentColor else Color.White,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = stringResource(R.string.settings_cd_selected),
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
    if (showDivider) {
        HorizontalDivider(
            color = FlowpayMediumGray,
            thickness = 0.5.dp,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }
}

@Composable
private fun ThemeOptionRow(
    option: FlowpayAccentTheme,
    selected: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(option.primary)
                .then(if (selected) Modifier.border(2.dp, Color.White, CircleShape) else Modifier)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = stringResource(accentThemeLabelRes(option.id)),
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) option.primary else Color.White,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = stringResource(R.string.settings_cd_selected),
                tint = option.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
    if (showDivider) {
        HorizontalDivider(
            color = FlowpayMediumGray,
            thickness = 0.5.dp,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }
}
