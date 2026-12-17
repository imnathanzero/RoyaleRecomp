package git.imnathanzero.royalerecomp

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch

enum class StatusTone {
    READY,
    WORKING,
    WARNING
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
}

fun segmentedCardShape(index: Int, count: Int): Shape {
    val outer = 16.dp
    val inner = 4.dp
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom
    )
}

@Composable
fun SectionSubheading(
    text: String,
    modifier: Modifier = Modifier,
    topPadding: Dp = 16.dp
) {
    val ext = LocalP5rColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .padding(start = 2.dp, top = topPadding, bottom = 6.dp)
            .semantics { heading() }
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(ext.vividPrimary)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    tone: StatusTone,
    modifier: Modifier = Modifier
) {
    val ext = LocalP5rColors.current
    val (bg, fg, icon) = when (tone) {
        StatusTone.READY -> Triple(ext.readyBg, ext.readyFg, Icons.Rounded.CheckCircle)
        StatusTone.WORKING -> Triple(ext.infoBg, ext.infoFg, Icons.Rounded.Autorenew)
        StatusTone.WARNING -> Triple(ext.warnBg, ext.warnFg, Icons.Rounded.WarningAmber)
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SegmentedItemCard(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = segmentedCardShape(index, count),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            content = content
        )
    }
}

@Composable
fun SwitchSettingCard(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    index: Int,
    count: Int,
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = LocalP5rColors.current
    Surface(
        shape = segmentedCardShape(index, count),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(segmentedCardShape(index, count))
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else ext.disabledText
                )
                if (!subtitle.isNullOrEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else ext.disabledText
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                thumbContent = if (checked) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize)
                        )
                    }
                } else null
            )
        }
    }
}

@Composable
fun ConnectedChoiceCard(
    title: String,
    subtitle: String? = null,
    labels: List<String>,
    selectedIndex: Int,
    enabled: Boolean = true,
    index: Int,
    count: Int,
    columnsPerRow: Int? = null,
    onSelect: (Int) -> Unit
) {
    val ext = LocalP5rColors.current
    val borderColor = if (enabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
    val rows = remember(labels, columnsPerRow) {
        val indexed = labels.withIndex().toList()
        if (columnsPerRow != null && columnsPerRow > 0 && indexed.size > columnsPerRow) {
            indexed.chunked(columnsPerRow)
        } else {
            listOf(indexed)
        }
    }
    val minBtnHeight = if (rows.size > 1) 56.dp else 48.dp
    SegmentedItemCard(index = index, count = count) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else ext.disabledText
        )
        if (!subtitle.isNullOrEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else ext.disabledText
            )
        }
        Spacer(Modifier.height(8.dp))
        rows.forEachIndexed { rowIdx, rowItems ->
            if (rowIdx > 0) Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                rowItems.forEachIndexed { colIdx, item ->
                    val selected = item.index == selectedIndex
                    SegmentedButton(
                        selected = selected,
                        onClick = { if (enabled) onSelect(item.index) },
                        enabled = enabled,
                        shape = SegmentedButtonDefaults.itemShape(
                            index = colIdx,
                            count = rowItems.size,
                            baseShape = RoundedCornerShape(12.dp)
                        ),
                        border = SegmentedButtonDefaults.borderStroke(color = borderColor),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            activeBorderColor = borderColor,
                            inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                            inactiveBorderColor = borderColor,
                            disabledActiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            disabledActiveContentColor = ext.disabledText,
                            disabledActiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            disabledInactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            disabledInactiveContentColor = ext.disabledText,
                            disabledInactiveBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        icon = {},
                        modifier = Modifier.heightIn(min = minBtnHeight)
                    ) {
                        Text(
                            text = item.value,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickerSettingCard(
    title: String,
    labels: List<String>,
    selectedIndex: Int,
    enabled: Boolean = true,
    index: Int,
    count: Int,
    onSelect: (Int) -> Unit
) {
    val ext = LocalP5rColors.current
    var expanded by remember { mutableStateOf(false) }
    val currentLabel = labels.getOrElse(selectedIndex) { labels.firstOrNull().orEmpty() }

    SegmentedItemCard(index = index, count = count) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else ext.disabledText
        )
        Spacer(Modifier.height(8.dp))
        ExposedDropdownMenuBox(
            expanded = expanded && enabled,
            onExpandedChange = { if (enabled) expanded = it },
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (enabled) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        expanded && enabled -> MaterialTheme.colorScheme.primary
                        enabled -> MaterialTheme.colorScheme.outlineVariant
                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = enabled)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = currentLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (enabled) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            ext.disabledText
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled)
                }
            }
            ExposedDropdownMenu(
                expanded = expanded && enabled,
                onDismissRequest = { expanded = false },
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                labels.forEachIndexed { i, label ->
                    val isSelected = i == selectedIndex
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                Color.Transparent
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        onSelect(i)
                                        expanded = false
                                    }
                                )
                                .heightIn(min = 48.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

val ActionButtonShape = RoundedCornerShape(14.dp)
val ActionButtonPressedShape = RoundedCornerShape(8.dp)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ActionItemContent(
    title: String,
    subtitle: String? = null,
    primaryLabel: String,
    primaryEnabled: Boolean = true,
    primaryTonal: Boolean = true,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String? = null,
    secondaryEnabled: Boolean = true,
    onSecondaryClick: (() -> Unit)? = null,
    inlineActions: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ext = LocalP5rColors.current
    val buttonShapes = ButtonDefaults.shapes(
        shape = ActionButtonShape,
        pressedShape = ActionButtonPressedShape
    )
    val compactPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
    val hasSecondary = secondaryLabel != null && onSecondaryClick != null

    @Composable
    fun PrimaryBtn(btnModifier: Modifier, compact: Boolean) {
        if (primaryTonal) {
            FilledTonalButton(
                onClick = onPrimaryClick,
                enabled = primaryEnabled,
                shapes = buttonShapes,
                contentPadding = if (compact) compactPadding else ButtonDefaults.ContentPadding,
                modifier = btnModifier.heightIn(min = 48.dp)
            ) {
                Text(primaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
            OutlinedButton(
                onClick = onPrimaryClick,
                enabled = primaryEnabled,
                shapes = buttonShapes,
                contentPadding = if (compact) compactPadding else ButtonDefaults.ContentPadding,
                border = BorderStroke(
                    1.dp,
                    if (primaryEnabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = btnModifier.heightIn(min = 48.dp)
            ) {
                Text(primaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    @Composable
    fun SecondaryBtn(btnModifier: Modifier, compact: Boolean) {
        val label = secondaryLabel ?: return
        val onClick = onSecondaryClick ?: return
        OutlinedButton(
            onClick = onClick,
            enabled = secondaryEnabled,
            shapes = buttonShapes,
            contentPadding = if (compact) compactPadding else ButtonDefaults.ContentPadding,
            border = BorderStroke(
                1.dp,
                if (secondaryEnabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = btnModifier.heightIn(min = 48.dp)
        ) {
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    @Composable
    fun TitleBlock(blockModifier: Modifier) {
        Column(modifier = blockModifier) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (primaryEnabled || (hasSecondary && secondaryEnabled)) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    ext.disabledText
                }
            )
            if (!subtitle.isNullOrEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (!inlineActions) {
        Column(modifier = modifier.fillMaxWidth()) {
            TitleBlock(Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PrimaryBtn(Modifier.weight(1f), compact = false)
                if (hasSecondary) {
                    SecondaryBtn(Modifier.weight(1f), compact = false)
                }
            }
        }
    } else {
        BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            val placeTrailing = !hasSecondary || maxWidth >= 440.dp
            if (placeTrailing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TitleBlock(Modifier.weight(1f))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PrimaryBtn(Modifier, compact = true)
                        if (hasSecondary) {
                            SecondaryBtn(Modifier, compact = true)
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TitleBlock(Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PrimaryBtn(Modifier, compact = true)
                        if (hasSecondary) {
                            SecondaryBtn(Modifier, compact = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActionItemCard(
    title: String,
    subtitle: String? = null,
    primaryLabel: String,
    primaryEnabled: Boolean = true,
    primaryTonal: Boolean = true,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String? = null,
    secondaryEnabled: Boolean = true,
    onSecondaryClick: (() -> Unit)? = null,
    inlineActions: Boolean = false,
    index: Int,
    count: Int
) {
    SegmentedItemCard(index = index, count = count) {
        ActionItemContent(
            title = title,
            subtitle = subtitle,
            primaryLabel = primaryLabel,
            primaryEnabled = primaryEnabled,
            primaryTonal = primaryTonal,
            onPrimaryClick = onPrimaryClick,
            secondaryLabel = secondaryLabel,
            secondaryEnabled = secondaryEnabled,
            onSecondaryClick = onSecondaryClick,
            inlineActions = inlineActions
        )
    }
}

@Composable
fun RowScope.PillClippedNavBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    label: String,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pillScale = remember { Animatable(if (selected) 1f else 0.65f) }
    val pressAlpha = remember { Animatable(0f) }
    val pressProgress = remember { Animatable(0f) }
    val rippleTint = MaterialTheme.colorScheme.onSurface

    LaunchedEffect(selected, reducedMotion) {
        if (selected) {
            if (reducedMotion) {
                pillScale.snapTo(1f)
            } else {
                pillScale.snapTo(0.65f)
                pillScale.animateTo(1f, tween(durationMillis = 150, easing = FastOutSlowInEasing))
            }
        } else {
            pillScale.snapTo(0.65f)
        }
    }

    LaunchedEffect(isPressed, reducedMotion) {
        if (isPressed) {
            if (reducedMotion) {
                pressProgress.snapTo(1f)
                pressAlpha.snapTo(0.14f)
            } else {
                pressProgress.snapTo(0.25f)
                launch { pressAlpha.animateTo(0.16f, tween(durationMillis = 70)) }
                launch { pressProgress.animateTo(1f, tween(durationMillis = 180, easing = FastOutSlowInEasing)) }
            }
        } else {
            if (reducedMotion) {
                pressAlpha.snapTo(0f)
            } else {
                pressAlpha.animateTo(0f, tween(durationMillis = 160))
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .weight(1f)
            .defaultMinSize(minHeight = 80.dp)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = null
            )
            .padding(vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 64.dp, height = 32.dp)
                .clip(CircleShape)
                .drawWithContent {
                    drawContent()
                    val alpha = pressAlpha.value
                    if (alpha > 0.004f) {
                        val pillPath = Path().apply {
                            val r = size.height / 2f
                            addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r, r)))
                        }
                        clipPath(pillPath) {
                            drawCircle(
                                color = rippleTint.copy(alpha = alpha),
                                radius = size.width * 0.65f * pressProgress.value,
                                center = center
                            )
                        }
                    }
                }
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { scaleX = pillScale.value }
                        .background(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = CircleShape
                        )
                )
            }
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressivePrimaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ext = LocalP5rColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shapes = ButtonDefaults.shapes(
            shape = RoundedCornerShape(if (compact) 14.dp else 16.dp),
            pressedShape = ActionButtonPressedShape
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = ext.vividPrimary,
            contentColor = ext.onVividPrimary
        ),
        contentPadding = if (compact) {
            PaddingValues(horizontal = 16.dp, vertical = 10.dp)
        } else {
            PaddingValues(horizontal = 24.dp, vertical = 14.dp)
        },
        modifier = modifier.heightIn(min = if (compact) 48.dp else 56.dp)
    ) {
        Text(
            text = text,
            style = (if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium)
                .copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ModPackageCard(
    mod: ModManager.ModItem,
    priorityRank: Int,
    index: Int,
    count: Int,
    enabled: Boolean,
    pendingReload: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val ext = LocalP5rColors.current
    val meta = mod.metaLine()
    SegmentedItemCard(index = index, count = count) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "#$priorityRank  ${mod.displayName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (enabled && mod.enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            ext.disabledText
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    when {
                        !mod.enabled -> Unit
                        mod.totalModFiles == 0 -> StatusPill(
                            text = "Empty",
                            tone = StatusTone.WARNING
                        )
                        mod.verifiedLoadedLastRun && !pendingReload -> StatusPill(
                            text = "Loaded",
                            tone = StatusTone.READY
                        )
                        else -> StatusPill(
                            text = "Active",
                            tone = StatusTone.WORKING
                        )
                    }
                }
                if (!meta.isNullOrEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = mod.summaryLine(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (mod.enabled) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        ext.disabledText
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (count > 1) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = enabled && canMoveUp,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Raise priority for ${mod.displayName}",
                        tint = if (enabled && canMoveUp) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            ext.disabledText.copy(alpha = 0.45f)
                        }
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = enabled && canMoveDown,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Lower priority for ${mod.displayName}",
                        tint = if (enabled && canMoveDown) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            ext.disabledText.copy(alpha = 0.45f)
                        }
                    )
                }
            }
            Switch(
                checked = mod.enabled,
                onCheckedChange = { if (enabled) onToggle(it) },
                enabled = enabled,
                thumbContent = if (mod.enabled) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize)
                        )
                    }
                } else null,
                modifier = Modifier.semantics {
                    contentDescription = if (mod.enabled) {
                        "Disable mod ${mod.displayName}"
                    } else {
                        "Enable mod ${mod.displayName}"
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BusyDialog(message: String) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                LoadingIndicator(modifier = Modifier.size(36.dp))
                Spacer(Modifier.width(18.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
