package io.github.saidur1004.kothakey.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.saidur1004.kothakey.AppCopy
import io.github.saidur1004.kothakey.core.data.KeyboardConfig
import io.github.saidur1004.kothakey.core.design.KeyShapeStyle
import io.github.saidur1004.kothakey.core.design.KeySoundTone
import io.github.saidur1004.kothakey.ime.KeyType
import io.github.saidur1004.kothakey.ime.KeyboardFeedbackController
import io.github.saidur1004.kothakey.ui.components.KothaKeyDigitFormatter
import io.github.saidur1004.kothakey.ui.components.KothaKeySectionCard
import io.github.saidur1004.kothakey.ui.components.KothaKeySettingSwitchRow
import io.github.saidur1004.kothakey.ui.theme.LocalKothaKeyAppColors
import kotlin.math.roundToInt

/**
 * Screen 3 (`Typing` / `সেটিংস`):
 * - 4 clean grouped [KothaKeySectionCard]s: Typing & Input, Feedback & Sounds,
 *   Clipboard & Privacy, and Voice & Layout.
 * - Strict single-language headers (zero `/` slashes), locale-aware digits,
 *   `FlowRow` overflow-safe chip groups at `360dp` + `fontScale 1.3–1.5`,
 *   `>= 52.dp` switch rows, system voice pack helper link, and true proportional
 *   `85%–150%` Keyboard Height slider.
 */
@Composable
fun TypingScreen(
    config: KeyboardConfig,
    copy: AppCopy,
    isExpandedLayout: Boolean,
    onUpdateConfig: ((KeyboardConfig) -> KeyboardConfig) -> Unit,
    onOpenVoiceSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKothaKeyAppColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Screen Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = copy.typingHeaderTitle,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                modifier = Modifier.testTag("typing_header_title"),
            )
            Text(
                text = copy.typingHeaderSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        if (isExpandedLayout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    TypingAndInputCard(config = config, copy = copy, onUpdateConfig = onUpdateConfig)
                    FeedbackAndSoundsCard(config = config, copy = copy, onUpdateConfig = onUpdateConfig)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ClipboardAndPrivacyCard(config = config, copy = copy, onUpdateConfig = onUpdateConfig)
                    VoiceAndLayoutCard(
                        config = config,
                        copy = copy,
                        onUpdateConfig = onUpdateConfig,
                        onOpenVoiceSettings = onOpenVoiceSettings,
                    )
                }
            }
        } else {
            TypingAndInputCard(config = config, copy = copy, onUpdateConfig = onUpdateConfig)
            FeedbackAndSoundsCard(config = config, copy = copy, onUpdateConfig = onUpdateConfig)
            ClipboardAndPrivacyCard(config = config, copy = copy, onUpdateConfig = onUpdateConfig)
            VoiceAndLayoutCard(
                config = config,
                copy = copy,
                onUpdateConfig = onUpdateConfig,
                onOpenVoiceSettings = onOpenVoiceSettings,
            )
        }
    }
}

@Composable
private fun TypingAndInputCard(
    config: KeyboardConfig,
    copy: AppCopy,
    onUpdateConfig: ((KeyboardConfig) -> KeyboardConfig) -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    KothaKeySectionCard(
        title = copy.typingSectionInput,
        modifier = Modifier.testTag("typing_card_input"),
    ) {
        KothaKeySettingSwitchRow(
            title = copy.ctrlPerAppLangTitle,
            subtitle = copy.ctrlPerAppLangDesc,
            checked = config.perAppLanguageMemory,
            modifier = Modifier.testTag("typing_switch_per_app_lang"),
            onCheckedChange = { v -> onUpdateConfig { it.copy(perAppLanguageMemory = v) } },
        )
        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)
        KothaKeySettingSwitchRow(
            title = copy.ctrlNumberRowTitle,
            subtitle = copy.ctrlNumberRowDesc,
            checked = config.showNumberRow,
            modifier = Modifier.testTag("typing_switch_number_row"),
            onCheckedChange = { v -> onUpdateConfig { it.copy(showNumberRow = v) } },
        )
        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)
        KothaKeySettingSwitchRow(
            title = copy.ctrlBanglaHintsTitle,
            subtitle = copy.ctrlBanglaHintsDesc,
            checked = config.showBanglaKeyHints,
            modifier = Modifier.testTag("typing_switch_bangla_hints"),
            onCheckedChange = { v -> onUpdateConfig { it.copy(showBanglaKeyHints = v) } },
        )
        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)
        KothaKeySettingSwitchRow(
            title = copy.ctrlBengaliDigitsTitle,
            subtitle = copy.ctrlBengaliDigitsDesc,
            checked = config.bengaliDigitsByDefault,
            modifier = Modifier.testTag("typing_switch_bn_digits"),
            onCheckedChange = { v -> onUpdateConfig { it.copy(bengaliDigitsByDefault = v) } },
        )
        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)
        KothaKeySettingSwitchRow(
            title = copy.ctrlDoubleSpaceTitle,
            subtitle = copy.ctrlDoubleSpaceDesc,
            checked = config.doubleSpacePunctuation,
            modifier = Modifier.testTag("typing_switch_double_space"),
            onCheckedChange = { v -> onUpdateConfig { it.copy(doubleSpacePunctuation = v) } },
        )
        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)
        KothaKeySettingSwitchRow(
            title = copy.ctrlAutoCapsTitle,
            subtitle = copy.ctrlAutoCapsDesc,
            checked = config.autoCapitalize,
            modifier = Modifier.testTag("typing_switch_auto_caps"),
            onCheckedChange = { v -> onUpdateConfig { it.copy(autoCapitalize = v) } },
        )
        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)
        KothaKeySettingSwitchRow(
            title = copy.ctrlEmojiKeyTitle,
            subtitle = copy.ctrlEmojiKeyDesc,
            checked = config.showEmojiKey,
            modifier = Modifier.testTag("typing_switch_emoji_key"),
            onCheckedChange = { v -> onUpdateConfig { it.copy(showEmojiKey = v) } },
        )
    }
}

@Composable
private fun FeedbackAndSoundsCard(
    config: KeyboardConfig,
    copy: AppCopy,
    onUpdateConfig: ((KeyboardConfig) -> KeyboardConfig) -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    val context = LocalContext.current
    val previewController = remember(context) { KeyboardFeedbackController(context) }
    DisposableEffect(previewController) {
        onDispose { previewController.release() }
    }

    KothaKeySectionCard(
        title = copy.typingSectionFeedback,
        modifier = Modifier.testTag("typing_card_feedback"),
    ) {
        KothaKeySettingSwitchRow(
            title = copy.ctrlHapticTitle,
            subtitle = copy.ctrlHapticDesc,
            checked = config.hapticEnabled,
            modifier = Modifier.testTag("typing_switch_haptic"),
            onCheckedChange = { v -> onUpdateConfig { it.copy(hapticEnabled = v) } },
        )
        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)
        KothaKeySettingSwitchRow(
            title = copy.ctrlSoundTitle,
            subtitle = copy.ctrlSoundDesc,
            checked = config.soundEnabled,
            modifier = Modifier.testTag("typing_switch_sound"),
            onCheckedChange = { v -> onUpdateConfig { it.copy(soundEnabled = v) } },
        )
        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)
        AdaptiveChipGroup(
            label = copy.ctrlSoundToneLabel,
            options = KeySoundTone.entries.map { tone ->
                tone to if (copy.isBangla) tone.labelBn else tone.labelEn
            },
            selectedValue = config.keySoundTone,
            tagPrefix = "typing_tone",
            onSelect = { tone ->
                onUpdateConfig { it.copy(keySoundTone = tone, soundEnabled = true) }
                runCatching { previewController.playTone(tone, KeyType.CHARACTER) }
            },
        )
    }
}

@Composable
private fun ClipboardAndPrivacyCard(
    config: KeyboardConfig,
    copy: AppCopy,
    onUpdateConfig: ((KeyboardConfig) -> KeyboardConfig) -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    KothaKeySectionCard(
        title = copy.typingSectionClipboard,
        modifier = Modifier.testTag("typing_card_clipboard"),
    ) {
        KothaKeySettingSwitchRow(
            title = copy.ctrlClipboardTitle,
            subtitle = copy.ctrlClipboardDesc,
            checked = config.clipboardHistoryEnabled,
            modifier = Modifier.testTag("typing_switch_clipboard"),
            onCheckedChange = { v -> onUpdateConfig { it.copy(clipboardHistoryEnabled = v) } },
        )
        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)
        KothaKeySettingSwitchRow(
            title = copy.ctrlOtpSkipTitle,
            subtitle = copy.ctrlOtpSkipDesc,
            checked = config.clipboardOtpHeuristicSkip,
            modifier = Modifier.testTag("typing_switch_otp_skip"),
            onCheckedChange = { v -> onUpdateConfig { it.copy(clipboardOtpHeuristicSkip = v) } },
        )
        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)
        AdaptiveChipGroup(
            label = copy.ctrlAutoExpireLabel,
            options = listOf(
                1 to copy.expire1Hour,
                24 to copy.expire24Hours,
                72 to copy.expire3Days,
            ),
            selectedValue = config.clipboardAutoExpireHours,
            tagPrefix = "typing_expire",
            onSelect = { hours -> onUpdateConfig { it.copy(clipboardAutoExpireHours = hours) } },
        )
    }
}

@Composable
private fun VoiceAndLayoutCard(
    config: KeyboardConfig,
    copy: AppCopy,
    onUpdateConfig: ((KeyboardConfig) -> KeyboardConfig) -> Unit,
    onOpenVoiceSettings: () -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    val shapeOptions = listOf(
        KeyShapeStyle.ROUNDED to copy.shapeRounded,
        KeyShapeStyle.PILL to copy.shapePill,
        KeyShapeStyle.CLASSIC to copy.shapeClassic,
        KeyShapeStyle.BORDERLESS to copy.shapeBorderless,
    )

    KothaKeySectionCard(
        title = copy.typingSectionVoiceLayout,
        modifier = Modifier.testTag("typing_card_voice_layout"),
    ) {
        AdaptiveChipGroup(
            label = copy.ctrlVoiceLangLabel,
            options = listOf(
                "bn-BD" to "বাংলা (BD)",
                "bn-IN" to "বাংলা (IN)",
                "en-US" to "English",
            ),
            selectedValue = config.defaultVoiceLocale,
            tagPrefix = "typing_voice",
            onSelect = { loc -> onUpdateConfig { it.copy(defaultVoiceLocale = loc) } },
        )

        KothaKeySettingSwitchRow(
            title = copy.ctrlContinuousVoiceTitle,
            subtitle = copy.ctrlContinuousVoiceDesc,
            checked = config.continuousVoiceMode,
            modifier = Modifier.testTag("typing_switch_continuous_voice"),
            onCheckedChange = { v -> onUpdateConfig { it.copy(continuousVoiceMode = v) } },
        )

        // Compact helper link to System Voice & Offline Pack Settings
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenVoiceSettings)
                .testTag("typing_voice_pack_settings_link"),
            shape = RoundedCornerShape(10.dp),
            color = colors.surfaceMuted,
            border = BorderStroke(1.dp, colors.borderHairline),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = copy.ctrlVoicePackHelper,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "›",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primary,
                )
            }
        }

        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)

        AdaptiveChipGroup(
            label = copy.ctrlKeyShapeLabel,
            options = shapeOptions,
            selectedValue = config.keyShapeStyle,
            tagPrefix = "typing_shape",
            onSelect = { shape ->
                onUpdateConfig {
                    it.copy(
                        keyShapeStyle = shape,
                        customCornerRadiusDp = -1f,
                        showKeyBorders = shape != KeyShapeStyle.BORDERLESS,
                    )
                }
            },
        )

        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)

        // Keyboard Height Slider: TRUE 85%..150% range (0.85f..1.50f) with proportional thumb
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = copy.ctrlKeyboardHeightLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceMuted,
                ) {
                    Text(
                        text = KothaKeyDigitFormatter.formatPercent(
                            (config.heightScale * 100f).roundToInt(),
                            copy.isBangla,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                        maxLines = 1,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("typing_height_value"),
                    )
                }
            }
            Slider(
                value = config.heightScale.coerceIn(0.85f, 1.50f),
                onValueChange = { scale ->
                    val snapped = (scale * 20f).roundToInt() / 20f
                    onUpdateConfig { it.copy(heightScale = snapped) }
                },
                valueRange = 0.85f..1.50f,
                modifier = Modifier.testTag("typing_height_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = colors.primary,
                    activeTrackColor = colors.primary,
                    inactiveTrackColor = colors.surfaceMuted,
                ),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = KothaKeyDigitFormatter.formatPercent(85, copy.isBangla),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
                Text(
                    text = KothaKeyDigitFormatter.formatPercent(100, copy.isBangla),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
                Text(
                    text = KothaKeyDigitFormatter.formatPercent(150, copy.isBangla),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> AdaptiveChipGroup(
    label: String,
    options: List<Pair<T, String>>,
    selectedValue: T,
    tagPrefix: String,
    onSelect: (T) -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { (value, text) ->
                val isSelected = value == selectedValue
                Surface(
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .semantics { selected = isSelected }
                        .clickable { onSelect(value) }
                        .testTag("${tagPrefix}_${value.toString().replace("-", "_")}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) colors.primaryContainer else colors.surfaceMuted,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) colors.primary else colors.borderHairline,
                    ),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) colors.onPrimaryContainer else colors.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
