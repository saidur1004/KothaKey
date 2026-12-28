package io.github.saidur1004.kothakey.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.saidur1004.kothakey.AppCopy
import io.github.saidur1004.kothakey.core.data.db.SnippetEntity
import io.github.saidur1004.kothakey.ui.theme.LocalKothaKeyAppColors

const val MAX_SNIPPET_LABEL_CHARS = 40
const val MAX_SNIPPET_CONTENT_CHARS = 300

enum class KothaKeyDialogIcon {
    TRASH,
    RESTORE,
    MIC,
    SHIELD,
    INFO,
}

private val StandardDialogProperties = DialogProperties(
    dismissOnBackPress = true,
    dismissOnClickOutside = true,
    usePlatformDefaultWidth = false,
)

/**
 * Unified flat tonal confirmation dialog matching `design_refs/05_dialogs saved Screen/` (`image 11/12`):
 * - 24.dp rounded tonal container with 1.dp hairline border
 * - 46.dp circular soft-tinted icon badge (Trash vector for destructive delete/clear, Restore arrow, Mic, Shield, or Info)
 * - Bold localized title, dynamic-count body, and bottom-end pill buttons (Outlined Cancel + Filled Danger/Primary)
 * - Scroll-safe & `imePadding()`-aware for narrow screens and `fontScale 1.3–1.5`
 * - Dismisses safely on Back press and outside tap with zero window leaks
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
    iconKind: KothaKeyDialogIcon = if (isDestructive) KothaKeyDialogIcon.TRASH else KothaKeyDialogIcon.INFO,
) {
    val colors = LocalKothaKeyAppColors.current
    val (badgeBg, badgeFg, badgeBorder) = when (iconKind) {
        KothaKeyDialogIcon.TRASH -> Triple(
            colors.dangerBg,
            colors.danger,
            colors.danger.copy(alpha = 0.24f),
        )
        KothaKeyDialogIcon.RESTORE -> Triple(
            colors.statusWarningBg,
            colors.statusWarning,
            colors.statusWarning.copy(alpha = 0.28f),
        )
        KothaKeyDialogIcon.SHIELD -> Triple(
            colors.statusSuccessBg,
            colors.statusSuccess,
            colors.statusSuccess.copy(alpha = 0.28f),
        )
        KothaKeyDialogIcon.MIC,
        KothaKeyDialogIcon.INFO -> Triple(
            colors.primaryContainer,
            colors.onPrimaryContainer,
            colors.primary.copy(alpha = 0.22f),
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = StandardDialogProperties,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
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
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DialogBadgeCircle(
                        background = badgeBg,
                        borderColor = badgeBorder,
                        modifier = Modifier.testTag("kothakey_dialog_icon_badge"),
                    ) {
                        when (iconKind) {
                            KothaKeyDialogIcon.TRASH -> KothaKeyTrashIconCanvas(tint = badgeFg, iconSize = 22.dp)
                            KothaKeyDialogIcon.RESTORE -> KothaKeyRestoreIconCanvas(tint = badgeFg, iconSize = 22.dp)
                            KothaKeyDialogIcon.MIC -> KothaKeyMicIconCanvas(tint = badgeFg, iconSize = 22.dp)
                            KothaKeyDialogIcon.SHIELD -> KothaKeyShieldCheckIconCanvas(tint = badgeFg, iconSize = 22.dp)
                            KothaKeyDialogIcon.INFO -> Text(
                                text = "i",
                                style = MaterialTheme.typography.titleMedium,
                                color = badgeFg,
                            )
                        }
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
}

/**
 * Add / Edit Quick Message Dialog:
 * - Tonal input wells (`surfaceMuted`), `imePadding()`, and `verticalScroll` so Save & Cancel stay reachable
 *   even when the soft keyboard is open or `fontScale = 1.3–1.5`.
 * - Empty and max-length validation (40 chars title / 300 chars message) with localized live counters.
 * - Optional Pin checkbox and Back/outside dismiss safety.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KothaKeyQuickSnippetDialog(
    copy: AppCopy,
    editing: SnippetEntity?,
    onSave: (label: String, content: String, isPinned: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    val focusManager = LocalFocusManager.current
    var label by rememberSaveable(editing?.id) { mutableStateOf(editing?.label.orEmpty()) }
    var content by rememberSaveable(editing?.id) { mutableStateOf(editing?.content.orEmpty()) }
    var isPinned by rememberSaveable(editing?.id) { mutableStateOf(editing?.isPinned ?: false) }
    var attemptedSubmit by rememberSaveable(editing?.id) { mutableStateOf(false) }

    val trimmedLabel = label.trim()
    val trimmedContent = content.trim()

    val labelError: String? = when {
        label.length > MAX_SNIPPET_LABEL_CHARS -> copy.quickMsgErrorLabelTooLong.replace(
            "%s",
            KothaKeyDigitFormatter.formatCount(MAX_SNIPPET_LABEL_CHARS, copy.isBangla),
        )
        attemptedSubmit && trimmedLabel.isEmpty() -> copy.quickMsgErrorLabelRequired
        else -> null
    }

    val contentError: String? = when {
        content.length > MAX_SNIPPET_CONTENT_CHARS -> copy.quickMsgErrorContentTooLong.replace(
            "%s",
            KothaKeyDigitFormatter.formatCount(MAX_SNIPPET_CONTENT_CHARS, copy.isBangla),
        )
        attemptedSubmit && trimmedContent.isEmpty() -> copy.quickMsgErrorContentRequired
        else -> null
    }

    val canSubmit = trimmedLabel.isNotEmpty() &&
        trimmedContent.isNotEmpty() &&
        label.length <= MAX_SNIPPET_LABEL_CHARS &&
        content.length <= MAX_SNIPPET_CONTENT_CHARS

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surfaceMuted,
        unfocusedContainerColor = colors.surfaceMuted,
        errorContainerColor = colors.dangerBg.copy(alpha = 0.45f),
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.borderHairline,
        errorBorderColor = colors.danger,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        errorTextColor = colors.textPrimary,
        cursorColor = colors.primary,
    )

    val labelCountText = "${KothaKeyDigitFormatter.formatCount(label.length, copy.isBangla)}/${
        KothaKeyDigitFormatter.formatCount(MAX_SNIPPET_LABEL_CHARS, copy.isBangla)
    }"
    val contentCountText = "${KothaKeyDigitFormatter.formatCount(content.length, copy.isBangla)}/${
        KothaKeyDigitFormatter.formatCount(MAX_SNIPPET_CONTENT_CHARS, copy.isBangla)
    }"

    Dialog(
        onDismissRequest = onDismiss,
        properties = StandardDialogProperties,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .testTag("saved_snippet_editor_dialog"),
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.borderHairline),
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (editing == null) copy.quickMsgDialogAddTitle else copy.quickMsgDialogEditTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )

                    // Label field + validation + localized counter
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = label,
                            onValueChange = { label = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("saved_snippet_label_input"),
                            singleLine = true,
                            isError = labelError != null,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                            ),
                            placeholder = {
                                Text(
                                    copy.quickMsgLabelHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = labelError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.danger,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("saved_snippet_label_error"),
                            )
                            Text(
                                text = labelCountText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (label.length > MAX_SNIPPET_LABEL_CHARS) colors.danger else colors.textSecondary,
                                modifier = Modifier.testTag("saved_snippet_label_counter"),
                            )
                        }
                    }

                    // Message content field + validation + localized counter
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = content,
                            onValueChange = { content = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("saved_snippet_content_input"),
                            minLines = 2,
                            maxLines = 4,
                            isError = contentError != null,
                            placeholder = {
                                Text(
                                    copy.quickMsgContentHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = contentError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.danger,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("saved_snippet_content_error"),
                            )
                            Text(
                                text = contentCountText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (content.length > MAX_SNIPPET_CONTENT_CHARS) colors.danger else colors.textSecondary,
                                modifier = Modifier.testTag("saved_snippet_content_counter"),
                            )
                        }
                    }

                    // Pin toggle row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Checkbox) { isPinned = !isPinned }
                            .padding(horizontal = 4.dp)
                            .testTag("saved_snippet_pin_checkbox_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Checkbox(
                            checked = isPinned,
                            onCheckedChange = { isPinned = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = colors.primary,
                                uncheckedColor = colors.textSecondary,
                                checkmarkColor = colors.onPrimary,
                            ),
                        )
                        Text(
                            text = copy.quickMsgPinToggleLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KothaKeyActionButton(
                            label = copy.btnCancel,
                            onClick = onDismiss,
                            variant = KothaKeyButtonVariant.SECONDARY,
                            pillShape = true,
                            modifier = Modifier.testTag("saved_snippet_cancel_btn"),
                        )
                        KothaKeyActionButton(
                            label = copy.quickMsgSaveBtn,
                            onClick = {
                                attemptedSubmit = true
                                if (canSubmit) {
                                    onSave(trimmedLabel, trimmedContent, isPinned)
                                }
                            },
                            variant = KothaKeyButtonVariant.PRIMARY,
                            pillShape = true,
                            modifier = Modifier.testTag("saved_snippet_save_btn"),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Offline Voice Pack & Privacy Help Dialog:
 * - Explains how to enable Bangla (`bn-BD` / `bn-IN`) & English voice typing,
 *   how to download offline speech recognition packs, and honest zero-permission privacy guarantees.
 * - Safe Intent launcher (`onOpenVoiceSettings` returns Boolean) with inline crash-free fallback message.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KothaKeyVoicePackHelpDialog(
    copy: AppCopy,
    onOpenVoiceSettings: () -> Boolean,
    onDismiss: () -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    var fallbackWarning by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = StandardDialogProperties,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .testTag("kothakey_voice_pack_dialog"),
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.borderHairline),
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DialogBadgeCircle(
                        background = colors.primaryContainer,
                        borderColor = colors.primary.copy(alpha = 0.22f),
                    ) {
                        KothaKeyMicIconCanvas(tint = colors.onPrimaryContainer, iconSize = 22.dp)
                    }

                    Text(
                        text = copy.voicePackGuideTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )

                    VoiceGuideStepItem(
                        stepNum = KothaKeyDigitFormatter.formatCount(1, copy.isBangla),
                        title = copy.voicePackStep1Title,
                        desc = copy.voicePackStep1Desc,
                    )
                    VoiceGuideStepItem(
                        stepNum = KothaKeyDigitFormatter.formatCount(2, copy.isBangla),
                        title = copy.voicePackStep2Title,
                        desc = copy.voicePackStep2Desc,
                    )

                    // Honest privacy callout
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.statusSuccessBg,
                        border = BorderStroke(1.dp, colors.statusSuccess.copy(alpha = 0.28f)),
                    ) {
                        Text(
                            text = copy.voicePackPrivacyNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.statusSuccess,
                            modifier = Modifier.padding(12.dp),
                        )
                    }

                    if (!fallbackWarning.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("kothakey_voice_fallback_banner"),
                            shape = RoundedCornerShape(12.dp),
                            color = colors.statusWarningBg,
                            border = BorderStroke(1.dp, colors.statusWarning.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = fallbackWarning.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.statusWarning,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KothaKeyActionButton(
                            label = copy.btnClose,
                            onClick = onDismiss,
                            variant = KothaKeyButtonVariant.SECONDARY,
                            pillShape = true,
                            modifier = Modifier.testTag("kothakey_voice_dialog_close"),
                        )
                        KothaKeyActionButton(
                            label = copy.voicePackGuideOpenBtn,
                            onClick = {
                                val launched = runCatching { onOpenVoiceSettings() }.getOrDefault(false)
                                if (launched) {
                                    onDismiss()
                                } else {
                                    fallbackWarning = copy.voiceSettingsUnavailableFallback
                                }
                            },
                            variant = KothaKeyButtonVariant.PRIMARY,
                            pillShape = true,
                            modifier = Modifier.testTag("kothakey_voice_dialog_open_settings"),
                        )
                    }
                }
            }
        }
    }
}

/**
 * About & Privacy Dialog triggered from the header Offline badge pill:
 * surfaces KothaKey's zero-internet, zero-microphone, auto-incognito, and local-only guarantees cleanly.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KothaKeyAboutPrivacyDialog(
    copy: AppCopy,
    versionName: String,
    onDismiss: () -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = StandardDialogProperties,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .testTag("kothakey_about_privacy_dialog"),
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.borderHairline),
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        DialogBadgeCircle(
                            background = colors.statusSuccessBg,
                            borderColor = colors.statusSuccess.copy(alpha = 0.28f),
                        ) {
                            KothaKeyShieldCheckIconCanvas(tint = colors.statusSuccess, iconSize = 22.dp)
                        }
                        KothaKeyStatusPill(
                            label = "${copy.aboutPrivacyVersionPrefix} $versionName",
                            tone = KothaKeyPillTone.NEUTRAL,
                            modifier = Modifier.testTag("kothakey_about_version_pill"),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = copy.aboutPrivacyTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = copy.appTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }

                    HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)

                    PrivacyBulletRow(copy.aboutPrivacyPoint1Title, copy.aboutPrivacyPoint1Desc)
                    PrivacyBulletRow(copy.aboutPrivacyPoint2Title, copy.aboutPrivacyPoint2Desc)
                    PrivacyBulletRow(copy.aboutPrivacyPoint3Title, copy.aboutPrivacyPoint3Desc)
                    PrivacyBulletRow(copy.aboutPrivacyPoint4Title, copy.aboutPrivacyPoint4Desc)

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KothaKeyActionButton(
                            label = copy.btnClose,
                            onClick = onDismiss,
                            variant = KothaKeyButtonVariant.PRIMARY,
                            pillShape = true,
                            modifier = Modifier.testTag("kothakey_about_dialog_close"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogBadgeCircle(
    background: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.size(46.dp),
        shape = CircleShape,
        color = background,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun VoiceGuideStepItem(
    stepNum: String,
    title: String,
    desc: String,
) {
    val colors = LocalKothaKeyAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(colors.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stepNum,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onPrimaryContainer,
                maxLines = 1,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun PrivacyBulletRow(
    title: String,
    desc: String,
) {
    val colors = LocalKothaKeyAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "✓",
            style = MaterialTheme.typography.titleSmall,
            color = colors.statusSuccess,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

/** Crisp vector trash-bin icon drawn on Compose Canvas (zero raster/drawable overhead). */
@Composable
fun KothaKeyTrashIconCanvas(
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val strokePx = (size.minDimension * 0.085f).coerceAtLeast(1.4.dp.toPx())
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Top handle + lid bar
        drawLine(
            color = tint,
            start = Offset(w * 0.16f, h * 0.25f),
            end = Offset(w * 0.84f, h * 0.25f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.36f, h * 0.10f),
            size = Size(w * 0.28f, h * 0.15f),
            cornerRadius = CornerRadius(strokePx, strokePx),
            style = stroke,
        )
        // Bin body
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.23f, h * 0.28f),
            size = Size(w * 0.54f, h * 0.60f),
            cornerRadius = CornerRadius(strokePx * 1.4f, strokePx * 1.4f),
            style = stroke,
        )
        // Inner vertical ribs
        drawLine(
            color = tint,
            start = Offset(w * 0.42f, h * 0.43f),
            end = Offset(w * 0.42f, h * 0.74f),
            strokeWidth = strokePx * 0.9f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.58f, h * 0.43f),
            end = Offset(w * 0.58f, h * 0.74f),
            strokeWidth = strokePx * 0.9f,
            cap = StrokeCap.Round,
        )
    }
}

/** Crisp semantic Import-Down / Restore icon drawn on Compose Canvas. */
@Composable
fun KothaKeyRestoreIconCanvas(
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp,
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val strokePx = (size.minDimension * 0.085f).coerceAtLeast(1.5.dp.toPx())
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Downward arrow shaft + arrowhead
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.14f),
            end = Offset(w * 0.50f, h * 0.62f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )
        val arrowHead = Path().apply {
            moveTo(w * 0.30f, h * 0.44f)
            lineTo(w * 0.50f, h * 0.64f)
            lineTo(w * 0.70f, h * 0.44f)
        }
        drawPath(arrowHead, tint, style = stroke)
        // Receiving tray
        val tray = Path().apply {
            moveTo(w * 0.18f, h * 0.66f)
            lineTo(w * 0.18f, h * 0.84f)
            lineTo(w * 0.82f, h * 0.84f)
            lineTo(w * 0.82f, h * 0.66f)
        }
        drawPath(tray, tint, style = stroke)
    }
}

/** Crisp microphone vector drawn on Compose Canvas for Voice Pack Help Dialog. */
@Composable
fun KothaKeyMicIconCanvas(
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp,
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val strokePx = (size.minDimension * 0.085f).coerceAtLeast(1.5.dp.toPx())
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Capsule
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.36f, h * 0.12f),
            size = Size(w * 0.28f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = stroke,
        )
        // Cradle arc
        drawArc(
            color = tint,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.22f, h * 0.32f),
            size = Size(w * 0.56f, h * 0.38f),
            style = stroke,
        )
        // Stand stem + base
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.70f),
            end = Offset(w * 0.50f, h * 0.86f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.34f, h * 0.86f),
            end = Offset(w * 0.66f, h * 0.86f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )
    }
}

/** Crisp privacy shield + checkmark vector drawn on Compose Canvas for About & Privacy Dialog. */
@Composable
fun KothaKeyShieldCheckIconCanvas(
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp,
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val strokePx = (size.minDimension * 0.085f).coerceAtLeast(1.5.dp.toPx())
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.82f, h * 0.24f)
            lineTo(w * 0.82f, h * 0.50f)
            cubicTo(w * 0.82f, h * 0.70f, w * 0.66f, h * 0.82f, w * 0.50f, h * 0.88f)
            cubicTo(w * 0.34f, h * 0.82f, w * 0.18f, h * 0.70f, w * 0.18f, h * 0.50f)
            lineTo(w * 0.18f, h * 0.24f)
            close()
        }
        drawPath(shield, tint, style = stroke)
        val check = Path().apply {
            moveTo(w * 0.35f, h * 0.50f)
            lineTo(w * 0.46f, h * 0.61f)
            lineTo(w * 0.67f, h * 0.39f)
        }
        drawPath(check, tint, style = stroke)
    }
}
