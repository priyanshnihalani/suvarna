package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.DarkEmerald
import com.example.ui.theme.DeepForest
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassDarkScrim
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.GlassPrimary
import com.example.ui.theme.GlassSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintHighlight
import com.example.ui.theme.NumericMediumStyle
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.SecondaryForest
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.StatusPositive
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * 1. GlassSurface — Core translucent frosted glass surface with delicate border and inner top highlight.
 * Uses layered gradient fill + specular border for crisp readability across all Android devices.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    containerColor: Color = GlassPrimary,
    borderColor: Color = GlassBorder,
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val topTint = if (elevated) GlassElevated else containerColor
    val bottomTint = if (elevated) GlassPrimary else GlassSecondary
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            GlassHighlight.copy(alpha = 0.28f),
            borderColor,
            borderColor.copy(alpha = 0.12f),
        )
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        topTint,
                        bottomTint,
                    )
                )
            )
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * 2. GlassCard — Structured liquid glass panel for metrics, summaries, and interactive items.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    elevated: Boolean = false,
    accentBorder: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val clickModifier = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = MintHighlight.copy(alpha = 0.22f)),
                onClick = onClick,
            )
    } else {
        Modifier
    }

    GlassSurface(
        modifier = modifier.then(clickModifier),
        shape = shape,
        borderColor = accentBorder ?: GlassBorder,
        elevated = elevated,
        contentPadding = contentPadding,
    ) {
        Column(content = content)
    }
}

/**
 * 3. GlassButton — Refined emerald or translucent glass CTA button with 48dp+ touch target.
 */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = true,
    goldTone: Boolean = false,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(16.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val bgBrush = when {
        !enabled -> Brush.horizontalGradient(listOf(GlassSecondary, GlassSecondary))
        goldTone -> Brush.horizontalGradient(
            listOf(GoldAccent.copy(alpha = 0.92f), Color(0xFFC4A154))
        )
        primary -> Brush.horizontalGradient(
            listOf(EmeraldAccent, Color(0xFF288B63))
        )
        else -> Brush.verticalGradient(listOf(GlassElevated, GlassPrimary))
    }
    val contentColor = when {
        !enabled -> TextMuted
        primary || goldTone -> DeepForest
        else -> TextPrimary
    }
    val borderColor = when {
        !enabled -> GlassBorder.copy(alpha = 0.1f)
        goldTone -> GoldAccent.copy(alpha = 0.55f)
        primary -> MintHighlight.copy(alpha = 0.45f)
        else -> GlassBorder
    }

    Box(
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = if (primary) DeepForest else MintHighlight),
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 4. GlassIconButton — Floating circular liquid glass control with 48dp touch target.
 */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TextPrimary,
    showBadge: Boolean = false,
    size: Dp = 44.dp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(GlassElevated, GlassSecondary)
                )
            )
            .border(1.dp, GlassBorder, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = MintHighlight.copy(alpha = 0.25f)),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        if (showBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(9.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(GoldAccent)
            )
        }
    }
}

data class GlassNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val testTag: String,
)

/**
 * 5. GlassBottomNavigation — Floating translucent glass dock with subtle active emerald lighting
 * and safe navigation bar inset handling.
 */
@Composable
fun GlassBottomNavigation(
    items: List<GlassNavItem>,
    selectedRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 20.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                    spotColor = EmeraldAccent.copy(alpha = 0.18f),
                )
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xE0112E23),
                            Color(0xEB091D16),
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            GlassHighlight.copy(alpha = 0.30f),
                            GlassBorder.copy(alpha = 0.18f),
                        )
                    ),
                    shape = RoundedCornerShape(28.dp),
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val isSelected = selectedRoute == item.route
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) MintHighlight else TextMuted,
                    animationSpec = spring(),
                    label = "navTint",
                )
                val bgTint by animateColorAsState(
                    targetValue = if (isSelected) EmeraldAccent.copy(alpha = 0.22f) else Color.Transparent,
                    animationSpec = spring(),
                    label = "navBg",
                )
                val interactionSource = remember { MutableInteractionSource() }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .testTag(item.testTag)
                        .clip(RoundedCornerShape(20.dp))
                        .background(bgTint)
                        .drawBehind {
                            if (isSelected) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            EmeraldAccent.copy(alpha = 0.26f),
                                            Color.Transparent,
                                        ),
                                        center = Offset(size.width / 2f, size.height * 0.35f),
                                        radius = size.width * 0.65f,
                                    ),
                                    center = Offset(size.width / 2f, size.height * 0.35f),
                                    radius = size.width * 0.65f,
                                )
                            }
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = MintHighlight.copy(alpha = 0.25f)),
                            onClick = { onSelect(item.route) },
                        )
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (isSelected) item.selectedIcon else item.icon,
                        contentDescription = item.label,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = iconTint,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * 6. GlassInputField — High-legibility shop input field with decimal keyboard, unit badge,
 * and contextual validation error feedback.
 */
@Composable
fun GlassInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    unitSuffix: String? = null,
    prefix: String? = null,
    isNumeric: Boolean = false,
    keyboardType: KeyboardType = if (isNumeric) KeyboardType.Decimal else KeyboardType.Text,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 3,
    readOnly: Boolean = false,
    errorText: String? = null,
    leadingIcon: ImageVector? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            modifier = Modifier.padding(start = 2.dp, bottom = 6.dp),
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = singleLine,
            maxLines = maxLines,
            readOnly = readOnly,
            isError = errorText != null,
            textStyle = if (isNumeric) {
                NumericMediumStyle.copy(color = TextPrimary)
            } else {
                MaterialTheme.typography.bodyLarge.copy(color = TextPrimary)
            },
            placeholder = {
                if (placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )
                }
            },
            prefix = prefix?.let {
                {
                    Text(
                        text = it,
                        style = NumericMediumStyle,
                        color = GoldAccent,
                    )
                }
            },
            suffix = unitSuffix?.let {
                {
                    Text(
                        text = it,
                        style = NumericSmallStyle,
                        color = MintHighlight,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            leadingIcon = leadingIcon?.let {
                {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            },
            trailingIcon = trailingContent,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0xCC0D281E),
                unfocusedContainerColor = Color(0x990A2018),
                disabledContainerColor = Color(0x660A2018),
                errorContainerColor = Color(0x28E07A6E),
                focusedBorderColor = EmeraldAccent,
                unfocusedBorderColor = GlassBorder,
                errorBorderColor = StatusNegative,
                cursorColor = MintHighlight,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
            ),
        )
        if (errorText != null) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = StatusNegative,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }
    }
}

/**
 * 7. GlassDialog — Translucent deep-emerald frosted modal dialog with crisp legibility.
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = Color(0xF20B231A),
            border = BorderStroke(1.dp, GlassBorder),
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                content()
            }
        }
    }
}

/**
 * 8. GlassBottomSheet — Layered liquid glass modal bottom sheet for shop forms and pickers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassBottomSheet(
    onDismissRequest: () -> Unit,
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color(0xF50A2119),
        contentColor = TextPrimary,
        scrimColor = GlassDarkScrim,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

/**
 * 9. GlassTransactionCard — Structured transaction row with type icon, person/date metadata,
 * tabular gold weight and/or rupee amount, and subtle status indicator.
 */
@Composable
fun GlassTransactionCard(
    title: String,
    subtitle: String,
    dateText: String,
    primaryAmount: String,
    secondaryAmount: String? = null,
    icon: ImageVector,
    amountColor: Color = TextPrimary,
    statusLabel: String? = null,
    isGoldAccent: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val clickMod = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = MintHighlight.copy(alpha = 0.2f)),
                onClick = onClick,
            )
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(GlassSecondary)
            .border(1.dp, GlassBorder.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .then(clickMod)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isGoldAccent) GoldAccent.copy(alpha = 0.14f)
                    else EmeraldAccent.copy(alpha = 0.16f)
                )
                .border(
                    1.dp,
                    if (isGoldAccent) GoldAccent.copy(alpha = 0.30f) else EmeraldAccent.copy(alpha = 0.30f),
                    RoundedCornerShape(12.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isGoldAccent) GoldAccent else MintHighlight,
                modifier = Modifier.size(19.dp),
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!statusLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    StatusBadge(label = statusLabel)
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$subtitle · $dateText",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = primaryAmount,
                style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                color = amountColor,
                maxLines = 1,
            )
            if (!secondaryAmount.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = secondaryAmount,
                    style = NumericSmallStyle,
                    color = GoldAccent,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 10. GlassFloatingActionButton — Refined emerald-glass primary action control.
 */
@Composable
fun GlassFloatingActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val shape = if (label != null) RoundedCornerShape(20.dp) else CircleShape
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .shadow(14.dp, shape, spotColor = EmeraldAccent.copy(alpha = 0.35f))
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(EmeraldAccent, Color(0xFF237D58))
                )
            )
            .border(1.dp, MintHighlight.copy(alpha = 0.45f), shape)
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = DeepForest),
                onClick = onClick,
            )
            .padding(
                horizontal = if (label != null) 18.dp else 16.dp,
                vertical = 14.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = DeepForest,
                modifier = Modifier.size(21.dp),
            )
            if (label != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = DeepForest,
                )
            }
        }
    }
}

@Composable
fun StatusBadge(
    label: String,
    color: Color = when (label.uppercase()) {
        "REVERSED", "CANCELLED", "OVERDUE" -> StatusNegative
        "SOLD", "COMPLETED", "SETTLED", "AVAILABLE" -> StatusPositive
        "RESERVED", "REPAIR", "PENDING", "OLD_GOLD", "OLD GOLD", "PENDING_INSPECTION" -> GoldAccent
        else -> MintHighlight
    },
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = label.replace('_', ' '),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MintHighlight,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
fun EmptyGlassState(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(EmeraldAccent.copy(alpha = 0.14f))
                    .border(1.dp, GlassBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MintHighlight,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                GlassButton(
                    text = actionLabel,
                    onClick = onAction,
                    primary = true,
                )
            }
        }
    }
}

@Composable
fun FilterChipBar(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val active = option == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (active) EmeraldAccent.copy(alpha = 0.24f) else GlassSecondary
                    )
                    .border(
                        1.dp,
                        if (active) EmeraldAccent.copy(alpha = 0.65f) else GlassBorder.copy(alpha = 0.16f),
                        RoundedCornerShape(12.dp),
                    )
                    .clickable { onSelect(option) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = option,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) MintHighlight else TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}
