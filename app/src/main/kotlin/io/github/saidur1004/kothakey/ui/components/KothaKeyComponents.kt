package io.github.saidur1004.kothakey.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import io.github.saidur1004.kothakey.R
import io.github.saidur1004.kothakey.core.design.AppThemeMode
import io.github.saidur1004.kothakey.ui.theme.LocalKothaKeyAppColors

enum class KothaKeyPillTone {
    SUCCESS,
    WARNING,
    INFO,
    DANGER,
    NEUTRAL,
}

enum class KothaKeyButtonVariant {
    PRIMARY,
    SECONDARY,
    DANGER,
}

/**
 * Shared responsive container:
 * - Phone (`maxWidth < 600.dp`): single column with 16.dp horizontal padding.
 * - Tablet / Landscape (`maxWidth >= 600.dp`): centered container capped at 840.dp,
 *   passing `isExpandedLayout = true` so callers can render a 2-column layout.
 */
@Composable
fun ResponsiveScreenContainer(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    maxContentWidth: Dp = 840.dp,
    content: @Composable (isExpandedLayout: Boolean) -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isExpanded = maxWidth >= 600.dp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isExpanded) Modifier.widthIn(max = maxContentWidth) else Modifier)
                .padding(horizontal = horizontalPadding),
        ) {
            content(isExpanded)
        }
    }
}

/**
 * Shared Companion App header using the real HD launcher logo asset, overflow-safe
 * title/subtitle handling (including long "কথাকী (KothaKey)" at fontScale 1.5),
 * compact Offline trust badge, EN/বাংলা language pill, and optional App Theme switcher.
 */
@Composable
fun KothaKeyAppHeader(
    appTitle: String,
    subtitle: String,
    offlineBadgeLabel: String,
    languageToggleLabel: String,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier,
    appThemeMode: AppThemeMode? = null,
    onCycleAppThemeMode: (() -> Unit)? = null,
) {
    val colors = LocalKothaKeyAppColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_kothakey_logo),
            contentDescription = appTitle,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp)),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = appTitle,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("kothakey_header_title"),
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            KothaKeyStatusPill(
                label = offlineBadgeLabel,
                tone = KothaKeyPillTone.SUCCESS,
                leadingSymbol = "✓",
            )
            if (appThemeMode != null && onCycleAppThemeMode != null) {
                val modeSymbol = when (appThemeMode) {
                    AppThemeMode.SYSTEM -> "◐"
                    AppThemeMode.LIGHT -> "☀"
                    AppThemeMode.DARK -> "☾"
                }
                Surface(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onCycleAppThemeMode)
                        .testTag("kothakey_theme_mode_toggle"),
                    shape = RoundedCornerShape(999.dp),
                    color = colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.borderHairline),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = modeSymbol,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
            Surface(
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onToggleLanguage)
                    .testTag("kothakey_language_toggle"),
                shape = RoundedCornerShape(999.dp),
                color = colors.surfaceMuted,
                border = BorderStroke(1.dp, colors.borderHairline),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = languageToggleLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Single-language 4-tab segmented pill bar (`Try/টাইপ`, `Themes/থিম`,
 * `Typing/সেটিংস`, `Saved/সেভ করা`) — strictly one language at a time,
 * never dual-slashed.
 */
@Composable
fun KothaKeySegmentedTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKothaKeyAppColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.borderHairline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tabs.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                // Proportional weight gives wider multi-word labels like "সেভ করা" breathing room
                // so they never wrap or clip even at 360dp width + fontScale 1.5x.
                val tabWeight = when {
                    label.length >= 7 -> 1.32f
                    label.length >= 6 -> 1.15f
                    label.length <= 3 -> 0.86f
                    else -> 1.0f
                }
                Surface(
                    modifier = Modifier
                        .weight(tabWeight)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .semantics { selected = isSelected }
                        .clickable { onSelectTab(index) }
                        .testTag("kothakey_tab_$index"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) colors.primaryContainer else Color.Transparent,
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) colors.onPrimaryContainer else colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Flat tonal section card with subtle 1.dp hairline outline and optional header slot.
 */
@Composable
fun KothaKeySectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.borderHairline),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (title != null || subtitle != null || trailing != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (title != null) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                        }
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    trailing?.invoke()
                }
            }
            content()
        }
    }
}

/**
 * Accessible switch row guaranteeing >= 52.dp minimum touch target height and full-row toggle.
 */
@Composable
fun KothaKeySettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val colors = LocalKothaKeyAppColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) colors.textPrimary else colors.textSecondary,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null, // Handled by full-row toggleable for >= 52dp target
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.surfaceCard,
                uncheckedTrackColor = colors.surfaceMuted,
                uncheckedBorderColor = colors.borderHairline,
            ),
        )
    }
}

/**
 * Semantic flat tonal status pill (Success / Warning / Info / Danger / Neutral).
 */
@Composable
fun KothaKeyStatusPill(
    label: String,
    tone: KothaKeyPillTone,
    modifier: Modifier = Modifier,
    leadingSymbol: String? = null,
) {
    val colors = LocalKothaKeyAppColors.current
    val (bg, fg) = when (tone) {
        KothaKeyPillTone.SUCCESS -> colors.statusSuccessBg to colors.statusSuccess
        KothaKeyPillTone.WARNING -> colors.statusWarningBg to colors.statusWarning
        KothaKeyPillTone.INFO -> colors.primaryContainer to colors.onPrimaryContainer
        KothaKeyPillTone.DANGER -> colors.dangerBg to colors.danger
        KothaKeyPillTone.NEUTRAL -> colors.surfaceMuted to colors.textSecondary
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (leadingSymbol != null) {
                Text(
                    text = leadingSymbol,
                    style = MaterialTheme.typography.labelSmall,
                    color = fg,
                    maxLines = 1,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Primary, Secondary (Outlined), or Danger action button with >= 48.dp touch target height
 * and wrap-safe label at large system font scales.
 */
@Composable
fun KothaKeyActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KothaKeyButtonVariant = KothaKeyButtonVariant.PRIMARY,
    enabled: Boolean = true,
    pillShape: Boolean = false,
) {
    val colors = LocalKothaKeyAppColors.current
    val shape = if (pillShape) RoundedCornerShape(999.dp) else RoundedCornerShape(12.dp)
    val contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)

    when (variant) {
        KothaKeyButtonVariant.PRIMARY -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                shape = shape,
                contentPadding = contentPadding,
                modifier = modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                ),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }

        KothaKeyButtonVariant.SECONDARY -> {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                shape = shape,
                contentPadding = contentPadding,
                border = BorderStroke(1.dp, colors.borderHairline),
                modifier = modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colors.surfaceCard,
                    contentColor = colors.textPrimary,
                ),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }

        KothaKeyButtonVariant.DANGER -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                shape = shape,
                contentPadding = contentPadding,
                modifier = modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.danger,
                    contentColor = Color(0xFFF8FAFF),
                ),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Reusable Material 3 confirmation modal supporting destructive & neutral confirmations,
 * circular tinted badge, pill buttons, and fontScale 0.85–1.5 wrap safety.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KothaKeyConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = true,
    badgeSymbol: String = if (isDestructive) "!" else "i",
) {
    val colors = LocalKothaKeyAppColors.current
    val badgeBg = if (isDestructive) colors.dangerBg else colors.primaryContainer
    val badgeFg = if (isDestructive) colors.danger else colors.onPrimaryContainer

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .testTag("kothakey_confirm_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceCard,
            border = BorderStroke(1.dp, colors.borderHairline),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeSymbol,
                        style = MaterialTheme.typography.titleMedium,
                        color = badgeFg,
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )

                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )

                Spacer(Modifier.size(4.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KothaKeyActionButton(
                        label = cancelLabel,
                        onClick = onDismiss,
                        variant = KothaKeyButtonVariant.SECONDARY,
                        pillShape = true,
                        modifier = Modifier.testTag("kothakey_dialog_cancel"),
                    )
                    KothaKeyActionButton(
                        label = confirmLabel,
                        onClick = onConfirm,
                        variant = if (isDestructive) KothaKeyButtonVariant.DANGER else KothaKeyButtonVariant.PRIMARY,
                        pillShape = true,
                        modifier = Modifier.testTag("kothakey_dialog_confirm"),
                    )
                }
            }
        }
    }
}
