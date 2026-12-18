package git.imnathanzero.royalerecomp

import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

internal val ActionButtonShape = RoundedCornerShape(999.dp)
internal val ActionButtonPressedShape = RoundedCornerShape(14.dp)

enum class StatusTone { READY, WORKING, WARNING }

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

fun segmentedCardShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(20.dp)
    index <= 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    index >= count - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    else -> RoundedCornerShape(4.dp)
}

@Composable
fun ScreenTitle(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .padding(start = 4.dp, top = 8.dp, bottom = 12.dp)
            .semantics { heading() }
    )
}

@Composable
fun SectionHeader(
    text: String,
    topPadding: Dp = 18.dp,
    bottomPadding: Dp = 8.dp
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = 6.dp, top = topPadding, bottom = bottomPadding)
            .semantics { heading() }
    )
}

@Composable
fun StatusPill(
    text: String,
    tone: StatusTone,
    modifier: Modifier = Modifier
) {
    val ext = LocalP5rColors.current
    val (bg, fg) = when (tone) {
        StatusTone.READY -> ext.readyBg to ext.readyFg
        StatusTone.WORKING -> ext.infoBg to ext.infoFg
        StatusTone.WARNING -> ext.warnBg to ext.warnFg
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    enabled: Boolean = true,
    scale: Float = 1f,
    onCheckedChange: ((Boolean) -> Unit)? = null
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = if (scale == 1f) Modifier else Modifier.scale(scale),
        thumbContent = {
            Icon(
                imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize)
            )
        }
    )
}

@Composable
fun SegmentedSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    index: Int,
    count: Int,
    minHeight: Dp = 64.dp,
    verticalPadding: Dp = 12.dp,
    horizontalPadding: Dp = 16.dp,
    switchScale: Float = 1f,
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = LocalP5rColors.current
    val shape = segmentedCardShape(index, count)
    val titleColor = if (enabled) MaterialTheme.colorScheme.onSurface else ext.disabledText
    val subColor = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else ext.disabledText
    val iconTint = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else ext.disabledText

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeight)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = subColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            ExpressiveSwitch(
                checked = checked,
                enabled = enabled,
                scale = switchScale,
                onCheckedChange = null
            )
        }
    }
}

@Composable
fun SegmentedDropdownRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    labels: List<String>,
    selectedIndex: Int,
    enabled: Boolean = true,
    index: Int,
    count: Int,
    onSelect: (Int) -> Unit
) {
    val ext = LocalP5rColors.current
    val shape = segmentedCardShape(index, count)
    var expanded by remember { mutableStateOf(false) }
    val titleColor = if (enabled) MaterialTheme.colorScheme.onSurface else ext.disabledText
    val subColor = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else ext.disabledText
    val iconTint = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else ext.disabledText
    val displaySubtitle = subtitle ?: labels.getOrElse(selectedIndex) { "" }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(enabled = enabled) { expanded = true }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (displaySubtitle.isNotBlank()) {
                    Text(
                        text = displaySubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = subColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Box(contentAlignment = Alignment.TopEnd) {
                Spacer(Modifier.size(1.dp))
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    offset = DpOffset(x = 0.dp, y = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    labels.forEachIndexed { idx, label ->
                        val selected = idx == selectedIndex
                        Box(
                            modifier = Modifier
                                .widthIn(min = 196.dp, max = 280.dp)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .clickable(role = Role.RadioButton) {
                                    onSelect(idx)
                                    expanded = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SegmentedActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    primaryLabel: String? = null,
    onPrimaryClick: (() -> Unit)? = null,
    primaryEnabled: Boolean = true,
    primaryOutlined: Boolean = false,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    secondaryEnabled: Boolean = true,
    showChevron: Boolean = false,
    onRowClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    index: Int,
    count: Int,
    minHeight: Dp = 64.dp,
    verticalPadding: Dp = 12.dp,
    horizontalPadding: Dp = 16.dp
) {
    val ext = LocalP5rColors.current
    val shape = segmentedCardShape(index, count)
    val titleColor = if (enabled) MaterialTheme.colorScheme.onSurface else ext.disabledText
    val subColor = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else ext.disabledText
    val iconTint = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else ext.disabledText

    val clickMod = if (onRowClick != null) {
        Modifier.clickable(enabled = enabled) { onRowClick() }
    } else {
        Modifier
    }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(clickMod)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeight)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = subColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            if (secondaryLabel != null && onSecondaryClick != null) {
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onSecondaryClick,
                    enabled = enabled && secondaryEnabled,
                    shape = ActionButtonShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text(
                        text = secondaryLabel,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }
            if (primaryLabel != null && onPrimaryClick != null) {
                Spacer(Modifier.width(8.dp))
                if (primaryOutlined) {
                    OutlinedButton(
                        onClick = onPrimaryClick,
                        enabled = enabled && primaryEnabled,
                        shape = ActionButtonShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text(
                            text = primaryLabel,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = onPrimaryClick,
                        enabled = enabled && primaryEnabled,
                        shape = ActionButtonShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text(
                            text = primaryLabel,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
            } else if (showChevron || onRowClick != null) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun SegmentedModRow(
    mod: ModManager.ModItem,
    priorityRank: Int,
    index: Int,
    count: Int,
    enabled: Boolean,
    warningText: String?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onOpenDetails: (() -> Unit)? = null,
    rowModifier: Modifier = Modifier,
    dragHandleModifier: Modifier = Modifier,
    isDragging: Boolean = false
) {
    val ext = LocalP5rColors.current
    val shape = if (isDragging) RoundedCornerShape(16.dp) else segmentedCardShape(index, count)
    var showMenu by remember { mutableStateOf(false) }

    val metaLine = remember(mod.displayName, mod.id, mod.version, mod.author) {
        val ver = mod.version.trim().takeIf { it.isNotEmpty() }?.let {
            if (it.startsWith("v", ignoreCase = true)) it else "v$it"
        }
        val auth = mod.author.trim().takeIf {
            it.isNotEmpty() && !it.equals(mod.displayName, ignoreCase = true) && !it.equals(mod.id, ignoreCase = true)
        }
        when {
            ver != null && auth != null -> "$ver by $auth"
            ver != null -> ver
            auth != null -> "by $auth"
            else -> null
        }
    }

    val countsLine = remember(mod.looseCpkFiles, mod.romfsFiles, mod.exefsPatches) {
        buildList {
            if (mod.looseCpkFiles > 0) add("${mod.looseCpkFiles} CPK ${if (mod.looseCpkFiles == 1) "file" else "files"}")
            if (mod.romfsFiles > 0) add("${mod.romfsFiles} RomFS")
            if (mod.exefsPatches > 0) add("${mod.exefsPatches} ExeFS")
        }.ifEmpty { listOf("No mod files") }.joinToString(" · ")
    }

    Surface(
        shape = shape,
        color = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        modifier = rowModifier
            .fillMaxWidth()
            .clip(shape)
            .alpha(if (mod.enabled) 1f else 0.72f)
            .combinedClickable(
                enabled = enabled,
                onClick = { onOpenDetails?.invoke() ?: onToggle(!mod.enabled) },
                onLongClick = { if (canMoveUp || canMoveDown) showMenu = true }
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .padding(start = 6.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .then(dragHandleModifier)
                    .clickable(enabled = enabled && (canMoveUp || canMoveDown)) { showMenu = true }
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = "Reorder",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    DropdownMenuItem(
                        text = { Text("Move up") },
                        leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                        enabled = canMoveUp,
                        onClick = {
                            showMenu = false
                            onMoveUp()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Move down") },
                        leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                        enabled = canMoveDown,
                        onClick = {
                            showMenu = false
                            onMoveDown()
                        }
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "#$priorityRank ${mod.displayName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (metaLine != null) {
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = countsLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!warningText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ext.warnBg
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = ext.warnFg,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = warningText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.warnFg,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            ExpressiveSwitch(
                checked = mod.enabled,
                enabled = enabled,
                onCheckedChange = onToggle
            )
        }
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

    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        interactionSource = interactionSource,
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.onSurface,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            indicatorColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        icon = {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = null
            )
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressivePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    val ext = LocalP5rColors.current
    val horizontalPad = if (compact) 14.dp else 20.dp
    val verticalPad = if (compact) 8.dp else 12.dp
    val minHeight = if (compact) 40.dp else 48.dp
    Button(
        onClick = onClick,
        enabled = enabled,
        shapes = ButtonDefaults.shapes(
            shape = ActionButtonShape,
            pressedShape = ActionButtonPressedShape
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = ext.vividPrimary,
            contentColor = ext.onVividPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            disabledContentColor = ext.disabledText
        ),
        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = verticalPad),
        modifier = modifier.heightIn(min = minHeight)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BusyDialog(message: String) {
    AlertDialog(
        onDismissRequest = {},
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Working…") },
        text = { Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        confirmButton = {}
    )
}
