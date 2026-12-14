package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Customer
import com.example.data.JEWELLERY_CATEGORIES
import com.example.data.Maker
import com.example.data.PURITY_PRESETS
import com.example.data.RepairItem
import com.example.data.RepairStatus
import com.example.domain.DisplayPrecisionConfig
import com.example.domain.formatDateShort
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
import com.example.ui.components.EditorialSelectableChip
import com.example.ui.components.EmptyEditorialState
import com.example.ui.components.MetricStripItem
import com.example.ui.components.PrimaryPillActionRow
import com.example.ui.components.PrintBillAnimationDialog
import com.example.ui.components.PrintDocumentSpec
import com.example.ui.components.ProgressiveDisclosureSection
import com.example.ui.components.SoftLuxuryTopBar
import com.example.ui.components.StatusBadge
import com.example.ui.components.ThreeColumnMetricStrip
import com.example.ui.theme.ChampagneGoldText
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.LavenderSurface
import com.example.ui.theme.NumericMediumStyle
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SecondaryBackground
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.StatusPositive
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryBorder
import com.example.viewmodel.SuvarnaUiState
import java.math.BigDecimal

@Composable
fun RepairsScreen(
    uiState: SuvarnaUiState,
    showBackArrow: Boolean = true,
    onBack: () -> Unit = {},
    onAddRepair: (
        itemName: String,
        category: String,
        customerId: String,
        customerName: String,
        customerPhone: String,
        makerId: String,
        makerName: String,
        receivedWeight: String,
        returnedWeight: String,
        purity: String,
        customerCharge: String,
        customerPaid: String,
        makerCharge: String,
        makerPaid: String,
        status: RepairStatus,
        issue: String,
        notes: String,
        imageUri: String,
        onDone: () -> Unit,
    ) -> Unit,
    onUpdateRepair: (
        repair: RepairItem,
        itemName: String,
        category: String,
        customerId: String,
        customerName: String,
        customerPhone: String,
        makerId: String,
        makerName: String,
        receivedWeight: String,
        returnedWeight: String,
        purity: String,
        customerCharge: String,
        customerPaid: String,
        makerCharge: String,
        makerPaid: String,
        status: RepairStatus,
        issue: String,
        notes: String,
        imageUri: String,
        onDone: () -> Unit,
    ) -> Unit,
    onTransitionStatus: (
        repair: RepairItem,
        newStatus: RepairStatus,
        makerId: String?,
        makerName: String?,
        returnedWeight: String?,
        customerPaid: String?,
        makerPaid: String?,
        onDone: () -> Unit,
    ) -> Unit,
    onDeleteRepair: (String, () -> Unit) -> Unit,
) {
    if (showBackArrow) {
        BackHandler(onBack = onBack)
    }

    val cfg = uiState.displayConfig
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedStatus by rememberSaveable { mutableStateOf("ALL") }

    var showAddSheet by remember { mutableStateOf(false) }
    var editingRepair by remember { mutableStateOf<RepairItem?>(null) }
    var advancingRepair by remember { mutableStateOf<Pair<RepairItem, RepairStatus>?>(null) }
    var deletingRepair by remember { mutableStateOf<RepairItem?>(null) }
    var printingRepair by remember { mutableStateOf<RepairItem?>(null) }

    val activeRepairsCount = remember(uiState.repairs) {
        uiState.repairs.count { RepairStatus.fromRaw(it.status).isActive }
    }
    val totalCustomerDue = remember(uiState.repairs) {
        uiState.repairs.fold(BigDecimal.ZERO) { acc, r ->
            val due = r.customerChargeInr.toSafeBigDecimal()
                .subtract(r.customerPaidInr.toSafeBigDecimal())
                .max(BigDecimal.ZERO)
            acc.add(due)
        }
    }
    val totalMakerDue = remember(uiState.repairs) {
        uiState.repairs.fold(BigDecimal.ZERO) { acc, r ->
            val due = r.makerChargeInr.toSafeBigDecimal()
                .subtract(r.makerPaidInr.toSafeBigDecimal())
                .max(BigDecimal.ZERO)
            acc.add(due)
        }
    }

    val statusFilters = listOf("ALL" to "All") + RepairStatus.entries.map { it.name to it.shortLabel }

    val filteredRepairs = remember(uiState.repairs, searchQuery, selectedStatus) {
        val q = searchQuery.trim().lowercase()
        uiState.repairs.filter { r ->
            val matchesStatus = selectedStatus == "ALL" || r.status == selectedStatus
            val matchesQuery = q.isEmpty() ||
                r.itemName.lowercase().contains(q) ||
                r.repairCode.lowercase().contains(q) ||
                r.customerName.lowercase().contains(q) ||
                r.makerName.lowercase().contains(q)
            matchesStatus && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .then(if (showBackArrow) Modifier.statusBarsPadding() else Modifier),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = if (showBackArrow) 16.dp else 4.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SoftLuxuryTopBar(
                title = "Repair Desk",
                subtitle = "Drop-off · Karigar handover · Delivery",
                onBack = if (showBackArrow) onBack else null,
                backTestTag = "repairs_back_btn",
            )
        }

        // 3-Column Repair Summary Strip
        item {
            ThreeColumnMetricStrip(
                metrics = listOf(
                    MetricStripItem(
                        label = "Active Jobs",
                        value = "$activeRepairsCount",
                        valueColor = TextPrimary,
                    ),
                    MetricStripItem(
                        label = "Customer Due",
                        value = formatInr(totalCustomerDue, cfg),
                        valueColor = ChampagneGoldText,
                    ),
                    MetricStripItem(
                        label = "Maker Due",
                        value = formatInr(totalMakerDue, cfg),
                        valueColor = LavenderInk,
                    ),
                ),
            )
        }

        // Primary Outlined Gold Pill CTA
        item {
            PrimaryPillActionRow(
                actionText = "Add Repair Job",
                actionIcon = Icons.Outlined.Add,
                onActionClick = { showAddSheet = true },
                actionTestTag = "repairs_add_button",
            )
        }

        item {
            EditorialInputField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "",
                placeholder = "Search repair code, ornament, customer, or maker…",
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
                    EditorialSelectableChip(
                        label = label,
                        selected = key == selectedStatus,
                        onClick = { selectedStatus = key },
                    )
                }
            }
        }

        if (filteredRepairs.isEmpty()) {
            item {
                EmptyEditorialState(
                    icon = Icons.Outlined.Build,
                    title = "No repair items in this view",
                    message = "Track customer ornaments received for repair, hand them to a karigar, collect finished work, and return to the customer with clear pricing.",
                    actionLabel = "Log Repair Item",
                    onAction = { showAddSheet = true },
                )
            }
        } else {
            items(filteredRepairs, key = { it.id.ifBlank { it.repairCode } }) { repair ->
                RepairJobCard(
                    repair = repair,
                    cfg = cfg,
                    onNextStage = { nextStatus -> advancingRepair = repair to nextStatus },
                    onPrintSlip = { printingRepair = repair },
                    onEdit = { editingRepair = repair },
                    onDelete = { deletingRepair = repair },
                )
            }
        }
    }

    if (showAddSheet) {
        AddEditRepairSheet(
            existing = null,
            customers = uiState.customers,
            makers = uiState.makers,
            onDismiss = { showAddSheet = false },
            onSave = { name, cat, cid, cname, cphone, mid, mname, recWt, retWt, touch, cCharge, cPaid, mCharge, mPaid, status, issue, notes, img ->
                onAddRepair(
                    name, cat, cid, cname, cphone, mid, mname,
                    recWt, retWt, touch, cCharge, cPaid, mCharge, mPaid,
                    status, issue, notes, img,
                ) {
                    showAddSheet = false
                }
            },
        )
    }

    editingRepair?.let { repair ->
        AddEditRepairSheet(
            existing = repair,
            customers = uiState.customers,
            makers = uiState.makers,
            onDismiss = { editingRepair = null },
            onSave = { name, cat, cid, cname, cphone, mid, mname, recWt, retWt, touch, cCharge, cPaid, mCharge, mPaid, status, issue, notes, img ->
                onUpdateRepair(
                    repair, name, cat, cid, cname, cphone, mid, mname,
                    recWt, retWt, touch, cCharge, cPaid, mCharge, mPaid,
                    status, issue, notes, img,
                ) {
                    editingRepair = null
                }
            },
        )
    }

    advancingRepair?.let { (repair, targetStatus) ->
        RepairStatusTransitionDialog(
            repair = repair,
            targetStatus = targetStatus,
            makers = uiState.makers,
            cfg = cfg,
            onDismiss = { advancingRepair = null },
            onConfirm = { makerId, makerName, returnedWt, custPaid, makerPaid ->
                onTransitionStatus(repair, targetStatus, makerId, makerName, returnedWt, custPaid, makerPaid) {
                    advancingRepair = null
                }
            },
        )
    }

    deletingRepair?.let { repair ->
        EditorialDialog(
            onDismissRequest = { deletingRepair = null },
            title = "Delete Repair Job?",
            subtitle = "${repair.repairCode} · ${repair.itemName}",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "This permanently removes the repair record for ${repair.customerName}. This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialButton(
                        text = "Cancel",
                        style = EditorialButtonStyle.OUTLINED_SECONDARY,
                        onClick = { deletingRepair = null },
                        modifier = Modifier.weight(1f),
                    )
                    EditorialButton(
                        text = "Delete",
                        icon = Icons.Outlined.DeleteOutline,
                        style = EditorialButtonStyle.LAVENDER_PRIMARY,
                        onClick = {
                            onDeleteRepair(repair.id) { deletingRepair = null }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_delete_repair_btn"),
                    )
                }
            }
        }
    }

    printingRepair?.let { repair ->
        PrintBillAnimationDialog(
            profile = uiState.profile,
            spec = PrintDocumentSpec.RepairSlipDoc(repair, cfg),
            onDismiss = { printingRepair = null },
        )
    }
}

@Composable
private fun RepairJobCard(
    repair: RepairItem,
    cfg: DisplayPrecisionConfig,
    onNextStage: (RepairStatus) -> Unit,
    onPrintSlip: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val status = RepairStatus.fromRaw(repair.status)
    val custCharge = repair.customerChargeInr.toSafeBigDecimal()
    val custPaid = repair.customerPaidInr.toSafeBigDecimal()
    val custDue = custCharge.subtract(custPaid).max(BigDecimal.ZERO)
    val makerCharge = repair.makerChargeInr.toSafeBigDecimal()
    val makerPaid = repair.makerPaidInr.toSafeBigDecimal()
    val retWt = repair.returnedWeightGrams.toSafeBigDecimal()

    EditorialCard(
        containerColor = PureSurface,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = repair.repairCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGoldText,
                    )
                    StatusBadge(label = status.shortLabel)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = repair.itemName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Customer: ${repair.customerName} · ${formatDateShort(repair.receivedDateMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                if (repair.makerName.isNotBlank()) {
                    Text(
                        text = "Maker: ${repair.makerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = LavenderInk,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                EditorialIconButton(
                    icon = Icons.Outlined.Print,
                    contentDescription = "Print repair slip PDF",
                    size = 36.dp,
                    onClick = onPrintSlip,
                )
                EditorialIconButton(
                    icon = Icons.Outlined.Edit,
                    contentDescription = "Edit repair job",
                    size = 36.dp,
                    onClick = onEdit,
                )
                EditorialIconButton(
                    icon = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete repair job",
                    size = 36.dp,
                    tint = StatusNegative,
                    onClick = onDelete,
                )
            }
        }

        if (repair.issueDescription.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = repair.issueDescription,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = HairlineBorder)
        Spacer(Modifier.height(10.dp))

        // Weights & Pricing Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("WEIGHT", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(
                    text = buildString {
                        append(formatGrams(repair.receivedWeightGrams.toSafeBigDecimal(), cfg))
                        if (retWt > BigDecimal.ZERO) {
                            append(" → ${formatGrams(retWt, cfg)}")
                        }
                    },
                    style = NumericSmallStyle,
                    color = TextPrimary,
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("CUSTOMER PRICE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(
                    text = "${formatInr(custCharge, cfg)} (Due ${formatInr(custDue, cfg)})",
                    style = NumericSmallStyle,
                    color = if (custDue > BigDecimal.ZERO) ChampagneGoldText else StatusPositive,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("MAKER FEE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(
                    text = formatInr(makerCharge, cfg),
                    style = NumericSmallStyle,
                    color = if (makerCharge > makerPaid) TextPrimary else StatusPositive,
                )
            }
        }

        val nextStatus = status.nextStatus()
        val nextLabel = status.nextActionLabel
        if (nextStatus != null && nextLabel != null) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EditorialButton(
                    text = nextLabel,
                    style = EditorialButtonStyle.LAVENDER_PRIMARY,
                    onClick = { onNextStage(nextStatus) },
                    modifier = Modifier.weight(1f),
                )
                if (status != RepairStatus.RETURNED_TO_CUSTOMER && status != RepairStatus.CANCELLED_RETURNED) {
                    EditorialButton(
                        text = "Return As-Is",
                        style = EditorialButtonStyle.OUTLINED_SECONDARY,
                        onClick = { onNextStage(RepairStatus.CANCELLED_RETURNED) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RepairStatusTransitionDialog(
    repair: RepairItem,
    targetStatus: RepairStatus,
    makers: List<Maker>,
    cfg: DisplayPrecisionConfig,
    onDismiss: () -> Unit,
    onConfirm: (
        makerId: String?,
        makerName: String?,
        returnedWeight: String?,
        customerPaid: String?,
        makerPaid: String?,
    ) -> Unit,
) {
    var selectedMakerId by remember { mutableStateOf(repair.makerId) }
    var makerName by remember { mutableStateOf(repair.makerName) }
    var returnedWeight by remember {
        mutableStateOf(
            if (repair.returnedWeightGrams.toSafeBigDecimal() > BigDecimal.ZERO) repair.returnedWeightGrams
            else repair.receivedWeightGrams
        )
    }
    var customerPaid by remember {
        mutableStateOf(
            if (targetStatus == RepairStatus.RETURNED_TO_CUSTOMER) repair.customerChargeInr
            else repair.customerPaidInr
        )
    }
    var makerPaid by remember {
        mutableStateOf(
            if (targetStatus == RepairStatus.RECEIVED_FROM_MAKER && repair.makerPaidInr.toSafeBigDecimal() == BigDecimal.ZERO)
                repair.makerChargeInr
            else repair.makerPaidInr
        )
    }

    EditorialDialog(
        onDismissRequest = onDismiss,
        title = targetStatus.label,
        subtitle = "${repair.repairCode} · ${repair.itemName}",
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (targetStatus) {
                RepairStatus.GIVEN_TO_MAKER -> {
                    Text("Assign Karigar / Maker", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    if (makers.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            makers.forEach { m ->
                                EditorialSelectableChip(
                                    label = m.name,
                                    selected = selectedMakerId == m.id,
                                    onClick = {
                                        selectedMakerId = m.id
                                        makerName = m.name
                                    },
                                )
                            }
                        }
                    }
                    EditorialInputField(
                        value = makerName,
                        onValueChange = { makerName = it },
                        label = "Maker Name",
                        placeholder = "Karigar workshop name",
                    )
                }

                RepairStatus.RECEIVED_FROM_MAKER -> {
                    EditorialInputField(
                        value = returnedWeight,
                        onValueChange = { returnedWeight = sanitizeDecimalInput(it) },
                        label = "Returned Weight from Maker",
                        unitSuffix = "g",
                        isNumeric = true,
                    )
                    EditorialInputField(
                        value = makerPaid,
                        onValueChange = { makerPaid = sanitizeDecimalInput(it) },
                        label = "Maker Charge Paid (Charge: ${formatInr(repair.makerChargeInr.toSafeBigDecimal(), cfg)})",
                        prefix = "₹",
                        isNumeric = true,
                    )
                }

                RepairStatus.RETURNED_TO_CUSTOMER -> {
                    EditorialInputField(
                        value = returnedWeight,
                        onValueChange = { returnedWeight = sanitizeDecimalInput(it) },
                        label = "Final Delivered Weight",
                        unitSuffix = "g",
                        isNumeric = true,
                    )
                    EditorialInputField(
                        value = customerPaid,
                        onValueChange = { customerPaid = sanitizeDecimalInput(it) },
                        label = "Total Paid by Customer (Charge: ${formatInr(repair.customerChargeInr.toSafeBigDecimal(), cfg)})",
                        prefix = "₹",
                        isNumeric = true,
                    )
                }

                else -> {
                    Text(
                        text = "Mark this repair item as '${targetStatus.label}' and log the timestamp?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialButton(
                    text = "Cancel",
                    style = EditorialButtonStyle.OUTLINED_SECONDARY,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                EditorialButton(
                    text = "Confirm",
                    style = EditorialButtonStyle.LAVENDER_PRIMARY,
                    onClick = {
                        onConfirm(
                            if (targetStatus == RepairStatus.GIVEN_TO_MAKER) selectedMakerId else null,
                            if (targetStatus == RepairStatus.GIVEN_TO_MAKER) makerName else null,
                            if (targetStatus == RepairStatus.RECEIVED_FROM_MAKER || targetStatus == RepairStatus.RETURNED_TO_CUSTOMER) returnedWeight else null,
                            if (targetStatus == RepairStatus.RETURNED_TO_CUSTOMER) customerPaid else null,
                            if (targetStatus == RepairStatus.RECEIVED_FROM_MAKER) makerPaid else null,
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun AddEditRepairSheet(
    existing: RepairItem?,
    customers: List<Customer>,
    makers: List<Maker>,
    onDismiss: () -> Unit,
    onSave: (
        itemName: String,
        category: String,
        customerId: String,
        customerName: String,
        customerPhone: String,
        makerId: String,
        makerName: String,
        receivedWeight: String,
        returnedWeight: String,
        purity: String,
        customerCharge: String,
        customerPaid: String,
        makerCharge: String,
        makerPaid: String,
        status: RepairStatus,
        issue: String,
        notes: String,
        imageUri: String,
    ) -> Unit,
) {
    var itemName by remember { mutableStateOf(existing?.itemName.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: JEWELLERY_CATEGORIES.first()) }
    var customerId by remember { mutableStateOf(existing?.customerId.orEmpty()) }
    var customerName by remember { mutableStateOf(existing?.customerName.orEmpty()) }
    var customerPhone by remember { mutableStateOf(existing?.customerPhone.orEmpty()) }
    var makerId by remember { mutableStateOf(existing?.makerId.orEmpty()) }
    var makerName by remember { mutableStateOf(existing?.makerName.orEmpty()) }
    var receivedWeight by remember { mutableStateOf(existing?.receivedWeightGrams?.takeIf { it != "0" }.orEmpty()) }
    var returnedWeight by remember { mutableStateOf(existing?.returnedWeightGrams?.takeIf { it != "0" }.orEmpty()) }
    var purity by remember { mutableStateOf(existing?.purityTouch ?: "91.60") }
    var customerCharge by remember { mutableStateOf(existing?.customerChargeInr ?: "0") }
    var customerPaid by remember { mutableStateOf(existing?.customerPaidInr ?: "0") }
    var makerCharge by remember { mutableStateOf(existing?.makerChargeInr ?: "0") }
    var makerPaid by remember { mutableStateOf(existing?.makerPaidInr ?: "0") }
    var status by remember { mutableStateOf(RepairStatus.fromRaw(existing?.status)) }
    var issue by remember { mutableStateOf(existing?.issueDescription.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var imageUri by remember { mutableStateOf(existing?.imageUri.orEmpty()) }
    var showAdvanced by remember { mutableStateOf(existing != null) }
    var error by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) imageUri = uri.toString()
    }

    EditorialBottomSheet(
        onDismissRequest = onDismiss,
        title = if (existing == null) "Log Repair Item" else "Edit Repair Job",
        subtitle = if (existing == null) "Track customer drop-off, maker handover, and repair pricing" else existing.repairCode,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EditorialInputField(
                value = itemName,
                onValueChange = { itemName = it; error = null },
                label = "Ornament / Item Name *",
                placeholder = "e.g. 22K Gold Chain Clasp Repair",
                errorText = error,
            )

            Text("Customer", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            if (customers.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    customers.forEach { c ->
                        EditorialSelectableChip(
                            label = c.fullName,
                            selected = customerId == c.id,
                            onClick = {
                                customerId = c.id
                                customerName = c.fullName
                                customerPhone = c.phone
                            },
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialInputField(
                    value = customerName,
                    onValueChange = { customerName = it; error = null },
                    label = "Customer Name *",
                    placeholder = "Walk-in or saved client",
                    modifier = Modifier.weight(1f),
                )
                EditorialInputField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = "Phone",
                    placeholder = "Mobile",
                    modifier = Modifier.weight(0.9f),
                )
            }

            Text("Repair Status", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RepairStatus.entries.forEach { st ->
                    EditorialSelectableChip(
                        label = st.shortLabel,
                        selected = st == status,
                        goldTone = st == RepairStatus.GIVEN_TO_MAKER || st == RepairStatus.RECEIVED_FROM_MAKER,
                        onClick = { status = st },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialInputField(
                    value = receivedWeight,
                    onValueChange = { receivedWeight = sanitizeDecimalInput(it) },
                    label = "Received Weight",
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

            // Pricing Section (Warm Ivory)
            EditorialCard(
                containerColor = WarmIvory,
                borderColor = WarmIvoryBorder,
                contentPadding = PaddingValues(14.dp),
            ) {
                Text("REPAIR PRICING (INR)", style = MaterialTheme.typography.labelSmall, color = ChampagneGoldText)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialInputField(
                        value = customerCharge,
                        onValueChange = { customerCharge = sanitizeDecimalInput(it) },
                        label = "Customer Charge",
                        prefix = "₹",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                    EditorialInputField(
                        value = customerPaid,
                        onValueChange = { customerPaid = sanitizeDecimalInput(it) },
                        label = "Customer Paid",
                        prefix = "₹",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialInputField(
                        value = makerCharge,
                        onValueChange = { makerCharge = sanitizeDecimalInput(it) },
                        label = "Maker / Karigar Fee",
                        prefix = "₹",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                    EditorialInputField(
                        value = makerPaid,
                        onValueChange = { makerPaid = sanitizeDecimalInput(it) },
                        label = "Maker Paid",
                        prefix = "₹",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            EditorialInputField(
                value = issue,
                onValueChange = { issue = it },
                label = "Repair Work / Issue Description",
                placeholder = "Broken clasp, stone resetting, sizing, polishing…",
                singleLine = false,
            )

            ProgressiveDisclosureSection(
                expanded = showAdvanced,
                onToggle = { showAdvanced = !showAdvanced },
                collapsedLabel = "Assign maker, returned weight, category, photo & notes",
            ) {
                Text("Assign Maker / Karigar", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                if (makers.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        makers.forEach { m ->
                            EditorialSelectableChip(
                                label = m.name,
                                selected = makerId == m.id,
                                onClick = {
                                    makerId = m.id
                                    makerName = m.name
                                },
                            )
                        }
                    }
                }
                EditorialInputField(
                    value = makerName,
                    onValueChange = { makerName = it },
                    label = "Maker Name",
                    placeholder = "Karigar or workshop",
                )
                EditorialInputField(
                    value = returnedWeight,
                    onValueChange = { returnedWeight = sanitizeDecimalInput(it) },
                    label = "Returned Weight (after repair)",
                    unitSuffix = "g",
                    isNumeric = true,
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
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PURITY_PRESETS.forEach { (lbl, valStr) ->
                        EditorialSelectableChip(
                            label = lbl,
                            selected = purity == valStr,
                            goldTone = true,
                            onClick = { purity = valStr },
                        )
                    }
                }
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
                        text = if (imageUri.isBlank()) "Attach Repair Photo (Optional)" else "Photo attached · Tap to change",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (imageUri.isBlank()) TextSecondary else LavenderInk,
                    )
                }
                EditorialInputField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Additional Notes",
                    placeholder = "Delivery promise, customer preference…",
                    singleLine = false,
                )
            }

            Spacer(Modifier.height(4.dp))
            EditorialButton(
                text = if (existing == null) "Save Repair Job" else "Update Repair Job",
                onClick = {
                    if (itemName.isBlank()) {
                        error = "Item name is required."
                    } else if (customerName.isBlank()) {
                        error = "Customer name is required."
                    } else {
                        onSave(
                            itemName,
                            category,
                            customerId,
                            customerName,
                            customerPhone,
                            makerId,
                            makerName,
                            receivedWeight.ifBlank { "0" },
                            returnedWeight.ifBlank { "0" },
                            purity.ifBlank { "91.60" },
                            customerCharge.ifBlank { "0" },
                            customerPaid.ifBlank { "0" },
                            makerCharge.ifBlank { "0" },
                            makerPaid.ifBlank { "0" },
                            status,
                            issue,
                            notes,
                            imageUri,
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_repair_button"),
            )
        }
    }
}
