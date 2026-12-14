package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ShopRoundingMode
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassInputField
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintHighlight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.SuvarnaUiState

@Composable
fun SettingsScreen(
    uiState: SuvarnaUiState,
    userEmail: String,
    onBack: () -> Unit,
    onSaveProfile: (
        shopName: String,
        ownerName: String,
        phone: String,
        address: String,
        defaultGoldRate: String,
        weightPrecision: Int,
        currencyPrecision: Int,
        roundingMode: ShopRoundingMode,
    ) -> Unit,
    onBuildBackupJson: () -> String,
    onLoadDemoWorkspace: () -> Unit,
    onSignOut: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val profile = uiState.profile

    var shopName by remember(profile.shopName) { mutableStateOf(profile.shopName) }
    var ownerName by remember(profile.ownerName) { mutableStateOf(profile.ownerName) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var address by remember(profile.address) { mutableStateOf(profile.address) }
    var defaultGoldRate by remember(profile.defaultGoldRate) { mutableStateOf(profile.defaultGoldRate) }
    var weightPrecision by remember(profile.weightPrecision) { mutableIntStateOf(profile.weightPrecision.toInt().coerceIn(2, 4)) }
    var currencyPrecision by remember(profile.currencyPrecision) { mutableIntStateOf(profile.currencyPrecision.toInt().coerceIn(0, 2)) }
    var roundingMode by remember(profile.roundingMode) { mutableStateOf(ShopRoundingMode.fromRaw(profile.roundingMode)) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back"),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Shop Settings", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text(userEmail.ifBlank { "Authenticated Cloud Account" }, style = MaterialTheme.typography.bodySmall, color = MintHighlight)
                }
            }
        }

        // Shop Identity & Gold Rate
        item {
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Text("Shop Profile & Gold Rate", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                Spacer(modifier = Modifier.height(12.dp))
                GlassInputField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = "Jewellery Shop Name",
                )
                Spacer(modifier = Modifier.height(10.dp))
                GlassInputField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = "Owner Name",
                )
                Spacer(modifier = Modifier.height(10.dp))
                GlassInputField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = "Shop Phone",
                )
                Spacer(modifier = Modifier.height(10.dp))
                GlassInputField(
                    value = address,
                    onValueChange = { address = it },
                    label = "Showroom Address",
                    singleLine = false,
                )
                Spacer(modifier = Modifier.height(10.dp))
                GlassInputField(
                    value = defaultGoldRate,
                    onValueChange = { defaultGoldRate = sanitizeDecimalInput(it) },
                    label = "Default 24K Gold Rate",
                    prefix = "₹",
                    unitSuffix = "/g",
                    isNumeric = true,
                )
            }
        }

        // Precision & Shop-Specific Rounding
        item {
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Text("Calculation Precision & Rounding", style = MaterialTheme.typography.titleMedium, color = MintHighlight)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Internal calculations never round early. These settings control display precision and final shop rounding.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text("Weight Display Decimals", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { dec ->
                        val active = weightPrecision == dec
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) EmeraldAccent.copy(alpha = 0.25f) else GlassSecondary)
                                .border(1.dp, if (active) EmeraldAccent else GlassBorder.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                .clickable { weightPrecision = dec }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("$dec decimals", style = MaterialTheme.typography.labelSmall, color = if (active) MintHighlight else TextSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Currency Display Decimals", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Whole ₹", 2 to "Paise (.00)").forEach { (dec, label) ->
                        val active = currencyPrecision == dec
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) EmeraldAccent.copy(alpha = 0.25f) else GlassSecondary)
                                .border(1.dp, if (active) EmeraldAccent else GlassBorder.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                .clickable { currencyPrecision = dec }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) MintHighlight else TextSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Rounding Mode", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShopRoundingMode.entries.forEach { mode ->
                        val active = mode == roundingMode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) GoldAccent.copy(alpha = 0.22f) else GlassSecondary)
                                .border(1.dp, if (active) GoldAccent else GlassBorder.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                .clickable { roundingMode = mode }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(mode.label, style = MaterialTheme.typography.labelSmall, color = if (active) GoldAccent else TextSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                GlassButton(
                    text = "Save Settings",
                    icon = Icons.Outlined.Save,
                    onClick = {
                        onSaveProfile(
                            shopName,
                            ownerName,
                            phone,
                            address,
                            defaultGoldRate,
                            weightPrecision,
                            currencyPrecision,
                            roundingMode,
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_save_btn"),
                )
            }
        }

        // Export & Backup + Explicit Demo Mode
        item {
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Text("Data Backup & Demo Environment", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(12.dp))
                GlassButton(
                    text = "Export Complete JSON Backup",
                    icon = Icons.Outlined.CloudDownload,
                    primary = false,
                    onClick = {
                        val json = onBuildBackupJson()
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "Suvarna Cloud Ledger Backup")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Export Suvarna Backup"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_export_backup_btn"),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Production books start completely empty. If you want to explore workflows with labeled sample records, you may optionally populate demo entries below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
                Spacer(modifier = Modifier.height(8.dp))
                GlassButton(
                    text = "Load Labeled Demo Sample Data",
                    icon = Icons.Outlined.Science,
                    primary = false,
                    onClick = onLoadDemoWorkspace,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_load_demo_btn"),
                )
            }
        }

        // Account Sign Out
        item {
            GlassButton(
                text = stringResource(R.string.sign_out),
                icon = Icons.AutoMirrored.Outlined.Logout,
                primary = false,
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_sign_out_btn"),
            )
        }
    }
}
