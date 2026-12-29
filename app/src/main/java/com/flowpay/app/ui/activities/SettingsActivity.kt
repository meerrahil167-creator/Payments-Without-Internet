// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Flowpay

// SettingsActivity.kt
package com.flowpay.app.ui.activities

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.flowpay.app.BuildConfig
import com.flowpay.app.FlowpayApplication
import com.flowpay.app.R
import com.flowpay.app.SetupActivity
import com.flowpay.app.TestConfigurationActivity
import com.flowpay.app.constants.AppConstants
import com.flowpay.app.data.SettingsRepository
import com.flowpay.app.repository.TransactionRepository
import com.flowpay.app.ui.theme.FlowpayAccentGreenBright
import com.flowpay.app.ui.theme.FlowpayDarkGray
import com.flowpay.app.ui.theme.FlowpayDisabledGray
import com.flowpay.app.ui.theme.FlowpayMediumGray
import com.flowpay.app.ui.theme.FlowpayStatusError
import com.flowpay.app.ui.theme.FlowpaySurfaceDim
import com.flowpay.app.ui.theme.FlowpayTextGray
import com.flowpay.app.ui.theme.FlowpayTextLightGray
import com.flowpay.app.ui.theme.FlowpayTextPale
import com.flowpay.app.ui.theme.LocalFlowpayAccentTheme
import com.flowpay.app.ui.theme.accentThemeFor
import com.flowpay.app.ui.theme.accentThemeOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val USSD_TIMEOUT_OPTIONS = listOf(15, 30, 45, 60)
private val SERVICE_NUMBER_REGEX = Regex("^0?[1-9][0-9]{9,11}$")

class SettingsActivity : ComponentActivity() {

    private var refreshTrigger = mutableIntStateOf(0)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> refreshTrigger.intValue++ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as? FlowpayApplication
        val settingsRepository = app?.settingsRepository ?: SettingsRepository(applicationContext)
        setTheme(R.style.Theme_Flowpay)
        setContent {
            val savedTheme by settingsRepository.settingsFlow.collectAsState()
            CompositionLocalProvider(LocalFlowpayAccentTheme provides accentThemeFor(savedTheme.accentTheme)) {
                FlowpaySettingsTheme {
                    SettingsScreen(
                        onBackPressed = { finish() },
                        settingsRepository = settingsRepository,
                        onRequestPermissions = { permissions ->
                            permissionLauncher.launch(permissions)
                        },
                        refreshTrigger = refreshTrigger
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshTrigger.intValue++
    }
}

@Composable
fun FlowpaySettingsTheme(content: @Composable () -> Unit) {
    val accentTheme = LocalFlowpayAccentTheme.current
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accentTheme.primary,
            secondary = accentTheme.accent,
            background = FlowpaySurfaceDim,
            surface = FlowpayDarkGray,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        content()
    }
}

data class Bank(
    val id: String,
    val name: String
)

data class SettingsState(
    val selectedBank: Bank = banks.first(),
    val ussdTimeout: Int = 30,
    val smsDetectionEnabled: Boolean = true,
    val overlayEnabled: Boolean = true,
    val debugMode: Boolean = false,
    val setupCompleted: Boolean = true,
    val upiServiceNumber: String = AppConstants.DEFAULT_UPI_SERVICE_NUMBER,
    val accentTheme: String = AppConstants.DEFAULT_ACCENT_THEME,
    val permissions: Map<String, Boolean> = emptyMap()
)

val banks = listOf(
    Bank("hdfc", "HDFC Bank"),
    Bank("sbi", "State Bank of India"),
    Bank("icici", "ICICI Bank"),
    Bank("axis", "Axis Bank"),
    Bank("kotak", "Kotak Mahindra Bank"),
    Bank("pnb", "Punjab National Bank"),
    Bank("bob", "Bank of Baroda"),
    Bank("yes", "Yes Bank"),
    Bank("idbi", "IDBI Bank"),
    Bank("canara", "Canara Bank")
)

class SettingsViewModel : androidx.lifecycle.ViewModel() {
    var state by mutableStateOf(SettingsState())
        private set

    fun updateBank(bank: Bank) {
        state = state.copy(selectedBank = bank)
    }

    fun toggleSmsDetection() {
        state = state.copy(smsDetectionEnabled = !state.smsDetectionEnabled)
    }

    fun toggleOverlay() {
        state = state.copy(overlayEnabled = !state.overlayEnabled)
    }

    fun updateUssdTimeout(timeout: Int) {
        state = state.copy(ussdTimeout = timeout)
    }

    fun updateUpiServiceNumber(number: String) {
        state = state.copy(upiServiceNumber = number)
    }

    fun updateAccentTheme(themeId: String) {
        state = state.copy(accentTheme = themeId)
    }

    fun refreshPermissions(context: Context) {
        val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val perms = mapOf(
            "phone" to (
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CALL_PHONE
                ) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_PHONE_STATE
                    ) == PackageManager.PERMISSION_GRANTED
                ),
            "camera" to (
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                ),
            "sms" to (
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECEIVE_SMS
                ) == PackageManager.PERMISSION_GRANTED
                ),
            "contacts" to (
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CONTACTS
                ) == PackageManager.PERMISSION_GRANTED
                ),
            "overlay" to Settings.canDrawOverlays(context),
            "notifications" to notificationsGranted
        )
        state = state.copy(permissions = perms)
    }

    fun loadFromRepository(settingsRepository: SettingsRepository) {
        val saved = settingsRepository.settingsFlow.value
        val bank = banks.find { it.id == saved.bankId } ?: banks.first()
        state = state.copy(
            selectedBank = bank,
            ussdTimeout = saved.ussdTimeout,
            smsDetectionEnabled = saved.smsDetectionEnabled,
            overlayEnabled = saved.overlayEnabled,
            debugMode = saved.debugMode,
            setupCompleted = saved.setupCompleted,
            upiServiceNumber = saved.upiServiceNumber,
            accentTheme = saved.accentTheme
        )
    }
}

@androidx.annotation.StringRes
private fun themeLabelRes(id: String): Int = when (id) {
    "emerald" -> R.string.theme_emerald
    "violet" -> R.string.theme_violet
    "amber" -> R.string.theme_amber
    else -> R.string.theme_blue
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(),
    onBackPressed: () -> Unit,
    settingsRepository: SettingsRepository? = null,
    onRequestPermissions: (Array<String>) -> Unit = {},
    refreshTrigger: MutableIntState = mutableIntStateOf(0)
) {
    val context = LocalContext.current
    val state = viewModel.state

    LaunchedEffect(Unit) {
        settingsRepository?.let { viewModel.loadFromRepository(it) }
        viewModel.refreshPermissions(context)
    }

    val trigger by refreshTrigger
    LaunchedEffect(trigger) {
        viewModel.refreshPermissions(context)
    }

    var primarySimId by remember {
        val prefs = context.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)
        mutableStateOf(prefs.getString("selected_primary_sim", "") ?: "")
    }
    val primarySim = when (primarySimId) {
        "jio" -> "Jio"
        "airtel" -> "Airtel"
        "vodafone" -> "Vodafone"
        "bsnl" -> "BSNL"
        else -> stringResource(R.string.settings_not_set)
    }

    var showBankPicker by remember { mutableStateOf(false) }
    var showSimPicker by remember { mutableStateOf(false) }
    var showServiceNumberDialog by remember { mutableStateOf(false) }
    var showTimeoutPicker by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showClearDataConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FlowpaySurfaceDim)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.settings_title),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.settings_back),
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FlowpaySurfaceDim)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                item { SectionHeader(stringResource(R.string.settings_section_configuration)) }
                item {
                    GroupCard {
                        SettingsRow(
                            icon = Icons.Default.AccountBalance,
                            title = stringResource(R.string.settings_bank),
                            value = state.selectedBank.name,
                            onClick = { showBankPicker = true }
                        )
                        GroupDivider()
                        SettingsRow(
                            icon = Icons.Default.SimCard,
                            title = stringResource(R.string.settings_primary_sim),
                            value = primarySim,
                            onClick = { showSimPicker = true }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
                item { SectionHeader(stringResource(R.string.settings_section_payment)) }
                item {
                    GroupCard {
                        SettingsRow(
                            icon = Icons.Default.Dialpad,
                            title = stringResource(R.string.settings_upi_service_number),
                            value = state.upiServiceNumber,
                            onClick = { showServiceNumberDialog = true }
                        )
                        GroupDivider()
                        SwitchSettingsRow(
                            icon = Icons.Default.Sms,
                            title = stringResource(R.string.settings_sms_detection),
                            subtitle = stringResource(R.string.settings_sms_detection_sub),
                            checked = state.smsDetectionEnabled,
                            onCheckedChange = {
                                viewModel.toggleSmsDetection()
                                settingsRepository?.saveSettings(
                                    settingsRepository.settingsFlow.value.copy(
                                        smsDetectionEnabled = viewModel.state.smsDetectionEnabled
                                    )
                                )
                            }
                        )
                        GroupDivider()
                        SwitchSettingsRow(
                            icon = Icons.Default.Layers,
                            title = stringResource(R.string.settings_overlay),
                            subtitle = stringResource(R.string.settings_overlay_sub),
                            checked = state.overlayEnabled,
                            onCheckedChange = {
                                viewModel.toggleOverlay()
                                settingsRepository?.saveSettings(
                                    settingsRepository.settingsFlow.value.copy(
                                        overlayEnabled = viewModel.state.overlayEnabled
                                    )
                                )
                            }
                        )
                        GroupDivider()
                        SettingsRow(
                            icon = Icons.Default.Timer,
                            title = stringResource(R.string.settings_ussd_timeout),
                            value = stringResource(R.string.settings_ussd_timeout_value, state.ussdTimeout),
                            onClick = { showTimeoutPicker = true }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
                item { SectionHeader(stringResource(R.string.settings_section_appearance)) }
                item {
                    GroupCard {
                        SettingsRow(
                            icon = Icons.Default.Palette,
                            title = stringResource(R.string.settings_accent_theme),
                            value = stringResource(themeLabelRes(state.accentTheme)),
                            onClick = { showThemePicker = true }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
                item { SectionHeader(stringResource(R.string.settings_section_diagnostics)) }
                item {
                    GroupCard {
                        SettingsRow(
                            icon = Icons.Default.NetworkCheck,
                            title = stringResource(R.string.settings_rerun_test),
                            value = stringResource(R.string.settings_rerun_test_value),
                            onClick = {
                                context.startActivity(Intent(context, TestConfigurationActivity::class.java))
                            }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
                item { SectionHeader(stringResource(R.string.settings_section_permissions)) }
                item {
                    GroupCard {
                        PermissionRow(
                            icon = Icons.Default.Phone,
                            title = stringResource(R.string.settings_perm_phone),
                            subtitle = stringResource(R.string.settings_perm_phone_sub),
                            granted = state.permissions["phone"] ?: false,
                            onRequest = {
                                onRequestPermissions(
                                    arrayOf(
                                        Manifest.permission.CALL_PHONE,
                                        Manifest.permission.READ_PHONE_STATE
                                    )
                                )
                            }
                        )
                        GroupDivider()
                        PermissionRow(
                            icon = Icons.Default.CameraAlt,
                            title = stringResource(R.string.settings_perm_camera),
                            subtitle = stringResource(R.string.settings_perm_camera_sub),
                            granted = state.permissions["camera"] ?: false,
                            onRequest = { onRequestPermissions(arrayOf(Manifest.permission.CAMERA)) }
                        )
                        GroupDivider()
                        PermissionRow(
                            icon = Icons.Default.Sms,
                            title = stringResource(R.string.settings_perm_sms),
                            subtitle = stringResource(R.string.settings_perm_sms_sub),
                            granted = state.permissions["sms"] ?: false,
                            onRequest = { onRequestPermissions(arrayOf(Manifest.permission.RECEIVE_SMS)) }
                        )
                        GroupDivider()
                        PermissionRow(
                            icon = Icons.Default.Contacts,
                            title = stringResource(R.string.settings_perm_contacts),
                            subtitle = stringResource(R.string.settings_perm_contacts_sub),
                            granted = state.permissions["contacts"] ?: false,
                            onRequest = { onRequestPermissions(arrayOf(Manifest.permission.READ_CONTACTS)) }
                        )
                        GroupDivider()
                        PermissionRow(
                            icon = Icons.Default.Layers,
                            title = stringResource(R.string.settings_perm_overlay),
                            subtitle = stringResource(R.string.settings_perm_overlay_sub),
                            granted = state.permissions["overlay"] ?: false,
                            onRequest = {
                                val overlayIntent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(overlayIntent)
                            }
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            GroupDivider()
                            PermissionRow(
                                icon = Icons.Default.Notifications,
                                title = stringResource(R.string.settings_perm_notifications),
                                subtitle = stringResource(R.string.settings_perm_notifications_sub),
                                granted = state.permissions["notifications"] ?: false,
                                onRequest = {
                                    onRequestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                                }
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
                item { SectionHeader(stringResource(R.string.settings_section_actions)) }
                item {
                    GroupCard {
                        SettingsRow(
                            icon = Icons.Default.DeleteForever,
                            title = stringResource(R.string.settings_clear_data),
                            value = stringResource(R.string.settings_clear_data_sub),
                            destructive = true,
                            onClick = { showClearDataConfirm = true }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
                item { SectionHeader(stringResource(R.string.settings_section_about)) }
                item {
                    GroupCard {
                        SettingsRow(
                            icon = Icons.Default.Info,
                            title = stringResource(R.string.settings_version),
                            value = BuildConfig.VERSION_NAME
                        )
                        GroupDivider()
                        SettingsRow(
                            icon = Icons.Default.PhoneAndroid,
                            title = stringResource(R.string.settings_android),
                            value = Build.VERSION.RELEASE
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showBankPicker) {
        BankPickerDialog(
            selectedBank = state.selectedBank,
            onBankSelected = { bank ->
                viewModel.updateBank(bank)
                settingsRepository?.saveSettings(
                    settingsRepository.settingsFlow.value.copy(bankId = bank.id)
                )
                context.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit().putString(AppConstants.KEY_SELECTED_BANK, bank.id).apply()
                showBankPicker = false
            },
            onDismiss = { showBankPicker = false }
        )
    }

    if (showSimPicker) {
        SimPickerDialog(
            selectedSimId = primarySimId,
            onSimSelected = { simId ->
                primarySimId = simId
                context.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit().putString("selected_primary_sim", simId).apply()
                showSimPicker = false
            },
            onDismiss = { showSimPicker = false }
        )
    }

    if (showServiceNumberDialog) {
        ServiceNumberDialog(
            currentNumber = state.upiServiceNumber,
            onSave = { number ->
                viewModel.updateUpiServiceNumber(number)
                settingsRepository?.saveSettings(
                    settingsRepository.settingsFlow.value.copy(upiServiceNumber = number)
                )
                showServiceNumberDialog = false
            },
            onDismiss = { showServiceNumberDialog = false }
        )
    }

    if (showTimeoutPicker) {
        TimeoutPickerDialog(
            selectedSeconds = state.ussdTimeout,
            onSelected = { seconds ->
                viewModel.updateUssdTimeout(seconds)
                settingsRepository?.saveSettings(
                    settingsRepository.settingsFlow.value.copy(ussdTimeout = seconds)
                )
                showTimeoutPicker = false
            },
            onDismiss = { showTimeoutPicker = false }
        )
    }

    if (showThemePicker) {
        AccentThemePickerDialog(
            selectedThemeId = state.accentTheme,
            onThemeSelected = { themeId ->
                viewModel.updateAccentTheme(themeId)
                settingsRepository?.saveSettings(
                    settingsRepository.settingsFlow.value.copy(accentTheme = themeId)
                )
                showThemePicker = false
            },
            onDismiss = { showThemePicker = false }
        )
    }

    if (showClearDataConfirm) {
        AlertDialog(
            onDismissRequest = { showClearDataConfirm = false },
            containerColor = FlowpayDarkGray,
            titleContentColor = Color.White,
            textContentColor = FlowpayTextPale,
            title = {
                Text(
                    stringResource(R.string.settings_clear_data_title),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    stringResource(R.string.settings_clear_data_body),
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showClearDataConfirm = false
                    val app = FlowpayApplication.from(context)
                    val relaunch = {
                        settingsRepository?.clearAllData()
                        context.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)
                            .edit().clear().apply()
                        context.startActivity(
                            Intent(context, SetupActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            }
                        )
                    }
                    if (app != null) {
                        app.appScope.launch {
                            runCatching {
                                TransactionRepository.getInstance(context).deleteAllTransactions()
                            }
                            withContext(Dispatchers.Main) { relaunch() }
                        }
                    } else {
                        relaunch()
                    }
                }) {
                    Text(
                        stringResource(R.string.action_clear),
                        color = FlowpayStatusError,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = FlowpayTextLightGray)
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = FlowpayTextGray,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun GroupCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = FlowpayDarkGray
    ) {
        Column(content = content)
    }
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(
        color = FlowpayMediumGray,
        thickness = 0.5.dp,
        modifier = Modifier.padding(start = 56.dp)
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    value: String,
    destructive: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val accent = LocalFlowpayAccentTheme.current
    val iconColor = if (destructive) FlowpayStatusError else accent.primary
    val iconBg = if (destructive) FlowpayStatusError.copy(alpha = 0.12f) else accent.primary.copy(alpha = 0.12f)
    val titleColor = if (destructive) FlowpayStatusError else Color.White

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = titleColor,
            modifier = Modifier.weight(1f)
        )

        if (onClick != null) {
            Text(
                text = value,
                fontSize = 14.sp,
                color = FlowpayTextLightGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 160.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = FlowpayDisabledGray,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Text(
                text = value,
                fontSize = 14.sp,
                color = FlowpayTextLightGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SwitchSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val accent = LocalFlowpayAccentTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(accent.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = FlowpayTextLightGray
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent.primary
            )
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    val accent = LocalFlowpayAccentTheme.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(accent.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent.primary,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = FlowpayTextLightGray
            )
        }

        if (granted) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = FlowpayAccentGreenBright.copy(alpha = 0.12f)
            ) {
                Text(
                    text = stringResource(R.string.settings_perm_granted),
                    color = FlowpayAccentGreenBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.primary.copy(alpha = 0.12f),
                modifier = Modifier.clickable(onClick = onRequest)
            ) {
                Text(
                    text = stringResource(R.string.settings_perm_grant),
                    color = accent.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ServiceNumberDialog(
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.length <= 12 && it.all(Char::isDigit)) input = it },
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
                    onClick = { input = AppConstants.DEFAULT_UPI_SERVICE_NUMBER },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_reset_default),
                        color = accent.primary,
                        fontSize = 13.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(input.filter(Char::isDigit)) },
                enabled = isValid
            ) {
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
private fun TimeoutPickerDialog(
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
                    val selected = seconds == selectedSeconds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelected(seconds) }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_ussd_timeout_value, seconds),
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) accent.primary else Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.settings_cd_selected),
                                tint = accent.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (index < USSD_TIMEOUT_OPTIONS.lastIndex) {
                        HorizontalDivider(
                            color = FlowpayMediumGray,
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(stringResource(R.string.action_cancel), color = FlowpayTextLightGray)
                }
            }
        }
    }
}

@Composable
private fun AccentThemePickerDialog(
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
                    val selected = option.id == selectedThemeId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onThemeSelected(option.id) }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(option.primary)
                                .then(
                                    if (selected) {
                                        Modifier.border(2.dp, Color.White, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = stringResource(themeLabelRes(option.id)),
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
                    if (index < accentThemeOptions.lastIndex) {
                        HorizontalDivider(
                            color = FlowpayMediumGray,
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(stringResource(R.string.action_cancel), color = FlowpayTextLightGray)
                }
            }
        }
    }
}

@Composable
private fun BankPickerDialog(
    selectedBank: Bank,
    onBankSelected: (Bank) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalFlowpayAccentTheme.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = FlowpayDarkGray
        ) {
            Column(modifier = Modifier.padding(vertical = 20.dp)) {
                Text(
                    text = stringResource(R.string.settings_select_bank),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )

                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(banks) { bank ->
                        val isSelected = bank.id == selectedBank.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onBankSelected(bank) }
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = bank.name,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) accent.primary else Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.settings_cd_selected),
                                    tint = accent.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (bank != banks.last()) {
                            HorizontalDivider(
                                color = FlowpayMediumGray,
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(stringResource(R.string.action_cancel), color = FlowpayTextLightGray)
                }
            }
        }
    }
}

@Composable
private fun SimPickerDialog(
    selectedSimId: String,
    onSimSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalFlowpayAccentTheme.current
    val sims = listOf(
        "jio" to "Jio",
        "airtel" to "Airtel",
        "vodafone" to "Vodafone",
        "bsnl" to "BSNL"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = FlowpayDarkGray
        ) {
            Column(modifier = Modifier.padding(vertical = 20.dp)) {
                Text(
                    text = stringResource(R.string.settings_select_sim),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )

                sims.forEachIndexed { index, (id, name) ->
                    val isSelected = id == selectedSimId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSimSelected(id) }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = name,
                            fontSize = 15.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) accent.primary else Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.settings_cd_selected),
                                tint = accent.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (index < sims.lastIndex) {
                        HorizontalDivider(
                            color = FlowpayMediumGray,
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(stringResource(R.string.action_cancel), color = FlowpayTextLightGray)
                }
            }
        }
    }
}
