package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldText
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.MainBackground
import com.example.ui.theme.NumericMediumStyle
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.StatusPositive
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Pure flat white (#FFFFFF) editorial canvas. Zero shadows, zero gray washes.
 */
@Composable
fun EditorialBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MainBackground),
        content = content,
    )
}

/**
 * Flat Editorial section container: pure white (#FFFFFF), ultra-thin 1dp hairline divider (#ECEAF6),
 * strictly ZERO drop shadows.
 */
@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    containerColor: Color = PureSurface,
    borderColor: Color = HairlineBorder,
    @Suppress("UNUSED_PARAMETER") shadowElevation: Dp = 0.dp,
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
                indication = ripple(color = HairlineBorder),
                onClick = onClick,
            )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(PureSurface)
            .border(width = 1.dp, color = if (borderColor == Color.Transparent) Color.Transparent else HairlineBorder, shape = shape)
            .then(clickModifier)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Reusable 38dp 1px lavender-outlined rounded square (12dp radius) with minimalist lavender line icon.
 */
@Composable
fun LavenderOutlineIconBox(
    icon: ImageVector,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = 18.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(PureSurface)
            .border(1.dp, LavenderAccent, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = LavenderAccent,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Reusable 38dp 1px lavender-outlined rounded square (12dp radius) with crisp lavender initials.
 */
@Composable
fun LavenderOutlineMonogramBox(
    initials: String,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(PureSurface)
            .border(1.dp, LavenderAccent, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials.take(2).uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
            ),
            color = LavenderAccent,
            maxLines = 1,
        )
    }
}

/**
 * Flat Editorial Minimalist Header:
 * - Left: 1dp lavender-bordered rounded-square (12dp) back or logo icon on pure white (zero shadow)
 * - Center: Wide-tracked uppercase title (S U V A R N A or screen name) + tiny gold uppercase subtitle underneath
 * - Right: Clean minimalist line icons
 */
@Composable
fun SoftLuxuryTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backTestTag: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingActions: (@Composable RowScope.() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                onBack != null -> {
                    EditorialIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        size = 38.dp,
                        modifier = if (backTestTag != null) Modifier.testTag(backTestTag) else Modifier,
                    )
                }
                leadingContent != null -> {
                    leadingContent()
                }
                else -> {
                    LavenderOutlineIconBox(
                        icon = Icons.Outlined.Diamond,
                        contentDescription = "Suvarna",
                        size = 38.dp,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.2.sp,
                        fontSize = 13.5.sp,
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = subtitle.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = ChampagneGoldText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (trailingActions != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = trailingActions,
                )
            } else {
                Spacer(modifier = Modifier.size(38.dp))
            }
        }
        HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
    }
}

/**
 * Horizontal scrollable editorial text tabs with matte gold active underline indicator
 * resting on a 1dp lavender-tinted hairline divider (#ECEAF6).
 */
@Composable
fun SoftLuxuryTextTabs(
    tabs: List<Pair<String, String>>, // label to testTag
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") useGoldIndicator: Boolean = true,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            tabs.forEachIndexed { idx, (label, tag) ->
                val selected = idx == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) TextPrimary else TextSecondary,
                    animationSpec = spring(),
                    label = "tabTextColor",
                )
                val lineColor by animateColorAsState(
                    targetValue = if (selected) ChampagneGold else Color.Transparent,
                    animationSpec = spring(),
                    label = "tabLineColor",
                )
                Column(
                    modifier = Modifier
                        .testTag(tag)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(idx) },
                        )
                        .padding(top = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = textColor,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .width(if (selected) 28.dp else 16.dp)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(lineColor),
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
    }
}

data class MetricStripItem(
    val label: String,
    val value: String,
    val valueColor: Color = TextPrimary,
    val caption: String? = null,
)

/**
 * Flat Editorial 3-column summary strip on pure white separated purely by 1dp #ECEAF6 hairlines.
 * Zero heavy boxes, zero drop shadows.
 */
@Composable
fun ThreeColumnMetricStrip(
    metrics: List<MetricStripItem>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            metrics.forEachIndexed { index, metric ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = metric.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            letterSpacing = 1.1.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = ChampagneGoldText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = metric.value,
                        style = NumericMediumStyle.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = metric.valueColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    if (!metric.caption.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = metric.caption,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                if (index < metrics.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(36.dp)
                            .background(HairlineBorder),
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
    }
}

/**
 * Primary Action Row: Full-width solid matte gold pill CTA button (border-radius: 999px) with crisp white text,
 * paired with an optional 1dp lavender-outlined rounded-square filter icon button beside it.
 */
@Composable
fun PrimaryPillActionRow(
    actionText: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionIcon: ImageVector = Icons.Outlined.Add,
    actionTestTag: String? = null,
    filterActive: Boolean = false,
    onFilterClick: (() -> Unit)? = null,
    filterIcon: ImageVector = Icons.Outlined.Tune,
    filterContentDescription: String = "Filter",
    filterTestTag: String? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val pillShape = CircleShape
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .weight(1f)
                .then(if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier)
                .heightIn(min = 48.dp)
                .clip(pillShape)
                .background(ChampagneGold)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = PureSurface),
                    onClick = onActionClick,
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = actionIcon,
                    contentDescription = null,
                    tint = PureSurface,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                    ),
                    color = PureSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (onFilterClick != null) {
            EditorialIconButton(
                icon = filterIcon,
                contentDescription = filterContentDescription,
                onClick = onFilterClick,
                isActive = filterActive,
                showBadge = filterActive,
                size = 48.dp,
                modifier = if (filterTestTag != null) Modifier.testTag(filterTestTag) else Modifier,
            )
        }
    }
}

enum class EditorialButtonStyle {
    LAVENDER_PRIMARY,
    CHAMPAGNE_PRIMARY,
    OUTLINED_SECONDARY,
    IVORY_GOLD,
}

/**
 * Flat Editorial pill button (zero drop shadows):
 * - Primary (CHAMPAGNE_PRIMARY / IVORY_GOLD): Solid matte gold pill (#C8A028) with crisp white text
 * - Secondary (LAVENDER_PRIMARY / OUTLINED_SECONDARY): Flat pure white pill with 1dp lavender outline (#A699D8)
 */
@Composable
fun EditorialButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: EditorialButtonStyle = EditorialButtonStyle.CHAMPAGNE_PRIMARY,
    enabled: Boolean = true,
) {
    val shape = CircleShape
    val interactionSource = remember { MutableInteractionSource() }

    val isSolidGold = style == EditorialButtonStyle.CHAMPAGNE_PRIMARY || style == EditorialButtonStyle.IVORY_GOLD
    val containerColor = when {
        !enabled -> PureSurface
        isSolidGold -> ChampagneGold
        else -> PureSurface
    }
    val borderColor = when {
        !enabled -> HairlineBorder
        isSolidGold -> ChampagneGold
        else -> LavenderAccent
    }
    val contentColor = when {
        !enabled -> TextMuted
        isSolidGold -> PureSurface
        else -> TextPrimary
    }
    val iconTint = when {
        !enabled -> TextMuted
        isSolidGold -> PureSurface
        else -> LavenderAccent
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = if (isSolidGold) PureSurface else HairlineBorder),
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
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
                    tint = iconTint,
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
 * 1dp lavender-outlined rounded-square (12dp) icon control on pure white with minimalist line icon.
 * Strictly zero shadows.
 */
@Composable
fun EditorialIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LavenderAccent,
    isActive: Boolean = false,
    showBadge: Boolean = false,
    size: Dp = 38.dp,
) {
    val shape = RoundedCornerShape(12.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val borderColor = if (isActive) ChampagneGold else LavenderAccent
    val iconTint = when {
        tint != LavenderAccent && tint != TextPrimary -> tint
        isActive -> ChampagneGold
        else -> LavenderAccent
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(shape)
            .background(PureSurface)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = HairlineBorder),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(18.dp),
        )
        if (showBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(ChampagneGold)
            )
        }
    }
}

data class EditorialNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val testTag: String,
)

/**
 * Completely flat pure white (#FFFFFF) bottom navigation bar separated by a single 1dp
 * lavender-tinted hairline top border (#ECEAF6). Active icon & label in matte gold (#C8A028);
 * inactive icons & labels in muted cool gray (#7A7A85). Respects system navigationBarsPadding().
 */
@Composable
fun EditorialBottomNavigation(
    items: List<EditorialNavItem>,
    selectedRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(PureSurface)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val isSelected = selectedRoute == item.route
                    val tintColor by animateColorAsState(
                        targetValue = if (isSelected) ChampagneGold else TextSecondary,
                        animationSpec = spring(),
                        label = "flatNavTint",
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag(item.testTag)
                            .minimumInteractiveComponentSize()
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(color = HairlineBorder),
                                onClick = { onSelect(item.route) },
                            )
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = item.icon, // Minimalist line icons
                            contentDescription = item.label,
                            tint = tintColor,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                letterSpacing = 0.3.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = tintColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Flat 1dp bordered rounded input (14dp radius) on pure white (#FFFFFF) with generous padding
 * and crisp bold tabular numerals.
 */
@Composable
fun EditorialInputField(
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
        if (label.isNotBlank()) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.9.sp,
                ),
                color = ChampagneGoldText,
                modifier = Modifier.padding(start = 2.dp, bottom = 6.dp),
            )
        }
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
                        color = ChampagneGoldText,
                    )
                }
            },
            suffix = unitSuffix?.let {
                {
                    Text(
                        text = it,
                        style = NumericSmallStyle,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium,
                    )
                }
            },
            leadingIcon = leadingIcon?.let {
                {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = LavenderAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            },
            trailingIcon = trailingContent,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PureSurface,
                unfocusedContainerColor = PureSurface,
                disabledContainerColor = PureSurface,
                errorContainerColor = PureSurface,
                focusedBorderColor = LavenderAccent,
                unfocusedBorderColor = HairlineBorder,
                errorBorderColor = StatusNegative,
                cursorColor = ChampagneGold,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
            ),
        )
        if (errorText != null) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = StatusNegative,
                modifier = Modifier.padding(start = 2.dp, top = 4.dp),
            )
        }
    }
}

/**
 * Flat Editorial List Row — ZERO heavy boxes or shadows.
 * Features a 38dp 1px lavender-outlined rounded-square (12dp) line icon on the left,
 * crisp charcoal title + muted gray metadata in the middle, right-aligned tabular numbers,
 * and a subtle 1dp #ECEAF6 hairline divider underneath.
 */
@Composable
fun EditorialTransactionRow(
    title: String,
    subtitle: String,
    dateText: String,
    primaryAmount: String,
    secondaryAmount: String? = null,
    icon: ImageVector,
    amountColor: Color = TextPrimary,
    statusLabel: String? = null,
    @Suppress("UNUSED_PARAMETER") isGoldAccent: Boolean = false,
    showDivider: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val clickMod = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = HairlineBorder),
                onClick = onClick,
            )
    } else {
        Modifier
    }

    Column(modifier = modifier.fillMaxWidth().background(PureSurface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(clickMod)
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LavenderOutlineIconBox(
                icon = icon,
                size = 38.dp,
                iconSize = 18.dp,
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!statusLabel.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusBadge(label = statusLabel)
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "$subtitle · $dateText",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = primaryAmount,
                    style = NumericSmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                    color = amountColor,
                    maxLines = 1,
                )
                if (!secondaryAmount.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = secondaryAmount,
                        style = NumericSmallStyle.copy(fontSize = 12.sp),
                        color = ChampagneGoldText,
                        maxLines = 1,
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
        }
    }
}

/**
 * Flat pure white pill filter chip with 1dp matte gold (selected) or hairline lavender (unselected) border.
 */
@Composable
fun EditorialSelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    goldTone: Boolean = false,
) {
    val shape = CircleShape
    val bg = if (selected && goldTone) ChampagneGold else PureSurface
    val border = when {
        selected && goldTone -> ChampagneGold
        selected -> ChampagneGold
        else -> HairlineBorder
    }
    val textColor = when {
        selected && goldTone -> PureSurface
        selected -> ChampagneGoldText
        else -> TextSecondary
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/**
 * Flat editorial pill segmented toggle on pure white with thin 1dp #ECEAF6 outline.
 */
@Composable
fun EditorialSegmentedTabs(
    tabs: List<Pair<String, String>>, // label to testTag
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(PureSurface)
            .border(1.dp, HairlineBorder, CircleShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEachIndexed { idx, (label, tag) ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .testTag(tag)
                    .clip(CircleShape)
                    .background(if (selected) ChampagneGold else PureSurface)
                    .clickable { onSelect(idx) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (selected) PureSurface else TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Flat progressive disclosure row separated by clean hairline rules.
 */
@Composable
fun ProgressiveDisclosureSection(
    expanded: Boolean,
    onToggle: () -> Unit,
    collapsedLabel: String,
    expandedLabel: String = "Hide additional details",
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(PureSurface)
                .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                .clickable(onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (expanded) expandedLabel else collapsedLabel,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = null,
                tint = LavenderAccent,
                modifier = Modifier.size(18.dp),
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        }
    }
}

@Composable
fun StatusBadge(
    label: String,
    modifier: Modifier = Modifier,
) {
    val upper = label.uppercase()
    val (border, fg) = when (upper) {
        "REVERSED", "CANCELLED", "OVERDUE", "DUE" -> StatusNegative.copy(alpha = 0.45f) to StatusNegative
        "SOLD", "COMPLETED", "SETTLED", "AVAILABLE", "ADVANCE" -> StatusPositive.copy(alpha = 0.45f) to StatusPositive
        "RESERVED", "REPAIR", "PENDING", "OLD_GOLD", "OLD GOLD", "PENDING_INSPECTION", "GOLD DUE" -> ChampagneGold to ChampagneGoldText
        else -> LavenderAccent to LavenderInk
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(PureSurface)
            .border(1.dp, border, CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = label.replace('_', ' ').uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.7.sp),
            color = fg,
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
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = ChampagneGoldText,
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = LavenderAccent,
                modifier = Modifier
                    .clip(CircleShape)
                    .border(1.dp, HairlineBorder, CircleShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
fun EmptyEditorialState(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LavenderOutlineIconBox(
            icon = icon,
            size = 48.dp,
            iconSize = 22.dp,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(18.dp))
            EditorialButton(
                text = actionLabel,
                onClick = onAction,
                style = EditorialButtonStyle.CHAMPAGNE_PRIMARY,
            )
        }
    }
}
