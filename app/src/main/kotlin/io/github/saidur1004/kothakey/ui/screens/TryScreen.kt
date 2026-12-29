package io.github.saidur1004.kothakey.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.saidur1004.kothakey.AppCopy
import io.github.saidur1004.kothakey.core.design.DynamicThemeResolver
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import io.github.saidur1004.kothakey.ui.components.KothaKeyActionButton
import io.github.saidur1004.kothakey.ui.components.KothaKeyButtonVariant
import io.github.saidur1004.kothakey.ui.components.KothaKeyDigitFormatter
import io.github.saidur1004.kothakey.ui.components.KothaKeyPillTone
import io.github.saidur1004.kothakey.ui.components.KothaKeySectionCard
import io.github.saidur1004.kothakey.ui.components.KothaKeyStatusPill
import io.github.saidur1004.kothakey.ui.theme.LocalKothaKeyAppColors

enum class TryInputMode {
    MESSAGE,
    SEARCH,
    PASSWORD,
}

private data class QuickTrySample(
    val roman: String,
    val bangla: String,
)

private val QUICK_TRY_SAMPLES = listOf(
    QuickTrySample("amra", "আমরা"),
    QuickTrySample("valo", "ভালো"),
    QuickTrySample("hothat", "হঠাৎ"),
)

/**
 * Screen 1 (`Try` / `টাইপ`):
 * - Card 1: Smart collapsible Setup Card (3 dynamic steps when incomplete, 1-line active banner when ready)
 * - Card 2: Clean Try Typing Card with isolated in-app Mic, Clear (X), Message/Search/Password mode chips & Quick Try chips
 * - Card 3: Keyboard Theme Carousel with Compose Canvas miniature previews & "See all >" link to Themes tab
 *
 * Strictly consumes [LocalKothaKeyAppColors] & shared components (zero new hardcoded hex colors).
 */
@Composable
fun TryScreen(
    copy: AppCopy,
    isImeEnabled: Boolean,
    isImeSelected: Boolean,
    selectedThemeId: KothaKeyThemeId,
    tryText: String,
    tryStatusMessage: String?,
    isExpandedLayout: Boolean,
    onTryTextChange: (String) -> Unit,
    onClearTryText: () -> Unit,
    onTryActionFeedback: (String) -> Unit,
    onLaunchInAppVoice: () -> Unit,
    onOpenInputSettings: () -> Unit,
    onShowInputMethodPicker: () -> Unit,
    onSelectKeyboardTheme: (KothaKeyThemeId) -> Unit,
    onSeeAllThemes: () -> Unit,
    modifier: Modifier = Modifier,
    isImeRegistered: Boolean = true,
    enabledSubtypeCount: Int = 1,
    onOpenAppInfo: () -> Unit = {},
) {
    val hasTyped = tryText.isNotBlank()

    if (isExpandedLayout) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SetupStatusCard(
                    copy = copy,
                    isImeEnabled = isImeEnabled,
                    isImeSelected = isImeSelected,
                    isImeRegistered = isImeRegistered,
                    enabledSubtypeCount = enabledSubtypeCount,
                    hasTyped = hasTyped,
                    onOpenInputSettings = onOpenInputSettings,
                    onOpenAppInfo = onOpenAppInfo,
                    onShowInputMethodPicker = onShowInputMethodPicker,
                )
                KeyboardThemeCarouselCard(
                    copy = copy,
                    selectedThemeId = selectedThemeId,
                    onSelectKeyboardTheme = onSelectKeyboardTheme,
                    onSeeAllThemes = onSeeAllThemes,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TryTypingCard(
                    copy = copy,
                    text = tryText,
                    statusMessage = tryStatusMessage,
                    onTextChange = onTryTextChange,
                    onClearText = onClearTryText,
                    onActionFeedback = onTryActionFeedback,
                    onLaunchInAppVoice = onLaunchInAppVoice,
                )
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SetupStatusCard(
                copy = copy,
                isImeEnabled = isImeEnabled,
                isImeSelected = isImeSelected,
                isImeRegistered = isImeRegistered,
                enabledSubtypeCount = enabledSubtypeCount,
                hasTyped = hasTyped,
                onOpenInputSettings = onOpenInputSettings,
                onOpenAppInfo = onOpenAppInfo,
                onShowInputMethodPicker = onShowInputMethodPicker,
            )
            TryTypingCard(
                copy = copy,
                text = tryText,
                statusMessage = tryStatusMessage,
                onTextChange = onTryTextChange,
                onClearText = onClearTryText,
                onActionFeedback = onTryActionFeedback,
                onLaunchInAppVoice = onLaunchInAppVoice,
            )
            KeyboardThemeCarouselCard(
                copy = copy,
                selectedThemeId = selectedThemeId,
                onSelectKeyboardTheme = onSelectKeyboardTheme,
                onSeeAllThemes = onSeeAllThemes,
            )
        }
    }
}

@Composable
private fun SetupStatusCard(
    copy: AppCopy,
    isImeEnabled: Boolean,
    isImeSelected: Boolean,
    isImeRegistered: Boolean,
    enabledSubtypeCount: Int,
    hasTyped: Boolean,
    onOpenInputSettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onShowInputMethodPicker: () -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    var guardNotice by remember(isImeEnabled, enabledSubtypeCount) { mutableStateOf<String?>(null) }
    var showTroubleshoot by rememberSaveable { mutableStateOf(false) }

    if (isImeEnabled && isImeSelected) {
        // Collapsed 1-line active banner
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("try_setup_collapsed_banner"),
            shape = RoundedCornerShape(16.dp),
            color = colors.surfaceCard,
            border = BorderStroke(1.dp, colors.borderHairline),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colors.statusSuccessBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "✓",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.statusSuccess,
                    )
                }
                Text(
                    text = copy.activeBannerTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onShowInputMethodPicker)
                        .testTag("try_banner_switch_btn"),
                    shape = RoundedCornerShape(999.dp),
                    color = colors.primaryContainer,
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = copy.activeBannerSwitch,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onPrimaryContainer,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        return
    }

    // Expanded 3-step Setup Card
    KothaKeySectionCard(
        title = copy.setupTitle,
        modifier = Modifier.testTag("try_setup_stepper_card"),
    ) {
        val step1Tone = if (isImeEnabled) KothaKeyPillTone.SUCCESS else KothaKeyPillTone.WARNING
        val step1Badge = if (isImeEnabled) copy.badgeDone else copy.badgePending

        val step2Tone = when {
            isImeSelected -> KothaKeyPillTone.SUCCESS
            isImeEnabled -> KothaKeyPillTone.WARNING
            else -> KothaKeyPillTone.INFO
        }
        val step2Badge = when {
            isImeSelected -> copy.badgeDone
            isImeEnabled -> copy.badgePending
            else -> copy.badgeNext
        }

        val step3Done = isImeEnabled && isImeSelected && hasTyped
        val step3Tone = if (step3Done) KothaKeyPillTone.SUCCESS else KothaKeyPillTone.INFO
        val step3Badge = if (step3Done) copy.badgeDone else copy.badgeNext

        SetupStepRow(
            stepNumber = KothaKeyDigitFormatter.formatStepNumber(1, copy.isBangla),
            label = copy.setupStep1,
            badgeLabel = step1Badge,
            badgeTone = step1Tone,
            completed = isImeEnabled,
            tag = "try_setup_step_1",
        )
        SetupStepRow(
            stepNumber = KothaKeyDigitFormatter.formatStepNumber(2, copy.isBangla),
            label = copy.setupStep2,
            badgeLabel = step2Badge,
            badgeTone = step2Tone,
            completed = isImeSelected,
            tag = "try_setup_step_2",
        )
        SetupStepRow(
            stepNumber = KothaKeyDigitFormatter.formatStepNumber(3, copy.isBangla),
            label = copy.setupStep3,
            badgeLabel = step3Badge,
            badgeTone = step3Tone,
            completed = step3Done,
            tag = "try_setup_step_3",
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KothaKeyActionButton(
                label = copy.btnOpenSettings,
                onClick = {
                    guardNotice = null
                    onOpenInputSettings()
                },
                variant = KothaKeyButtonVariant.PRIMARY,
                modifier = Modifier
                    .weight(1f)
                    .testTag("try_open_settings_btn"),
            )
            KothaKeyActionButton(
                label = copy.btnSelectKothaKey,
                onClick = {
                    if (isImeEnabled) {
                        if (enabledSubtypeCount <= 0) {
                            guardNotice = copy.setupGuardSubtypeRefresh
                            showTroubleshoot = true
                        } else {
                            guardNotice = null
                        }
                        onShowInputMethodPicker()
                    } else {
                        guardNotice = if (isImeRegistered) {
                            copy.setupGuardEnableFirst
                        } else {
                            copy.setupTroubleshootNotRegistered
                        }
                        showTroubleshoot = true
                        onOpenInputSettings()
                    }
                },
                variant = KothaKeyButtonVariant.SECONDARY,
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (isImeEnabled && enabledSubtypeCount > 0) 1f else 0.72f)
                    .testTag("try_select_kothakey_btn"),
            )
        }

        if (guardNotice != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("try_setup_guard_notice"),
                shape = RoundedCornerShape(10.dp),
                color = colors.statusWarningBg,
            ) {
                Text(
                    text = guardNotice.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.statusWarning,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        } else {
            Text(
                text = copy.setupHelperNote,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { showTroubleshoot = !showTroubleshoot }
                .padding(vertical = 4.dp)
                .testTag("try_setup_troubleshoot_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = if (showTroubleshoot) "▾ ${copy.setupTroubleshootToggle}" else "▸ ${copy.setupTroubleshootToggle}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.primary,
            )
        }
        if (showTroubleshoot) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("try_setup_troubleshoot_panel"),
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceMuted,
                border = BorderStroke(1.dp, colors.borderHairline),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val hintText = when {
                        !isImeRegistered -> copy.setupTroubleshootNotRegistered
                        isImeEnabled && enabledSubtypeCount <= 0 -> copy.setupTroubleshootSubtypeRefresh
                        else -> copy.setupTroubleshootGeneral
                    }
                    Text(
                        text = hintText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    KothaKeyActionButton(
                        label = copy.btnOpenAppInfo,
                        onClick = onOpenAppInfo,
                        variant = KothaKeyButtonVariant.SECONDARY,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("try_open_app_info_btn"),
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupStepRow(
    stepNumber: String,
    label: String,
    badgeLabel: String,
    badgeTone: KothaKeyPillTone,
    completed: Boolean,
    tag: String,
) {
    val colors = LocalKothaKeyAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (completed) colors.statusSuccessBg else colors.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (completed) "✓" else stepNumber,
                style = MaterialTheme.typography.labelMedium,
                color = if (completed) colors.statusSuccess else colors.onPrimaryContainer,
                maxLines = 1,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        KothaKeyStatusPill(
            label = badgeLabel,
            tone = badgeTone,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TryTypingCard(
    copy: AppCopy,
    text: String,
    statusMessage: String?,
    onTextChange: (String) -> Unit,
    onClearText: () -> Unit,
    onActionFeedback: (String) -> Unit,
    onLaunchInAppVoice: () -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    var inputMode by rememberSaveable { mutableStateOf(TryInputMode.MESSAGE) }

    val keyboardOptions = when (inputMode) {
        TryInputMode.MESSAGE -> KeyboardOptions(
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Send,
        )
        TryInputMode.SEARCH -> KeyboardOptions(
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Search,
        )
        TryInputMode.PASSWORD -> KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
        )
    }

    val keyboardActions = KeyboardActions(
        onSend = {
            if (text.isNotBlank()) {
                onActionFeedback("${copy.tryMessageSentPrefix} \"$text\"")
            }
        },
        onSearch = {
            if (text.isNotBlank()) {
                onActionFeedback("${copy.trySearchTriggeredPrefix} \"$text\"")
            }
        },
        onDone = {
            if (text.isNotBlank()) {
                onActionFeedback(copy.tryPasswordHint)
            }
        },
    )

    KothaKeySectionCard(
        title = copy.tryTypingTitle,
        modifier = Modifier.testTag("try_typing_card"),
    ) {
        // key(inputMode) isolates OutlinedTextField's internal rememberSaveable scroller orientation
        // so switching MESSAGE (vertical) <-> SEARCH/PASSWORD (horizontal) or recreating Activity
        // on fontScale/rotation never throws "Mismatching scroller orientation".
        key(inputMode) {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp)
                    .testTag("try_typing_input"),
                minLines = if (inputMode == TryInputMode.MESSAGE) 2 else 1,
                maxLines = if (inputMode == TryInputMode.MESSAGE) 4 else 1,
                singleLine = inputMode != TryInputMode.MESSAGE,
                visualTransformation = if (inputMode == TryInputMode.PASSWORD) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                placeholder = {
                    Text(
                        text = copy.tryTypingPlaceholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                },
                trailingIcon = {
                    Row(
                        modifier = Modifier.padding(end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (inputMode != TryInputMode.PASSWORD) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable(
                                        role = Role.Button,
                                        onClick = onLaunchInAppVoice,
                                    )
                                    .semantics { contentDescription = copy.tryMicContentDesc }
                                    .testTag("try_mic_btn"),
                                contentAlignment = Alignment.Center,
                            ) {
                                MicGlyphCanvas(tint = colors.textSecondary)
                            }
                        }
                        if (text.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.borderHairline)
                                    .clickable(
                                        role = Role.Button,
                                        onClick = onClearText,
                                    )
                                    .semantics { contentDescription = copy.tryClearContentDesc }
                                    .testTag("try_clear_btn"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "×",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                )
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceMuted,
                    unfocusedContainerColor = colors.surfaceMuted,
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.borderHairline,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.primary,
                ),
            )
        }

        // 3 Compact Test Mode Chips: Message / Search / Password (no developer labels)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TryModeChip(
                label = copy.tryModeMessage,
                selected = inputMode == TryInputMode.MESSAGE,
                tag = "try_mode_message",
                onClick = { inputMode = TryInputMode.MESSAGE },
            )
            TryModeChip(
                label = copy.tryModeSearch,
                selected = inputMode == TryInputMode.SEARCH,
                tag = "try_mode_search",
                onClick = { inputMode = TryInputMode.SEARCH },
            )
            TryModeChip(
                label = copy.tryModePassword,
                selected = inputMode == TryInputMode.PASSWORD,
                tag = "try_mode_password",
                onClick = { inputMode = TryInputMode.PASSWORD },
            )
        }

        // Quick Try Chips: amra, valo, hothat
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = copy.tryQuickLabel,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
            QUICK_TRY_SAMPLES.forEach { sample ->
                Surface(
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            if (inputMode == TryInputMode.PASSWORD) {
                                inputMode = TryInputMode.MESSAGE
                            }
                            val nextText = if (text.isBlank()) sample.bangla else "$text ${sample.bangla}"
                            onTextChange(nextText)
                            onActionFeedback("${sample.roman} → ${sample.bangla}")
                        }
                        .testTag("try_quick_${sample.roman}"),
                    shape = RoundedCornerShape(999.dp),
                    color = colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.borderHairline),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = sample.roman,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        val footerMessage = when {
            !statusMessage.isNullOrBlank() -> statusMessage
            inputMode == TryInputMode.PASSWORD -> copy.tryPasswordHint
            else -> copy.tryTypingHint
        }
        val isFeedbackHighlighted = !statusMessage.isNullOrBlank() || inputMode == TryInputMode.PASSWORD
        if (isFeedbackHighlighted) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("try_status_banner"),
                shape = RoundedCornerShape(10.dp),
                color = colors.primaryContainer,
            ) {
                Text(
                    text = footerMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        } else {
            Text(
                text = footerMessage,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun TryModeChip(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    Surface(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceMuted,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colors.primary else colors.borderHairline,
        ),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) colors.onPrimaryContainer else colors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MicGlyphCanvas(tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
        // Mic capsule
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.34f, h * 0.12f),
            size = Size(w * 0.32f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
            style = stroke,
        )
        // Outer cradle arc
        drawArc(
            color = tint,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.2f, h * 0.28f),
            size = Size(w * 0.6f, h * 0.42f),
            style = stroke,
        )
        // Stem + base
        drawLine(
            color = tint,
            start = Offset(w * 0.5f, h * 0.7f),
            end = Offset(w * 0.5f, h * 0.88f),
            strokeWidth = 1.7.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.34f, h * 0.88f),
            end = Offset(w * 0.66f, h * 0.88f),
            strokeWidth = 1.7.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun KeyboardThemeCarouselCard(
    copy: AppCopy,
    selectedThemeId: KothaKeyThemeId,
    onSelectKeyboardTheme: (KothaKeyThemeId) -> Unit,
    onSeeAllThemes: () -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    val context = LocalContext.current
    val presets = remember(context) {
        KothaKeyThemeId.entries.map { id ->
            id to DynamicThemeResolver.resolve(context = context, themeId = id)
        }
    }

    KothaKeySectionCard(
        title = copy.keyboardThemeTitle,
        trailing = {
            Surface(
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSeeAllThemes)
                    .testTag("try_see_all_themes_btn"),
                shape = RoundedCornerShape(8.dp),
                color = Color.Transparent,
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${copy.seeAllThemes} ›",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                        maxLines = 1,
                    )
                }
            }
        },
        modifier = Modifier.testTag("try_theme_carousel_card"),
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 4.dp),
        ) {
            items(presets, key = { it.first.name }) { (themeId, previewPalette) ->
                val isSelected = themeId == selectedThemeId
                val (displayName, displaySub) = localizedThemeLabels(themeId, copy)

                Surface(
                    modifier = Modifier
                        .width(142.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectKeyboardTheme(themeId) }
                        .testTag("try_theme_card_${themeId.name}"),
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
 * Pure Compose Canvas miniature keyboard preview reflecting the actual IME [KothaKeyColorPalette]
 * with zero garbled raster text or clipping at any screen density / fontScale.
 */
@Composable
fun MiniKeyboardCanvas(
    palette: KothaKeyColorPalette,
    modifier: Modifier = Modifier,
) {
    val bgColor = Color(palette.keyboardBackground)
    val keyColor = Color(palette.keyBackground)
    val specialColor = Color(palette.specialKeyBackground)
    val borderColor = Color(palette.keyBorder)
    val accentColor = Color(palette.accent)
    val hintTextColor = Color(palette.primaryText).copy(alpha = 0.45f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 5.dp.toPx()
        val gap = 2.5.dp.toPx()
        val keyRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
        val strokeWidth = 0.6.dp.toPx()

        drawRect(color = bgColor)

        val rows = 4
        val usableH = (h - pad * 2 - gap * (rows - 1)).coerceAtLeast(12f)
        val rowH = usableH / rows

        fun drawKey(x: Float, y: Float, kw: Float, kh: Float, fill: Color, showGlyphDot: Boolean = false) {
            drawRoundRect(
                color = fill,
                topLeft = Offset(x, y),
                size = Size(kw, kh),
                cornerRadius = keyRadius,
            )
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(x, y),
                size = Size(kw, kh),
                cornerRadius = keyRadius,
                style = Stroke(width = strokeWidth),
            )
            if (showGlyphDot && kw > 6f && kh > 6f) {
                val dotW = (kw * 0.36f).coerceAtLeast(2f)
                val dotH = (kh * 0.16f).coerceAtLeast(1.5f)
                drawRoundRect(
                    color = hintTextColor,
                    topLeft = Offset(x + (kw - dotW) / 2f, y + (kh - dotH) / 2f),
                    size = Size(dotW, dotH),
                    cornerRadius = CornerRadius(1f, 1f),
                )
            }
        }

        // Row 1: 10 letter keys
        val r1Cols = 10
        val r1W = (w - pad * 2 - gap * (r1Cols - 1)) / r1Cols
        val y1 = pad
        for (i in 0 until r1Cols) {
            drawKey(pad + i * (r1W + gap), y1, r1W, rowH, keyColor, showGlyphDot = true)
        }

        // Row 2: 9 letter keys centered
        val r2Cols = 9
        val r2Indent = r1W * 0.45f
        val r2W = (w - pad * 2 - r2Indent * 2 - gap * (r2Cols - 1)) / r2Cols
        val y2 = y1 + rowH + gap
        for (i in 0 until r2Cols) {
            drawKey(pad + r2Indent + i * (r2W + gap), y2, r2W, rowH, keyColor, showGlyphDot = true)
        }

        // Row 3: Shift + 7 keys + Backspace
        val y3 = y2 + rowH + gap
        val sideW = r1W * 1.42f
        val innerArea = w - pad * 2 - sideW * 2 - gap * 8
        val r3W = innerArea / 7f
        drawKey(pad, y3, sideW, rowH, specialColor)
        for (i in 0 until 7) {
            drawKey(pad + sideW + gap + i * (r3W + gap), y3, r3W, rowH, keyColor, showGlyphDot = true)
        }
        drawKey(w - pad - sideW, y3, sideW, rowH, specialColor)

        // Row 4: ?123 + Spacebar + Accent Enter
        val y4 = y3 + rowH + gap
        val leftW = (w - pad * 2) * 0.22f
        val enterW = (w - pad * 2) * 0.22f
        val spaceW = (w - pad * 2) - leftW - enterW - gap * 2
        drawKey(pad, y4, leftW, rowH, specialColor)
        drawKey(pad + leftW + gap, y4, spaceW, rowH, keyColor)
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(w - pad - enterW, y4),
            size = Size(enterW, rowH),
            cornerRadius = keyRadius,
        )
    }
}

private fun localizedThemeLabels(id: KothaKeyThemeId, copy: AppCopy): Pair<String, String> = when (id) {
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
