package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ShopRoundingMode
import com.example.pdf.SuvarnaPdfGenerator
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LavenderSurface
import com.example.ui.theme.SoftLilac
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.components.EditorialButton
import com.example.ui.components.EditorialButtonStyle
import com.example.ui.components.EditorialCard
import com.example.ui.components.EditorialIconButton
import com.example.ui.components.EditorialInputField
import com.example.ui.components.EditorialSelectableChip
import com.example.ui.components.ProgressiveDisclosureSection
import com.example.ui.components.SoftLuxuryTopBar
import com.example.ui.theme.ChampagneGoldText
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.PureSurface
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
        defaultSilverRate: String,
        weightPrecision: Int,
        currencyPrecision: Int,
        roundingMode: ShopRoundingMode,
    ) -> Unit,
    onUpdateLogo: (String) -> Unit,
    onBuildBackupJson: () -> String,
    onLoadDemoWorkspace: () -> Unit,
    onSignOut: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile = uiState.profile

    var shopName by remember(profile.shopName) { mutableStateOf(profile.shopName) }
    var ownerName by remember(profile.ownerName) { mutableStateOf(profile.ownerName) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var address by remember(profile.address) { mutableStateOf(profile.address) }
    var defaultGoldRate by remember(profile.defaultGoldRate) { mutableStateOf(profile.defaultGoldRate) }
    var defaultSilverRate by remember(profile.defaultSilverRate) { mutableStateOf(profile.defaultSilverRate) }
    var weightPrecision by remember(profile.weightPrecision) { mutableIntStateOf(profile.weightPrecision.toInt().coerceIn(2, 4)) }
    var currencyPrecision by remember(profile.currencyPrecision) { mutableIntStateOf(profile.currencyPrecision.toInt().coerceIn(0, 2)) }
    var roundingMode by remember(profile.roundingMode) { mutableStateOf(ShopRoundingMode.fromRaw(profile.roundingMode)) }
    var showPrecisionSettings by remember { mutableStateOf(false) }
    var logoRefreshKey by remember { mutableIntStateOf(0) }

    val logoBitmap = remember(profile.logoUri, logoRefreshKey) {
        SuvarnaPdfGenerator.loadShopLogoBitmap(context, profile.logoUri)
    }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    SuvarnaPdfGenerator.saveShopLogoToInternalStorage(context, uri)
                }
                if (saved != null) {
                    logoRefreshKey++
                    onUpdateLogo(saved)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            SoftLuxuryTopBar(
                title = "Atelier Settings",
                subtitle = userEmail.ifBlank { "Authenticated Cloud Account" },
                onBack = onBack,
                backTestTag = "settings_back",
            )
        }

        // Shop Logo Branding for PDF Bills & Statements
        item {
            EditorialCard(
                containerColor = LavenderSurface,
                borderColor = SoftLilac,
                contentPadding = PaddingValues(18.dp),
            ) {
                Text("Shop Logo for PDF Bills", style = MaterialTheme.typography.titleMedium, color = LavenderInk)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Appears automatically on all printed customer invoices, karigar statements, and repair claim slips.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PureSurface)
                            .border(1.dp, ChampagneGold.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (logoBitmap != null) {
                            Image(
                                bitmap = logoBitmap.asImageBitmap(),
                                contentDescription = "Uploaded shop logo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp),
                                contentScale = ContentScale.Fit,
                            )
                        } else {
                            Text(
                                text = shopName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S",
                                style = MaterialTheme.typography.headlineMedium,
                                color = ChampagneGoldText,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        EditorialButton(
                            text = if (logoBitmap == null) "Upload Shop Logo" else "Change Logo",
                            icon = Icons.Outlined.AddPhotoAlternate,
                            style = EditorialButtonStyle.LAVENDER_PRIMARY,
                            onClick = {
                                logoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_upload_logo_btn"),
                        )
                        if (logoBitmap != null) {
                            EditorialButton(
                                text = "Remove Logo",
                                icon = Icons.Outlined.DeleteOutline,
                                style = EditorialButtonStyle.OUTLINED_SECONDARY,
                                onClick = {
                                    SuvarnaPdfGenerator.deleteShopLogo(context)
                                    logoRefreshKey++
                                    onUpdateLogo("")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_remove_logo_btn"),
                            )
                        }
                    }
                }
            }
        }

        // Shop Identity & Gold Rate
        item {
            EditorialCard(containerColor = PureSurface, contentPadding = PaddingValues(18.dp)) {
                Text("Shop Profile & Daily Metal Rates", style = MaterialTheme.typography.titleMedium, color = ChampagneGoldText)
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialInputField(
                        value = defaultGoldRate,
                        onValueChange = { defaultGoldRate = sanitizeDecimalInput(it) },
                        label = "24K Gold Rate",
                        prefix = "₹",
                        unitSuffix = "/g",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                    EditorialInputField(
                        value = defaultSilverRate,
                        onValueChange = { defaultSilverRate = sanitizeDecimalInput(it) },
                        label = "999 Silver Rate",
                        prefix = "₹",
                        unitSuffix = "/g",
                        isNumeric = true,
                        modifier = Modifier.weight(1f).testTag("settings_silver_rate_input"),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                EditorialInputField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = "Jewellery Shop Name",
                )
                Spacer(modifier = Modifier.height(12.dp))
                EditorialInputField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = "Owner Name",
                )
                Spacer(modifier = Modifier.height(12.dp))
                EditorialInputField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = "Shop Phone",
                )
                Spacer(modifier = Modifier.height(12.dp))
                EditorialInputField(
                    value = address,
                    onValueChange = { address = it },
                    label = "Showroom Address",
                    singleLine = false,
                )

                Spacer(modifier = Modifier.height(16.dp))
                ProgressiveDisclosureSection(
                    expanded = showPrecisionSettings,
                    onToggle = { showPrecisionSettings = !showPrecisionSettings },
                    collapsedLabel = "Calculation precision & rounding (${weightPrecision}g · ${roundingMode.label})",
                    expandedLabel = "Hide precision & rounding settings",
                ) {
                    Text(
                        text = "Internal calculations never round early. These settings govern display precision and final shop rounding.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Text("Weight Display Decimals", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 4).forEach { dec ->
                            EditorialSelectableChip(
                                label = "$dec decimals",
                                selected = weightPrecision == dec,
                                onClick = { weightPrecision = dec },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Text("Currency Display Decimals", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Whole ₹", 2 to "Paise (.00)").forEach { (dec, label) ->
                            EditorialSelectableChip(
                                label = label,
                                selected = currencyPrecision == dec,
                                onClick = { currencyPrecision = dec },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Text("Rounding Mode", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ShopRoundingMode.entries.forEach { mode ->
                            EditorialSelectableChip(
                                label = mode.label,
                                selected = mode == roundingMode,
                                goldTone = true,
                                onClick = { roundingMode = mode },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                EditorialButton(
                    text = "Save Settings",
                    icon = Icons.Outlined.Save,
                    style = EditorialButtonStyle.LAVENDER_PRIMARY,
                    onClick = {
                        onSaveProfile(
                            shopName,
                            ownerName,
                            phone,
                            address,
                            defaultGoldRate,
                            defaultSilverRate,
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
            EditorialCard(containerColor = PureSurface, contentPadding = PaddingValues(18.dp)) {
                Text("Data Backup & Sample Workspace", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(14.dp))
                EditorialButton(
                    text = "Export Complete JSON Backup",
                    icon = Icons.Outlined.CloudDownload,
                    style = EditorialButtonStyle.OUTLINED_SECONDARY,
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
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Production books start completely empty. If you want to explore workflows with labeled sample records, you may optionally populate demo entries below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
                Spacer(modifier = Modifier.height(10.dp))
                EditorialButton(
                    text = "Load Labeled Demo Sample Data",
                    icon = Icons.Outlined.Science,
                    style = EditorialButtonStyle.OUTLINED_SECONDARY,
                    onClick = onLoadDemoWorkspace,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_load_demo_btn"),
                )
            }
        }

        // Account Sign Out
        item {
            EditorialButton(
                text = stringResource(R.string.sign_out),
                icon = Icons.AutoMirrored.Outlined.Logout,
                style = EditorialButtonStyle.OUTLINED_SECONDARY,
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_sign_out_btn"),
            )
        }
    }
}
