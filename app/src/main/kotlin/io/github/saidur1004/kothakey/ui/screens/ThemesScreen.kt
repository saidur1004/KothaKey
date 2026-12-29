package io.github.saidur1004.kothakey.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.saidur1004.kothakey.AppCopy
import io.github.saidur1004.kothakey.core.data.KeyboardConfig
import io.github.saidur1004.kothakey.core.design.AppThemeMode
import io.github.saidur1004.kothakey.core.design.DynamicThemeResolver
import io.github.saidur1004.kothakey.core.design.KeyShapeStyle
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
import io.github.saidur1004.kothakey.core.design.ThemeContrastHelper
import io.github.saidur1004.kothakey.ui.components.KothaKeyDigitFormatter
import io.github.saidur1004.kothakey.ui.components.KothaKeySectionCard
import io.github.saidur1004.kothakey.ui.components.KothaKeySettingSwitchRow
import io.github.saidur1004.kothakey.ui.theme.LocalKothaKeyAppColors
import kotlin.math.roundToInt

/**
 * Screen 2 (`Themes` / `থিম`):
 * - Clearly separates Companion App Appearance (`System | Light | Dark`) from Keyboard Theme Studio.
 * - Preserves all 6 keyboard theme presets (incl. Android 12+ Material You), live 10-key QWERTY
 *   preview synced 1:1 with `:core-design` / Canvas IME rendering, all 7 BG & 7 Accent swatches,
 *   `Key Borders` (preserving `Borderless -> Rounded` fix), Key Opacity, Key Spacing,
 *   Corner Radius, and Bangla/English Font Balance.
 */
@Composable
fun ThemesScreen(
    config: KeyboardConfig,
    copy: AppCopy,
    keyboardPalette: KothaKeyColorPalette,
    isExpandedLayout: Boolean,
    onSelectAppThemeMode: (AppThemeMode) -> Unit,
    onSelectKeyboardTheme: (KothaKeyThemeId) -> Unit,
    onUpdateConfig: ((KeyboardConfig) -> KeyboardConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isExpandedLayout) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AppAppearanceCard(
                copy = copy,
                selectedMode = config.appThemeMode,
                onSelectMode = onSelectAppThemeMode,
            )
            KeyboardStudioSectionHeader(
                copy = copy,
                onReset = { onUpdateConfig(::resetStudioOverrides) },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ThemePresetsCarouselCard(
                        copy = copy,
                        selectedThemeId = config.themeId,
                        onSelectTheme = onSelectKeyboardTheme,
                    )
                    LiveKeyboardPreviewCard(
                        config = config,
                        copy = copy,
                        keyboardPalette = keyboardPalette,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    StudioCustomizationCard(
                        config = config,
                        copy = copy,
                        keyboardPalette = keyboardPalette,
                        onUpdateConfig = onUpdateConfig,
                    )
                }
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AppAppearanceCard(
                copy = copy,
                selectedMode = config.appThemeMode,
                onSelectMode = onSelectAppThemeMode,
            )
            KeyboardStudioSectionHeader(
                copy = copy,
                onReset = { onUpdateConfig(::resetStudioOverrides) },
            )
            ThemePresetsCarouselCard(
                copy = copy,
                selectedThemeId = config.themeId,
                onSelectTheme = onSelectKeyboardTheme,
            )
            LiveKeyboardPreviewCard(
                config = config,
                copy = copy,
                keyboardPalette = keyboardPalette,
            )
            StudioCustomizationCard(
                config = config,
                copy = copy,
                keyboardPalette = keyboardPalette,
                onUpdateConfig = onUpdateConfig,
            )
        }
    }
}

private fun resetStudioOverrides(current: KeyboardConfig): KeyboardConfig = current.copy(
    customBgColorArgb = 0L,
    customAccentColorArgb = 0L,
    showKeyBorders = true,
    keyShapeStyle = if (current.keyShapeStyle == KeyShapeStyle.BORDERLESS) {
        KeyShapeStyle.ROUNDED
    } else {
        current.keyShapeStyle
    },
    keyOpacity = 1.0f,
    keyGapDp = 5.0f,
    customCornerRadiusDp = -1f,
    banglaFontScaleBalance = 1.0f,
)

@Composable
private fun AppAppearanceCard(
    copy: AppCopy,
    selectedMode: AppThemeMode,
    onSelectMode: (AppThemeMode) -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    val options = listOf(
        AppThemeMode.SYSTEM to copy.appModeSystem,
        AppThemeMode.LIGHT to copy.appModeLight,
        AppThemeMode.DARK to copy.appModeDark,
    )

    KothaKeySectionCard(
        title = copy.appAppearanceTitle,
        subtitle = copy.appAppearanceDesc,
        modifier = Modifier.testTag("themes_app_appearance_card"),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = colors.surfaceMuted,
            border = BorderStroke(1.dp, colors.borderHairline),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                options.forEach { (mode, label) ->
                    val isSelected = mode == selectedMode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .semantics { selected = isSelected }
                            .clickable { onSelectMode(mode) }
                            .testTag("themes_app_mode_${mode.name}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) colors.primaryContainer else Color.Transparent,
                        border = if (isSelected) BorderStroke(1.dp, colors.primary) else null,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) colors.onPrimaryContainer else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardStudioSectionHeader(
    copy: AppCopy,
    onReset: () -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = copy.studioHeaderTitle,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = copy.studioHeaderSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Surface(
            modifier = Modifier
                .heightIn(min = 38.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onReset)
                .testTag("themes_studio_reset_btn"),
            shape = RoundedCornerShape(10.dp),
            color = colors.primaryContainer,
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = copy.studioReset,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onPrimaryContainer,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ThemePresetsCarouselCard(
    copy: AppCopy,
    selectedThemeId: KothaKeyThemeId,
    onSelectTheme: (KothaKeyThemeId) -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    val context = LocalContext.current
    val presets = remember(context) {
        KothaKeyThemeId.entries.map { id ->
            id to DynamicThemeResolver.resolve(context = context, themeId = id)
        }
    }

    KothaKeySectionCard(
        title = copy.studioPresetsTitle,
        modifier = Modifier.testTag("themes_presets_card"),
    ) {
        LazyRow(
            modifier = Modifier.testTag("themes_presets_carousel"),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 4.dp),
        ) {
            items(presets, key = { it.first.name }) { (themeId, previewPalette) ->
                val isSelected = themeId == selectedThemeId
                val (displayName, displaySub) = studioThemeLabels(themeId, copy)

                Surface(
                    modifier = Modifier
                        .width(142.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTheme(themeId) }
                        .testTag("themes_preset_${themeId.name}"),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) colors.primary else colors.borderHairline,
                    ),
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(74.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        ) {
                            MiniKeyboardCanvas(
                                palette = previewPalette,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp),
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.primary,
                                    ) {
                                        Text(
                                            text = copy.badgeSelected,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onPrimary,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(7.dp))
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = displaySub,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full 10-key QWERTY live preview directly synchronized with `:core-design` [KothaKeyColorPalette]
 * and `:ime-service` Canvas rendering (colors, borders, opacity, gap, corner radius,
 * Bangla key hints, and Bangla/English optical font balance).
 */
@Composable
private fun LiveKeyboardPreviewCard(
    config: KeyboardConfig,
    copy: AppCopy,
    keyboardPalette: KothaKeyColorPalette,
) {
    val appColors = LocalKothaKeyAppColors.current
    val cornerRadiusDp = when {
        config.customCornerRadiusDp >= 0f -> config.customCornerRadiusDp.coerceIn(0f, 18f)
        config.keyShapeStyle == KeyShapeStyle.PILL -> 18f
        config.keyShapeStyle == KeyShapeStyle.CLASSIC -> 4f
        config.keyShapeStyle == KeyShapeStyle.ROUNDED -> 8.5f
        else -> 6f
    }
    val previewGapDp = (config.keyGapDp * 0.65f).coerceIn(2f, 6f)
    val showBorders = config.showKeyBorders && config.keyShapeStyle != KeyShapeStyle.BORDERLESS
    val bnScale = config.banglaFontScaleBalance.coerceIn(0.85f, 1.25f)

    val row1 = remember {
        listOf(
            "q" to "ক", "w" to "ও", "e" to "এ", "r" to "র", "t" to "ত",
            "y" to "য", "u" to "উ", "i" to "ই", "o" to "অ", "p" to "প",
        )
    }
    val row2 = remember {
        listOf(
            "a" to "আ", "s" to "স", "d" to "দ", "f" to "ফ", "g" to "গ",
            "h" to "হ", "j" to "জ", "k" to "ক", "l" to "ল",
        )
    }
    val row3 = remember {
        listOf(
            "z" to "য", "x" to "ক্স", "c" to "চ", "v" to "ভ", "b" to "ব",
            "n" to "ন", "m" to "ম",
        )
    }

    val chipHighlightBg = Color(keyboardPalette.accent).copy(alpha = 0.2f)
    val toggleTextColor = Color(
        ThemeContrastHelper.ensureReadableTextColor(
            preferredFgArgb = keyboardPalette.accent,
            bgArgb = ThemeContrastHelper.blendOverOpaque(
                keyboardPalette.keyBackground,
                keyboardPalette.keyboardBackground,
            ),
        ),
    )
    val keyBorderStroke = if (showBorders) BorderStroke(1.dp, Color(keyboardPalette.keyBorder)) else null

    KothaKeySectionCard(
        title = copy.studioLivePreviewTitle,
        modifier = Modifier.testTag("themes_live_preview_card"),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("themes_live_preview_canvas"),
            shape = RoundedCornerShape(14.dp),
            color = Color(keyboardPalette.keyboardBackground),
            border = BorderStroke(1.dp, appColors.borderHairline),
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(previewGapDp.dp),
            ) {
                // Suggestion Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    listOf("বাংলাদেশ", "EN hello", "১১০০").forEachIndexed { idx, chip ->
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            color = if (idx == 0) chipHighlightBg else Color(keyboardPalette.keyBackground),
                            border = BorderStroke(
                                1.dp,
                                if (idx == 0) Color(keyboardPalette.accent) else Color(keyboardPalette.keyBorder),
                            ),
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = chip,
                                    fontSize = (11f * bnScale).coerceIn(9.5f, 14f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (idx == 1) toggleTextColor else Color(keyboardPalette.primaryText),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Row 1 (10 keys)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(previewGapDp.dp),
                ) {
                    row1.forEach { (en, bn) ->
                        PreviewKeyCap(
                            primary = en,
                            hint = if (config.showBanglaKeyHints) bn else null,
                            bnScale = bnScale,
                            cornerRadiusDp = cornerRadiusDp,
                            fill = Color(keyboardPalette.keyBackground),
                            border = keyBorderStroke,
                            primaryColor = Color(keyboardPalette.primaryText),
                            hintColor = Color(keyboardPalette.secondaryText),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Row 2 (9 keys centered)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(previewGapDp.dp),
                ) {
                    row2.forEach { (en, bn) ->
                        PreviewKeyCap(
                            primary = en,
                            hint = if (config.showBanglaKeyHints) bn else null,
                            bnScale = bnScale,
                            cornerRadiusDp = cornerRadiusDp,
                            fill = Color(keyboardPalette.keyBackground),
                            border = keyBorderStroke,
                            primaryColor = Color(keyboardPalette.primaryText),
                            hintColor = Color(keyboardPalette.secondaryText),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Row 3 (Shift + 7 keys + Backspace)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(previewGapDp.dp),
                ) {
                    PreviewSpecialCap(
                        label = "⇧",
                        cornerRadiusDp = cornerRadiusDp,
                        fill = Color(keyboardPalette.specialKeyBackground),
                        border = keyBorderStroke,
                        textColor = Color(keyboardPalette.primaryText),
                        modifier = Modifier.weight(1.35f),
                    )
                    row3.forEach { (en, bn) ->
                        PreviewKeyCap(
                            primary = en,
                            hint = if (config.showBanglaKeyHints) bn else null,
                            bnScale = bnScale,
                            cornerRadiusDp = cornerRadiusDp,
                            fill = Color(keyboardPalette.keyBackground),
                            border = keyBorderStroke,
                            primaryColor = Color(keyboardPalette.primaryText),
                            hintColor = Color(keyboardPalette.secondaryText),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    PreviewSpecialCap(
                        label = "⌫",
                        cornerRadiusDp = cornerRadiusDp,
                        fill = Color(keyboardPalette.specialKeyBackground),
                        border = keyBorderStroke,
                        textColor = Color(keyboardPalette.primaryText),
                        modifier = Modifier.weight(1.35f),
                    )
                }

                // Row 4 (?123 + বাং + Spacebar + Accent Enter)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(previewGapDp.dp),
                ) {
                    PreviewSpecialCap(
                        label = "?123",
                        cornerRadiusDp = cornerRadiusDp,
                        fill = Color(keyboardPalette.specialKeyBackground),
                        border = keyBorderStroke,
                        textColor = Color(keyboardPalette.primaryText),
                        modifier = Modifier.weight(1.45f),
                    )
                    PreviewSpecialCap(
                        label = "বাং",
                        cornerRadiusDp = cornerRadiusDp,
                        fill = Color(keyboardPalette.specialKeyBackground),
                        border = keyBorderStroke,
                        textColor = toggleTextColor,
                        modifier = Modifier.weight(1.15f),
                    )
                    Surface(
                        modifier = Modifier.weight(3.2f),
                        shape = RoundedCornerShape(cornerRadiusDp.dp),
                        color = Color(keyboardPalette.keyBackground),
                        border = keyBorderStroke,
                    ) {
                        Box(
                            modifier = Modifier.height(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "বাংলা • ফোনেটিক",
                                fontSize = (10.5f * bnScale).coerceIn(9.5f, 13f).sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(keyboardPalette.primaryText),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1.55f),
                        shape = RoundedCornerShape(cornerRadiusDp.dp),
                        color = Color(keyboardPalette.accent),
                    ) {
                        Box(
                            modifier = Modifier.height(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "↵",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(keyboardPalette.onAccent),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewKeyCap(
    primary: String,
    hint: String?,
    bnScale: Float,
    cornerRadiusDp: Float,
    fill: Color,
    border: BorderStroke?,
    primaryColor: Color,
    hintColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadiusDp.dp),
        color = fill,
        border = border,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .padding(horizontal = 1.dp, vertical = 2.dp),
        ) {
            if (hint != null) {
                Text(
                    text = hint,
                    modifier = Modifier.align(Alignment.TopEnd),
                    fontSize = (7.2f * bnScale).coerceIn(6.5f, 9.5f).sp,
                    color = hintColor,
                    maxLines = 1,
                )
            }
            Text(
                text = primary,
                modifier = Modifier.align(Alignment.Center),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = primaryColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PreviewSpecialCap(
    label: String,
    cornerRadiusDp: Float,
    fill: Color,
    border: BorderStroke?,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadiusDp.dp),
        color = fill,
        border = border,
    ) {
        Box(
            modifier = Modifier.height(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StudioCustomizationCard(
    config: KeyboardConfig,
    copy: AppCopy,
    keyboardPalette: KothaKeyColorPalette,
    onUpdateConfig: ((KeyboardConfig) -> KeyboardConfig) -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    val cornerRadiusDp = config.effectiveCornerRadiusDp()
    val bordersChecked = config.showKeyBorders && config.keyShapeStyle != KeyShapeStyle.BORDERLESS

    KothaKeySectionCard(
        title = copy.studioCustomizationTitle,
        modifier = Modifier.testTag("themes_customization_card"),
    ) {
        StudioSwatchRow(
            title = copy.studioBgColorLabel,
            defaultLabel = copy.studioSwatchDefault,
            swatches = KothaKeyThemes.studioBackgroundSwatches,
            selectedArgb = config.customBgColorArgb,
            fallbackDotColor = Color(keyboardPalette.keyboardBackground),
            tagPrefix = "themes_bg_swatch",
            onPick = { argb -> onUpdateConfig { it.copy(customBgColorArgb = argb) } },
        )

        StudioSwatchRow(
            title = copy.studioAccentColorLabel,
            defaultLabel = copy.studioSwatchDefault,
            swatches = KothaKeyThemes.studioAccentSwatches,
            selectedArgb = config.customAccentColorArgb,
            fallbackDotColor = Color(keyboardPalette.accent),
            tagPrefix = "themes_accent_swatch",
            onPick = { argb -> onUpdateConfig { it.copy(customAccentColorArgb = argb) } },
        )

        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)

        // Preserves exact v0.4.1-alpha.4 fix: turning Key Borders ON while BORDERLESS switches to ROUNDED.
        KothaKeySettingSwitchRow(
            title = copy.studioKeyBordersTitle,
            subtitle = copy.studioKeyBordersDesc,
            checked = bordersChecked,
            modifier = Modifier.testTag("themes_key_borders_switch"),
            onCheckedChange = { enabled ->
                onUpdateConfig {
                    it.copy(
                        showKeyBorders = enabled,
                        keyShapeStyle = if (enabled && it.keyShapeStyle == KeyShapeStyle.BORDERLESS) {
                            KeyShapeStyle.ROUNDED
                        } else {
                            it.keyShapeStyle
                        },
                    )
                }
            },
        )

        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)

        FoundationSliderRow(
            label = copy.studioKeyOpacityLabel,
            valueLabel = KothaKeyDigitFormatter.formatPercent((config.keyOpacity * 100f).roundToInt(), copy.isBangla),
            value = config.keyOpacity,
            range = 0.65f..1.0f,
            tag = "themes_slider_opacity",
            onValueChange = { v ->
                val snapped = (v * 20f).roundToInt() / 20f
                onUpdateConfig { it.copy(keyOpacity = snapped) }
            },
        )

        FoundationSliderRow(
            label = copy.studioKeySpacingLabel,
            valueLabel = KothaKeyDigitFormatter.formatDigits("${config.keyGapDp}dp", copy.isBangla),
            value = config.keyGapDp,
            range = 2.5f..8.0f,
            tag = "themes_slider_spacing",
            onValueChange = { v ->
                val snapped = (v * 2f).roundToInt() / 2f
                onUpdateConfig { it.copy(keyGapDp = snapped) }
            },
        )

        FoundationSliderRow(
            label = copy.studioCornerRadiusLabel,
            valueLabel = KothaKeyDigitFormatter.formatDigits("${cornerRadiusDp.roundToInt()}dp", copy.isBangla),
            value = cornerRadiusDp,
            range = 0f..22f,
            tag = "themes_slider_radius",
            onValueChange = { v ->
                onUpdateConfig { it.copy(customCornerRadiusDp = v.roundToInt().toFloat()) }
            },
        )

        FoundationSliderRow(
            label = copy.studioFontBalanceLabel,
            valueLabel = KothaKeyDigitFormatter.formatPercent(
                (config.banglaFontScaleBalance * 100f).roundToInt(),
                copy.isBangla,
            ),
            value = config.banglaFontScaleBalance,
            range = 0.85f..1.25f,
            tag = "themes_slider_font_balance",
            onValueChange = { v ->
                val snapped = (v * 20f).roundToInt() / 20f
                onUpdateConfig { it.copy(banglaFontScaleBalance = snapped) }
            },
        )
    }
}

@Composable
private fun StudioSwatchRow(
    title: String,
    defaultLabel: String,
    swatches: List<Pair<String, Long>>,
    selectedArgb: Long,
    fallbackDotColor: Color,
    tagPrefix: String,
    onPick: (Long) -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(swatches, key = { it.first }) { (name, argb) ->
                val selected = selectedArgb == argb
                val displayLabel = if (argb == 0L) defaultLabel else name
                Surface(
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onPick(argb) }
                        .testTag("${tagPrefix}_${name.replace(" ", "_")}"),
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) colors.primaryContainer else colors.surfaceMuted,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) colors.primary else colors.borderHairline,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (argb == 0L) fallbackDotColor else Color(argb))
                                .border(1.dp, colors.borderHairline, CircleShape),
                        )
                        Text(
                            text = displayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) colors.onPrimaryContainer else colors.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FoundationSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    tag: String,
    onValueChange: (Float) -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.surfaceMuted,
            ) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primary,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.testTag(tag),
            colors = SliderDefaults.colors(
                thumbColor = colors.primary,
                activeTrackColor = colors.primary,
                inactiveTrackColor = colors.surfaceMuted,
            ),
        )
    }
}

private fun studioThemeLabels(id: KothaKeyThemeId, copy: AppCopy): Pair<String, String> = when (id) {
    KothaKeyThemeId.LIGHT -> copy.themeLightName to copy.themeLightSub
    KothaKeyThemeId.DARK -> copy.themeDarkName to copy.themeDarkSub
    KothaKeyThemeId.OLED_TRUE_BLACK -> copy.themeOledName to copy.themeOledSub
    KothaKeyThemeId.SOFT_SLATE -> copy.themeSlateName to copy.themeSlateSub
    KothaKeyThemeId.HERITAGE_MINIMAL -> copy.themeHeritageName to copy.themeHeritageSub
    KothaKeyThemeId.MATERIAL_YOU -> copy.themeMaterialYouName to copy.themeMaterialYouSub
    KothaKeyThemeId.OCEAN_MIST -> copy.themeOceanName to copy.themeOceanSub
    KothaKeyThemeId.MIDNIGHT_INDIGO -> copy.themeIndigoName to copy.themeIndigoSub
    KothaKeyThemeId.FOREST_SAGE -> copy.themeForestName to copy.themeForestSub
    KothaKeyThemeId.WARM_SAND -> copy.themeSandName to copy.themeSandSub
}
