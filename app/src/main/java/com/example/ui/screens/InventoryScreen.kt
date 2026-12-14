package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.InventoryItem
import com.example.data.InventoryStatus
import com.example.data.JEWELLERY_CATEGORIES
import com.example.data.PURITY_PRESETS
import com.example.domain.DisplayPrecisionConfig
import com.example.domain.GoldCalculatorEngine
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.toSafeBigDecimal
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.GlassBottomSheet
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassInputField
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintHighlight
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.SuvarnaUiState
import java.math.BigDecimal

@Composable
fun InventoryScreen(
    uiState: SuvarnaUiState,
    openAddSheetTrigger: Boolean = false,
    onConsumeAddTrigger: () -> Unit = {},
    onAddInventoryItem: (
        itemCode: String,
        name: String,
        category: String,
        imageUri: String,
        grossWeight: String,
        netWeight: String,
        purity: String,
        making: String,
        cost: String,
        status: InventoryStatus,
        ref: String,
        onDone: () -> Unit,
    ) -> Unit,
    onUpdateStatus: (String, InventoryStatus) -> Unit,
) {
    val cfg = uiState.displayConfig
    var isGridView by rememberSaveable { mutableStateOf(true) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedStatusFilter by rememberSaveable { mutableStateOf("ALL") }
    var showAddSheet by remember { mutableStateOf(false) }
    var inspectingItem by remember { mutableStateOf<InventoryItem?>(null) }

    LaunchedEffect(openAddSheetTrigger) {
        if (openAddSheetTrigger) {
            showAddSheet = true
            onConsumeAddTrigger()
        }
    }

    val statusFilters = listOf("ALL" to "All") + InventoryStatus.entries.map { it.name to it.label }

    val filteredItems = remember(uiState.inventory, searchQuery, selectedStatusFilter) {
        val q = searchQuery.trim().lowercase()
        uiState.inventory.filter { item ->
            val matchesStatus = selectedStatusFilter == "ALL" || item.status == selectedStatusFilter
            val matchesQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.itemCode.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.makerOrSupplierRef.lowercase().contains(q)
            matchesStatus && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Jewellery Inventory",
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${uiState.inventory.size} tracked items · Fine stock ${formatGrams(uiState.overview.goldAvailableGrams, cfg)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = GoldAccent,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassIconButton(
                        icon = if (isGridView) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                        contentDescription = if (isGridView) "Switch to list view" else "Switch to grid view",
                        onClick = { isGridView = !isGridView },
                        modifier = Modifier.testTag("inventory_toggle_view"),
                    )
                    GlassIconButton(
                        icon = Icons.Outlined.Add,
                        contentDescription = "Add jewellery item",
                        onClick = { showAddSheet = true },
                        modifier = Modifier.testTag("inventory_add_button"),
                    )
                }
            }
        }

        item {
            GlassInputField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "Search Inventory",
                placeholder = "Item code, ornament name, category, maker…",
                leadingIcon = Icons.Outlined.Search,
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                statusFilters.forEach { (key, label) ->
                    val active = key == selectedStatusFilter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) EmeraldAccent.copy(alpha = 0.25f) else GlassSecondary)
                            .border(
                                1.dp,
                                if (active) EmeraldAccent.copy(alpha = 0.65f) else GlassBorder.copy(alpha = 0.16f),
                                RoundedCornerShape(12.dp),
                            )
                            .clickable { selectedStatusFilter = key }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) MintHighlight else TextSecondary,
                        )
                    }
                }
            }
        }

        if (filteredItems.isEmpty()) {
            item {
                EmptyGlassState(
                    icon = Icons.Outlined.Diamond,
                    title = "No jewellery items in this view",
                    message = "Add finished maker pieces, purchased stock, old gold, or repair items with gross/net weight, purity, and photo.",
                    actionLabel = "Add Jewellery Item",
                    onAction = { showAddSheet = true },
                )
            }
        } else if (isGridView) {
            items(filteredItems.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { item ->
                        InventoryGridCard(
                            item = item,
                            cfg = cfg,
                            onClick = { inspectingItem = item },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(filteredItems, key = { it.id.ifBlank { it.itemCode } }) { item ->
                InventoryListCard(
                    item = item,
                    cfg = cfg,
                    onClick = { inspectingItem = item },
                )
            }
        }
    }

    if (showAddSheet) {
        AddInventorySheet(
            makers = uiState.makers.map { it.name },
            onDismiss = { showAddSheet = false },
            onSave = { code, name, cat, imgUri, gross, net, touch, making, cost, status, ref ->
                onAddInventoryItem(code, name, cat, imgUri, gross, net, touch, making, cost, status, ref) {
                    showAddSheet = false
                }
            },
        )
    }

    inspectingItem?.let { item ->
        InventoryDetailDialog(
            item = item,
            cfg = cfg,
            onDismiss = { inspectingItem = null },
            onStatusChange = { newStatus ->
                onUpdateStatus(item.id, newStatus)
                inspectingItem = null
            },
        )
    }
}

@Composable
private fun InventoryPhoto(
    imageUri: String,
    modifier: Modifier = Modifier,
) {
    if (imageUri.isNotBlank()) {
        AsyncImage(
            model = imageUri,
            contentDescription = stringResource(R.string.cd_inventory_photo),
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.img_jewellery_showcase_1797241045467),
            contentDescription = stringResource(R.string.cd_inventory_photo),
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}

@Composable
private fun InventoryGridCard(
    item: InventoryItem,
    cfg: DisplayPrecisionConfig,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(0.dp),
        onClick = onClick,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.15f)
        ) {
            InventoryPhoto(
                imageUri = item.imageUri,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xCC071A14))
                        )
                    )
            )
            StatusBadge(
                label = InventoryStatus.fromRaw(item.status).label,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
            )
            Text(
                text = item.itemCode,
                style = MaterialTheme.typography.labelSmall,
                color = GoldAccent,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
            )
        }
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${item.category} · ${item.purityTouch}%",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatGrams(item.netWeightGrams.toSafeBigDecimal(), cfg),
                    style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = GoldAccent,
                )
                Text(
                    text = "Fine ${formatGrams(item.fineGoldGrams.toSafeBigDecimal(), cfg)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MintHighlight,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun InventoryListCard(
    item: InventoryItem,
    cfg: DisplayPrecisionConfig,
    onClick: () -> Unit,
) {
    GlassCard(
        onClick = onClick,
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InventoryPhoto(
                imageUri = item.imageUri,
                modifier = Modifier
                    .size(66.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp)),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    StatusBadge(label = InventoryStatus.fromRaw(item.status).label)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.itemCode} · ${item.category} · ${item.purityTouch}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Gross ${formatGrams(item.grossWeightGrams.toSafeBigDecimal(), cfg)} · Net ${formatGrams(item.netWeightGrams.toSafeBigDecimal(), cfg)} · Fine ${formatGrams(item.fineGoldGrams.toSafeBigDecimal(), cfg)}",
                    style = NumericSmallStyle,
                    color = GoldAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun InventoryDetailDialog(
    item: InventoryItem,
    cfg: DisplayPrecisionConfig,
    onDismiss: () -> Unit,
    onStatusChange: (InventoryStatus) -> Unit,
) {
    GlassDialog(
        onDismissRequest = onDismiss,
        title = item.name,
        subtitle = "${item.itemCode} · ${item.category}",
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            InventoryPhoto(
                imageUri = item.imageUri,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(16.dp)),
            )
            DetailLine("Gross Weight", formatGrams(item.grossWeightGrams.toSafeBigDecimal(), cfg))
            DetailLine("Net Weight", formatGrams(item.netWeightGrams.toSafeBigDecimal(), cfg))
            DetailLine("Purity / Touch", "${item.purityTouch}%")
            DetailLine("Fine Gold Weight", formatGrams(item.fineGoldGrams.toSafeBigDecimal(), cfg), GoldAccent)
            DetailLine("Making Charges", formatInr(item.makingChargesInr.toSafeBigDecimal(), cfg))
            DetailLine("Purchase Cost", formatInr(item.purchaseCostInr.toSafeBigDecimal(), cfg))
            if (item.makerOrSupplierRef.isNotBlank()) {
                DetailLine("Maker / Supplier", item.makerOrSupplierRef)
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text("Update Status", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                InventoryStatus.entries.forEach { st ->
                    val current = st.name == item.status
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (current) EmeraldAccent.copy(alpha = 0.25f) else GlassSecondary)
                            .border(1.dp, if (current) EmeraldAccent else GlassBorder.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                            .clickable { onStatusChange(st) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(st.label, style = MaterialTheme.typography.labelSmall, color = if (current) MintHighlight else TextSecondary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            GlassButton(
                text = "Close",
                primary = false,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String, valueColor: Color = TextPrimary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold), color = valueColor)
    }
}

@Composable
private fun AddInventorySheet(
    makers: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, String, InventoryStatus, String) -> Unit,
) {
    var itemCode by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(JEWELLERY_CATEGORIES.first()) }
    var imageUri by remember { mutableStateOf("") }
    var grossWeight by remember { mutableStateOf("") }
    var netWeight by remember { mutableStateOf("") }
    var purity by remember { mutableStateOf("91.60") }
    var making by remember { mutableStateOf("0") }
    var cost by remember { mutableStateOf("0") }
    var status by remember { mutableStateOf(InventoryStatus.AVAILABLE) }
    var makerRef by remember { mutableStateOf(makers.firstOrNull() ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker (Play Policy compliant!)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) imageUri = uri.toString()
    }

    val finePreview = remember(netWeight, grossWeight, purity) {
        val nw = netWeight.toSafeBigDecimal().let { if (it <= BigDecimal.ZERO) grossWeight.toSafeBigDecimal() else it }
        GoldCalculatorEngine.calculateFineGold(nw, purity.toSafeBigDecimal(BigDecimal("91.60")))
    }

    GlassBottomSheet(
        onDismissRequest = onDismiss,
        title = "Add Jewellery to Inventory",
        subtitle = "Auto-computes fine gold weight with exact decimal math",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Photo Picker Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassSecondary)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                    .clickable {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddPhotoAlternate,
                    contentDescription = null,
                    tint = MintHighlight,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (imageUri.isBlank()) "Attach Jewellery Photograph (Optional)" else "Photo selected · Tap to change",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (imageUri.isBlank()) TextSecondary else MintHighlight,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassInputField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = "Item Name *",
                    placeholder = "22K Temple Haar",
                    errorText = error,
                    modifier = Modifier.weight(1.4f),
                )
                GlassInputField(
                    value = itemCode,
                    onValueChange = { itemCode = it },
                    label = "Item ID",
                    placeholder = "Auto",
                    modifier = Modifier.weight(0.8f),
                )
            }

            Text("Category", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                JEWELLERY_CATEGORIES.forEach { cat ->
                    val active = cat == category
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) EmeraldAccent.copy(alpha = 0.25f) else GlassSecondary)
                            .border(1.dp, if (active) EmeraldAccent else GlassBorder.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                            .clickable { category = cat }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(cat, style = MaterialTheme.typography.labelSmall, color = if (active) MintHighlight else TextSecondary)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassInputField(
                    value = grossWeight,
                    onValueChange = { grossWeight = sanitizeDecimalInput(it) },
                    label = "Gross Weight *",
                    unitSuffix = "g",
                    isNumeric = true,
                    modifier = Modifier.weight(1f),
                )
                GlassInputField(
                    value = netWeight,
                    onValueChange = { netWeight = sanitizeDecimalInput(it) },
                    label = "Net Weight",
                    unitSuffix = "g",
                    isNumeric = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassInputField(
                    value = purity,
                    onValueChange = { purity = sanitizeDecimalInput(it) },
                    label = "Purity / Touch",
                    unitSuffix = "%",
                    isNumeric = true,
                    modifier = Modifier.weight(1f),
                )
                GlassCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Text("Fine Gold", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(formatGrams(finePreview), style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold), color = GoldAccent)
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PURITY_PRESETS.forEach { (lbl, valStr) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (purity == valStr) GoldAccent.copy(alpha = 0.22f) else GlassSecondary)
                            .clickable { purity = valStr }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(lbl, style = MaterialTheme.typography.labelSmall, color = if (purity == valStr) GoldAccent else TextSecondary)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassInputField(
                    value = making,
                    onValueChange = { making = sanitizeDecimalInput(it) },
                    label = "Making Charges",
                    prefix = "₹",
                    isNumeric = true,
                    modifier = Modifier.weight(1f),
                )
                GlassInputField(
                    value = cost,
                    onValueChange = { cost = sanitizeDecimalInput(it) },
                    label = "Purchase Cost",
                    prefix = "₹",
                    isNumeric = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Text("Initial Status", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    InventoryStatus.AVAILABLE,
                    InventoryStatus.FROM_MAKER,
                    InventoryStatus.PURCHASED,
                    InventoryStatus.RESERVED,
                    InventoryStatus.OLD_GOLD,
                    InventoryStatus.REPAIR,
                ).forEach { st ->
                    val active = st == status
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) EmeraldAccent.copy(alpha = 0.25f) else GlassSecondary)
                            .border(1.dp, if (active) EmeraldAccent else GlassBorder.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                            .clickable { status = st }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(st.label, style = MaterialTheme.typography.labelSmall, color = if (active) MintHighlight else TextSecondary)
                    }
                }
            }

            GlassInputField(
                value = makerRef,
                onValueChange = { makerRef = it },
                label = "Maker / Supplier Reference",
                placeholder = "Karigar or bullion supplier name",
            )

            Spacer(modifier = Modifier.height(6.dp))
            GlassButton(
                text = "Save to Inventory",
                onClick = {
                    if (name.isBlank()) {
                        error = "Item name is required."
                    } else if (grossWeight.toSafeBigDecimal() <= BigDecimal.ZERO && netWeight.toSafeBigDecimal() <= BigDecimal.ZERO) {
                        error = "Enter a weight greater than zero."
                    } else {
                        onSave(itemCode, name, category, imageUri, grossWeight, netWeight, purity, making, cost, status, makerRef)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_inventory_button"),
            )
        }
    }
}
