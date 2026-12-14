package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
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
import com.example.data.MetalType
import com.example.data.purityPresetsFor
import com.example.domain.DisplayPrecisionConfig
import com.example.domain.GoldCalculatorEngine
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.toSafeBigDecimal
import com.example.ui.components.EditorialBottomSheet
import com.example.ui.components.EditorialButton
import com.example.ui.components.EditorialButtonStyle
import com.example.ui.components.EditorialCard
import com.example.ui.components.EditorialDialog
import com.example.ui.components.EditorialIconButton
import com.example.ui.components.EditorialInputField
import com.example.ui.components.EditorialSegmentedTabs
import com.example.ui.components.EditorialSelectableChip
import com.example.ui.components.EmptyEditorialState
import com.example.ui.components.MetricStripItem
import com.example.ui.components.PrimaryPillActionRow
import com.example.ui.components.ProgressiveDisclosureSection
import com.example.ui.components.SoftLuxuryTextTabs
import com.example.ui.components.SoftLuxuryTopBar
import com.example.ui.components.StatusBadge
import com.example.ui.components.ThreeColumnMetricStrip
import com.example.ui.theme.ChampagneGoldText
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SecondaryBackground
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryBorder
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
        metalType: MetalType,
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
    onUpdateInventoryItem: (
        itemId: String,
        name: String,
        category: String,
        metalType: MetalType,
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
    onDeleteInventoryItem: (String, () -> Unit) -> Unit,
    onUpdateStatus: (String, InventoryStatus) -> Unit,
    onOpenRepairs: () -> Unit,
) {
    val cfg = uiState.displayConfig
    var isGridView by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var showMetalFilters by rememberSaveable { mutableStateOf(false) }
    var selectedStatusFilter by rememberSaveable { mutableStateOf("ALL") }
    var selectedMetalFilter by rememberSaveable { mutableStateOf("ALL") }
    var showAddSheet by remember { mutableStateOf(false) }
    var inspectingItem by remember { mutableStateOf<InventoryItem?>(null) }
    var editingItem by remember { mutableStateOf<InventoryItem?>(null) }
    var deletingItem by remember { mutableStateOf<InventoryItem?>(null) }

    LaunchedEffect(openAddSheetTrigger) {
        if (openAddSheetTrigger) {
            showAddSheet = true
            onConsumeAddTrigger()
        }
    }

    val statusFilters = listOf("ALL" to "All") + InventoryStatus.entries.map { it.name to it.label }
    val selectedStatusIdx = statusFilters.indexOfFirst { it.first == selectedStatusFilter }.coerceAtLeast(0)

    val filteredItems = remember(uiState.inventory, searchQuery, selectedStatusFilter, selectedMetalFilter) {
        val q = searchQuery.trim().lowercase()
        uiState.inventory.filter { item ->
            val matchesStatus = selectedStatusFilter == "ALL" || item.status == selectedStatusFilter
            val matchesMetal = selectedMetalFilter == "ALL" ||
                MetalType.fromRaw(item.metalType).name == selectedMetalFilter
            val matchesQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.itemCode.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.makerOrSupplierRef.lowercase().contains(q)
            matchesStatus && matchesMetal && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureSurface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SoftLuxuryTopBar(
                title = "Jewellery Vault",
                subtitle = "${uiState.inventory.size} catalogued pieces",
                trailingActions = {
                    EditorialIconButton(
                        icon = if (showSearchBar) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = if (showSearchBar) "Close search" else "Search vault",
                        isActive = showSearchBar || searchQuery.isNotBlank(),
                        onClick = {
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) searchQuery = ""
                        },
                    )
                    EditorialIconButton(
                        icon = Icons.Outlined.Build,
                        contentDescription = "Open Repair Desk",
                        onClick = onOpenRepairs,
                        showBadge = uiState.repairs.any { com.example.data.RepairStatus.fromRaw(it.status).isActive },
                        modifier = Modifier.testTag("inventory_open_repairs_btn"),
                    )
                },
            )
        }

        // Horizontal Scrollable Text Tabs for Inventory Status
        item {
            SoftLuxuryTextTabs(
                tabs = statusFilters.map { (key, label) -> label to "inv_status_$key" },
                selectedIndex = selectedStatusIdx,
                onSelect = { idx -> selectedStatusFilter = statusFilters[idx].first },
                useGoldIndicator = true,
            )
        }

        // 3-Column Vault Summary Strip
        item {
            ThreeColumnMetricStrip(
                metrics = listOf(
                    MetricStripItem(
                        label = "Fine Gold",
                        value = formatGrams(uiState.overview.goldAvailableGrams, cfg),
                        valueColor = ChampagneGoldText,
                    ),
                    MetricStripItem(
                        label = "Fine Silver",
                        value = formatGrams(uiState.overview.silverAvailableGrams, cfg),
                        valueColor = LavenderInk,
                    ),
                    MetricStripItem(
                        label = "Pieces",
                        value = "${uiState.inventory.size}",
                        valueColor = TextPrimary,
                        caption = "${filteredItems.size} shown",
                    ),
                ),
            )
        }

        // Primary Outlined Gold Pill Action + Filter/Layout Toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PrimaryPillActionRow(
                    actionText = "Add Jewellery Piece",
                    actionIcon = Icons.Outlined.Add,
                    onActionClick = { showAddSheet = true },
                    actionTestTag = "inventory_add_button",
                    filterActive = showMetalFilters || selectedMetalFilter != "ALL",
                    onFilterClick = { showMetalFilters = !showMetalFilters },
                    filterIcon = Icons.Outlined.Tune,
                    filterContentDescription = "Filter by metal",
                    modifier = Modifier.weight(1f),
                )
                EditorialIconButton(
                    icon = if (isGridView) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                    contentDescription = if (isGridView) "Switch to list view" else "Switch to grid view",
                    onClick = { isGridView = !isGridView },
                    size = 48.dp,
                    modifier = Modifier.testTag("inventory_toggle_view"),
                )
            }
        }

        item {
            AnimatedVisibility(visible = showSearchBar) {
                EditorialInputField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "",
                    placeholder = "Search code, ornament, category, or maker…",
                    leadingIcon = Icons.Outlined.Search,
                )
            }
        }

        item {
            AnimatedVisibility(visible = showMetalFilters) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All Metals", MetalType.GOLD.name to "Gold", MetalType.SILVER.name to "Silver").forEach { (key, label) ->
                        EditorialSelectableChip(
                            label = label,
                            selected = key == selectedMetalFilter,
                            goldTone = key == MetalType.GOLD.name,
                            onClick = { selectedMetalFilter = key },
                        )
                    }
                }
            }
        }

        if (filteredItems.isEmpty()) {
            item {
                EmptyEditorialState(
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
        AddEditInventorySheet(
            existing = null,
            makers = uiState.makers.map { it.name },
            onDismiss = { showAddSheet = false },
            onSave = { code, name, cat, metal, imgUri, gross, net, touch, making, cost, status, ref ->
                onAddInventoryItem(code, name, cat, metal, imgUri, gross, net, touch, making, cost, status, ref) {
                    showAddSheet = false
                }
            },
        )
    }

    editingItem?.let { target ->
        AddEditInventorySheet(
            existing = target,
            makers = uiState.makers.map { it.name },
            onDismiss = { editingItem = null },
            onSave = { _, name, cat, metal, imgUri, gross, net, touch, making, cost, status, ref ->
                onUpdateInventoryItem(target.id, name, cat, metal, imgUri, gross, net, touch, making, cost, status, ref) {
                    editingItem = null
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
            onEdit = {
                inspectingItem = null
                editingItem = item
            },
            onDelete = {
                inspectingItem = null
                deletingItem = item
            },
        )
    }

    deletingItem?.let { item ->
        EditorialDialog(
            onDismissRequest = { deletingItem = null },
            title = "Delete Jewellery Item?",
            subtitle = "${item.itemCode} · ${item.name}",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "This permanently removes ${item.name} from your inventory records.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialButton(
                        text = "Cancel",
                        style = EditorialButtonStyle.OUTLINED_SECONDARY,
                        onClick = { deletingItem = null },
                        modifier = Modifier.weight(1f),
                    )
                    EditorialButton(
                        text = "Delete",
                        icon = Icons.Outlined.DeleteOutline,
                        style = EditorialButtonStyle.LAVENDER_PRIMARY,
                        onClick = {
                            onDeleteInventoryItem(item.id) { deletingItem = null }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_delete_inventory_btn"),
                    )
                }
            }
        }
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
            painter = painterResource(id = R.drawable.img_editorial_showcase_1797245635384),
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
    EditorialCard(
        modifier = modifier,
        containerColor = PureSurface,
        contentPadding = PaddingValues(0.dp),
        onClick = onClick,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.15f)
                .background(WarmIvory)
        ) {
            InventoryPhoto(
                imageUri = item.imageUri,
                modifier = Modifier.fillMaxSize(),
            )
            StatusBadge(
                label = InventoryStatus.fromRaw(item.status).label,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
            )
        }
        HorizontalDivider(color = HairlineBorder)
        Column(modifier = Modifier.padding(12.dp)) {
            val metal = MetalType.fromRaw(item.metalType)
            Text(
                text = "${metal.label.uppercase()} · ${item.itemCode}",
                style = MaterialTheme.typography.labelSmall,
                color = if (metal == MetalType.SILVER) LavenderInk else ChampagneGoldText,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${item.category} · ${item.purityTouch}%",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatGrams(item.netWeightGrams.toSafeBigDecimal(), cfg),
                    style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                )
                Text(
                    text = "Fine ${formatGrams(item.fineGoldGrams.toSafeBigDecimal(), cfg)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGoldText,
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PureSurface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InventoryPhoto(
                imageUri = item.imageUri,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, com.example.ui.theme.LavenderAccent, RoundedCornerShape(12.dp)),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusBadge(label = InventoryStatus.fromRaw(item.status).label)
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${MetalType.fromRaw(item.metalType).label} · ${item.itemCode} · ${item.category} · ${item.purityTouch}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatGrams(item.fineGoldGrams.toSafeBigDecimal(), cfg),
                    style = NumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                    color = ChampagneGoldText,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Net ${formatGrams(item.netWeightGrams.toSafeBigDecimal(), cfg)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
    }
}

@Composable
private fun InventoryDetailDialog(
    item: InventoryItem,
    cfg: DisplayPrecisionConfig,
    onDismiss: () -> Unit,
    onStatusChange: (InventoryStatus) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    EditorialDialog(
        onDismissRequest = onDismiss,
        title = item.name,
        subtitle = "${item.itemCode} · ${item.category}",
    ) {
        val metal = MetalType.fromRaw(item.metalType)
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            InventoryPhoto(
                imageUri = item.imageUri,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp)),
            )
            DetailLine("Metal", metal.label, if (metal == MetalType.SILVER) LavenderInk else ChampagneGoldText)
            DetailLine("Gross Weight", formatGrams(item.grossWeightGrams.toSafeBigDecimal(), cfg))
            DetailLine("Net Weight", formatGrams(item.netWeightGrams.toSafeBigDecimal(), cfg))
            DetailLine("Purity / Touch", "${item.purityTouch}%")
            DetailLine("${metal.fineLabel} Weight", formatGrams(item.fineGoldGrams.toSafeBigDecimal(), cfg), ChampagneGoldText)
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
                    EditorialSelectableChip(
                        label = st.label,
                        selected = st.name == item.status,
                        onClick = { onStatusChange(st) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialButton(
                    text = "Edit",
                    icon = Icons.Outlined.Edit,
                    style = EditorialButtonStyle.LAVENDER_PRIMARY,
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("inventory_edit_btn"),
                )
                EditorialButton(
                    text = "Delete",
                    icon = Icons.Outlined.DeleteOutline,
                    style = EditorialButtonStyle.OUTLINED_SECONDARY,
                    onClick = onDelete,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("inventory_delete_btn"),
                )
            }
            EditorialButton(
                text = "Close",
                style = EditorialButtonStyle.OUTLINED_SECONDARY,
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
private fun AddEditInventorySheet(
    existing: InventoryItem?,
    makers: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, MetalType, String, String, String, String, String, String, InventoryStatus, String) -> Unit,
) {
    var itemCode by remember { mutableStateOf(existing?.itemCode.orEmpty()) }
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var metalType by remember { mutableStateOf(MetalType.fromRaw(existing?.metalType)) }
    var category by remember { mutableStateOf(existing?.category ?: JEWELLERY_CATEGORIES.first()) }
    var imageUri by remember { mutableStateOf(existing?.imageUri.orEmpty()) }
    var grossWeight by remember { mutableStateOf(existing?.grossWeightGrams.orEmpty()) }
    var netWeight by remember { mutableStateOf(existing?.netWeightGrams.orEmpty()) }
    var purity by remember { mutableStateOf(existing?.purityTouch ?: metalType.defaultTouch) }
    var making by remember { mutableStateOf(existing?.makingChargesInr ?: "0") }
    var cost by remember { mutableStateOf(existing?.purchaseCostInr ?: "0") }
    var status by remember { mutableStateOf(InventoryStatus.fromRaw(existing?.status)) }
    var makerRef by remember { mutableStateOf(existing?.makerOrSupplierRef ?: makers.firstOrNull().orEmpty()) }
    var showAdvanced by remember { mutableStateOf(existing != null) }
    var error by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) imageUri = uri.toString()
    }

    val finePreview = remember(netWeight, grossWeight, purity) {
        val nw = netWeight.toSafeBigDecimal().let { if (it <= BigDecimal.ZERO) grossWeight.toSafeBigDecimal() else it }
        GoldCalculatorEngine.calculateFineGold(nw, purity.toSafeBigDecimal(BigDecimal("91.60")))
    }

    EditorialBottomSheet(
        onDismissRequest = onDismiss,
        title = if (existing == null) "Add Jewellery Piece" else "Edit Jewellery Piece",
        subtitle = if (existing == null) "Auto-computes fine gold weight with exact decimals" else existing.itemCode,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SecondaryBackground)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                    .clickable {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddPhotoAlternate,
                    contentDescription = null,
                    tint = LavenderInk,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (imageUri.isBlank()) "Attach Jewellery Photograph (Optional)" else "Photo selected · Tap to change",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (imageUri.isBlank()) TextSecondary else LavenderInk,
                )
            }

            EditorialSegmentedTabs(
                tabs = listOf("Gold Ornament" to "inv_metal_gold", "Silver Ornament" to "inv_metal_silver"),
                selectedIndex = if (metalType == MetalType.GOLD) 0 else 1,
                onSelect = { idx ->
                    metalType = if (idx == 0) MetalType.GOLD else MetalType.SILVER
                    purity = metalType.defaultTouch
                },
            )

            EditorialInputField(
                value = name,
                onValueChange = { name = it; error = null },
                label = "Item Name *",
                placeholder = if (metalType == MetalType.SILVER) "925 Bridal Silver Payal" else "22K Temple Haar",
                errorText = error,
            )

            Text("Category", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                JEWELLERY_CATEGORIES.forEach { cat ->
                    EditorialSelectableChip(
                        label = cat,
                        selected = cat == category,
                        onClick = { category = cat },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialInputField(
                    value = grossWeight,
                    onValueChange = { grossWeight = sanitizeDecimalInput(it) },
                    label = "Gross Weight *",
                    unitSuffix = "g",
                    isNumeric = true,
                    modifier = Modifier.weight(1f),
                )
                EditorialInputField(
                    value = purity,
                    onValueChange = { purity = sanitizeDecimalInput(it) },
                    label = "Purity / Touch",
                    unitSuffix = "%",
                    isNumeric = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                purityPresetsFor(metalType).forEach { (lbl, valStr) ->
                    EditorialSelectableChip(
                        label = lbl,
                        selected = purity == valStr,
                        goldTone = metalType == MetalType.GOLD,
                        onClick = { purity = valStr },
                    )
                }
            }

            EditorialCard(
                containerColor = WarmIvory,
                borderColor = WarmIvoryBorder,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Calculated ${metalType.fineLabel}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text(
                        text = formatGrams(finePreview),
                        style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                        color = ChampagneGoldText,
                    )
                }
            }

            ProgressiveDisclosureSection(
                expanded = showAdvanced,
                onToggle = { showAdvanced = !showAdvanced },
                collapsedLabel = "More details (Item ID, Net weight, Making, Cost, Status)",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialInputField(
                        value = itemCode,
                        onValueChange = { itemCode = it },
                        label = "Item ID",
                        placeholder = "Auto",
                        modifier = Modifier.weight(1f),
                    )
                    EditorialInputField(
                        value = netWeight,
                        onValueChange = { netWeight = sanitizeDecimalInput(it) },
                        label = "Net Weight",
                        unitSuffix = "g",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialInputField(
                        value = making,
                        onValueChange = { making = sanitizeDecimalInput(it) },
                        label = "Making Charges",
                        prefix = "₹",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                    EditorialInputField(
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
                        EditorialSelectableChip(
                            label = st.label,
                            selected = st == status,
                            onClick = { status = st },
                        )
                    }
                }
                EditorialInputField(
                    value = makerRef,
                    onValueChange = { makerRef = it },
                    label = "Maker / Supplier Reference",
                    placeholder = "Karigar or bullion supplier name",
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            EditorialButton(
                text = if (existing == null) "Save to Inventory" else "Update Jewellery Piece",
                onClick = {
                    if (name.isBlank()) {
                        error = "Item name is required."
                    } else if (grossWeight.toSafeBigDecimal() <= BigDecimal.ZERO && netWeight.toSafeBigDecimal() <= BigDecimal.ZERO) {
                        error = "Enter a weight greater than zero."
                    } else {
                        onSave(itemCode, name, category, metalType, imageUri, grossWeight, netWeight, purity, making, cost, status, makerRef)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_inventory_button"),
            )
        }
    }
}
