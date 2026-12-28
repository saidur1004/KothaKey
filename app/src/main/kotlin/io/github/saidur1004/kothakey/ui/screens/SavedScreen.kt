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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import io.github.saidur1004.kothakey.AppCopy
import io.github.saidur1004.kothakey.core.data.KeyboardConfig
import io.github.saidur1004.kothakey.core.data.db.SnippetEntity
import io.github.saidur1004.kothakey.core.data.db.UserWordEntity
import io.github.saidur1004.kothakey.ui.components.KothaKeyActionButton
import io.github.saidur1004.kothakey.ui.components.KothaKeyButtonVariant
import io.github.saidur1004.kothakey.ui.components.KothaKeyConfirmDialog
import io.github.saidur1004.kothakey.ui.components.KothaKeyDigitFormatter
import io.github.saidur1004.kothakey.ui.components.KothaKeyPillTone
import io.github.saidur1004.kothakey.ui.components.KothaKeySectionCard
import io.github.saidur1004.kothakey.ui.components.KothaKeySettingSwitchRow
import io.github.saidur1004.kothakey.ui.components.KothaKeyStatusPill
import io.github.saidur1004.kothakey.ui.theme.LocalKothaKeyAppColors

enum class SavedClearTarget {
    CLIPBOARD,
    MEMORY,
    EMOJIS,
    ALL,
}

private sealed interface SavedDialogState {
    data class AddOrEditSnippet(val editing: SnippetEntity? = null) : SavedDialogState
    data class ConfirmDeleteSnippet(val snippet: SnippetEntity) : SavedDialogState
    data class ConfirmDeleteWord(val word: String) : SavedDialogState
    data class ConfirmClear(val target: SavedClearTarget) : SavedDialogState
    data object VoicePackGuide : SavedDialogState
}

private const val LEARNED_WORDS_PAGE_SIZE = 15

/**
 * Screen 4 (`Saved` / `সেভ করা`):
 * - Upper group: Quick Messages (Add/Edit modal, Pin/Edit/Delete), Backup & Restore (semantic Export/Import icons),
 *   Voice Typing & Privacy (honest zero-permission copy, Voice Pack Guide modal, Password vs Incognito badge, Learned Words toggle).
 * - Lower group: 2x2 Clear Local Data grid (unified locale digits, soft red danger tile) and
 *   paginated Learned Words list (smooth for 200+ words without nested-scroll lag, zero hardcoded scroll captions).
 * - Every destructive action routes through [KothaKeyConfirmDialog].
 */
@Composable
fun SavedScreen(
    config: KeyboardConfig,
    copy: AppCopy,
    snippets: List<SnippetEntity>,
    learnedWords: List<UserWordEntity>,
    clipboardCount: Int,
    recentEmojiCount: Int,
    backupStatusMessage: String?,
    isExpandedLayout: Boolean,
    onUpdateConfig: ((KeyboardConfig) -> KeyboardConfig) -> Unit,
    onSaveSnippet: (id: Long, label: String, content: String, isPinned: Boolean) -> Unit,
    onToggleSnippetPin: (SnippetEntity) -> Unit,
    onDeleteSnippet: (Long) -> Unit,
    onDeleteLearnedWord: (String) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onClearData: (SavedClearTarget) -> Unit,
    onOpenVoiceSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKothaKeyAppColors.current
    var dialogState by remember { mutableStateOf<SavedDialogState?>(null) }

    // Active modal dialogs (all flat tonal Material 3)
    when (val current = dialogState) {
        is SavedDialogState.AddOrEditSnippet -> {
            QuickSnippetEditorDialog(
                copy = copy,
                editing = current.editing,
                onSave = { label, content ->
                    val existing = current.editing
                    onSaveSnippet(
                        existing?.id ?: 0L,
                        label,
                        content,
                        existing?.isPinned ?: false,
                    )
                    dialogState = null
                },
                onDismiss = { dialogState = null },
            )
        }

        is SavedDialogState.ConfirmDeleteSnippet -> {
            KothaKeyConfirmDialog(
                title = copy.dialogDeleteSnippetTitle,
                body = copy.dialogDeleteSnippetBody.replace("%s", current.snippet.label),
                confirmLabel = copy.btnDelete,
                cancelLabel = copy.btnCancel,
                onConfirm = {
                    onDeleteSnippet(current.snippet.id)
                    dialogState = null
                },
                onDismiss = { dialogState = null },
                isDestructive = true,
            )
        }

        is SavedDialogState.ConfirmDeleteWord -> {
            KothaKeyConfirmDialog(
                title = copy.dialogDeleteWordTitle,
                body = copy.dialogDeleteWordBody.replace("%s", current.word),
                confirmLabel = copy.btnDelete,
                cancelLabel = copy.btnCancel,
                onConfirm = {
                    onDeleteLearnedWord(current.word)
                    dialogState = null
                },
                onDismiss = { dialogState = null },
                isDestructive = true,
            )
        }

        is SavedDialogState.ConfirmClear -> {
            val (title, body) = when (current.target) {
                SavedClearTarget.CLIPBOARD -> copy.dialogClearClipboardTitle to
                    copy.dialogClearClipboardBody.replace(
                        "%s",
                        KothaKeyDigitFormatter.formatCount(clipboardCount, copy.isBangla),
                    )
                SavedClearTarget.MEMORY -> copy.dialogClearMemoryTitle to
                    copy.dialogClearMemoryBody.replace(
                        "%s",
                        KothaKeyDigitFormatter.formatCount(learnedWords.size, copy.isBangla),
                    )
                SavedClearTarget.EMOJIS -> copy.dialogClearEmojisTitle to
                    copy.dialogClearEmojisBody.replace(
                        "%s",
                        KothaKeyDigitFormatter.formatCount(recentEmojiCount, copy.isBangla),
                    )
                SavedClearTarget.ALL -> copy.dialogClearAllTitle to copy.dialogClearAllBody
            }
            KothaKeyConfirmDialog(
                title = title,
                body = body,
                confirmLabel = copy.btnDelete,
                cancelLabel = copy.btnCancel,
                onConfirm = {
                    onClearData(current.target)
                    dialogState = null
                },
                onDismiss = { dialogState = null },
                isDestructive = true,
            )
        }

        SavedDialogState.VoicePackGuide -> {
            KothaKeyConfirmDialog(
                title = copy.voicePackGuideTitle,
                body = copy.voicePackGuideBody,
                confirmLabel = copy.voicePackGuideOpenBtn,
                cancelLabel = copy.btnClose,
                onConfirm = {
                    dialogState = null
                    onOpenVoiceSettings()
                },
                onDismiss = { dialogState = null },
                isDestructive = false,
            )
        }

        null -> Unit
    }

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
                text = copy.savedHeaderTitle,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                modifier = Modifier.testTag("saved_header_title"),
            )
            Text(
                text = copy.savedHeaderSubtitle,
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
                    QuickMessagesCard(
                        copy = copy,
                        snippets = snippets,
                        onAddNew = { dialogState = SavedDialogState.AddOrEditSnippet(null) },
                        onTogglePin = onToggleSnippetPin,
                        onEdit = { dialogState = SavedDialogState.AddOrEditSnippet(it) },
                        onRequestDelete = { dialogState = SavedDialogState.ConfirmDeleteSnippet(it) },
                    )
                    BackupRestoreCard(
                        copy = copy,
                        statusMessage = backupStatusMessage,
                        onExport = onExportBackup,
                        onImport = onImportBackup,
                    )
                    VoiceAndPrivacyCard(
                        config = config,
                        copy = copy,
                        onUpdateConfig = onUpdateConfig,
                        onOpenVoiceGuide = { dialogState = SavedDialogState.VoicePackGuide },
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ClearLocalDataCard(
                        copy = copy,
                        clipboardCount = clipboardCount,
                        learnedWordCount = learnedWords.size,
                        recentEmojiCount = recentEmojiCount,
                        onRequestClear = { dialogState = SavedDialogState.ConfirmClear(it) },
                    )
                    LearnedWordsCard(
                        copy = copy,
                        words = learnedWords,
                        onRequestDeleteWord = { dialogState = SavedDialogState.ConfirmDeleteWord(it) },
                        onRequestClearAll = { dialogState = SavedDialogState.ConfirmClear(SavedClearTarget.MEMORY) },
                    )
                }
            }
        } else {
            QuickMessagesCard(
                copy = copy,
                snippets = snippets,
                onAddNew = { dialogState = SavedDialogState.AddOrEditSnippet(null) },
                onTogglePin = onToggleSnippetPin,
                onEdit = { dialogState = SavedDialogState.AddOrEditSnippet(it) },
                onRequestDelete = { dialogState = SavedDialogState.ConfirmDeleteSnippet(it) },
            )
            BackupRestoreCard(
                copy = copy,
                statusMessage = backupStatusMessage,
                onExport = onExportBackup,
                onImport = onImportBackup,
            )
            VoiceAndPrivacyCard(
                config = config,
                copy = copy,
                onUpdateConfig = onUpdateConfig,
                onOpenVoiceGuide = { dialogState = SavedDialogState.VoicePackGuide },
            )
            ClearLocalDataCard(
                copy = copy,
                clipboardCount = clipboardCount,
                learnedWordCount = learnedWords.size,
                recentEmojiCount = recentEmojiCount,
                onRequestClear = { dialogState = SavedDialogState.ConfirmClear(it) },
            )
            LearnedWordsCard(
                copy = copy,
                words = learnedWords,
                onRequestDeleteWord = { dialogState = SavedDialogState.ConfirmDeleteWord(it) },
                onRequestClearAll = { dialogState = SavedDialogState.ConfirmClear(SavedClearTarget.MEMORY) },
            )
        }
    }
}

@Composable
private fun QuickMessagesCard(
    copy: AppCopy,
    snippets: List<SnippetEntity>,
    onAddNew: () -> Unit,
    onTogglePin: (SnippetEntity) -> Unit,
    onEdit: (SnippetEntity) -> Unit,
    onRequestDelete: (SnippetEntity) -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    val countText = KothaKeyDigitFormatter.formatCount(snippets.size, copy.isBangla)

    KothaKeySectionCard(
        title = "${copy.quickMsgTitle} ($countText)",
        subtitle = copy.quickMsgSubtitle,
        trailing = {
            Surface(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onAddNew)
                    .testTag("saved_quick_msg_add_btn"),
                shape = RoundedCornerShape(999.dp),
                color = colors.primaryContainer,
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = copy.quickMsgAddBtn,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onPrimaryContainer,
                        maxLines = 1,
                    )
                }
            }
        },
        modifier = Modifier.testTag("saved_card_quick_messages"),
    ) {
        if (snippets.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saved_quick_msg_empty"),
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceMuted,
                border = BorderStroke(1.dp, colors.borderHairline),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = copy.quickMsgEmptyTitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = copy.quickMsgEmptyHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                snippets.forEach { snippet ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("saved_snippet_${snippet.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceMuted,
                        border = BorderStroke(1.dp, colors.borderHairline),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = snippet.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (snippet.isPinned) {
                                    KothaKeyStatusPill(
                                        label = copy.quickMsgPinnedBadge,
                                        tone = KothaKeyPillTone.INFO,
                                    )
                                }
                            }
                            Text(
                                text = snippet.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            ) {
                                SnippetInlineAction(
                                    label = if (snippet.isPinned) copy.quickMsgUnpin else copy.quickMsgPin,
                                    color = colors.textPrimary,
                                    tag = "saved_snippet_pin_${snippet.id}",
                                    onClick = { onTogglePin(snippet) },
                                )
                                SnippetInlineAction(
                                    label = copy.quickMsgEdit,
                                    color = colors.primary,
                                    tag = "saved_snippet_edit_${snippet.id}",
                                    onClick = { onEdit(snippet) },
                                )
                                SnippetInlineAction(
                                    label = copy.btnDelete,
                                    color = colors.danger,
                                    tag = "saved_snippet_delete_${snippet.id}",
                                    onClick = { onRequestDelete(snippet) },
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
private fun SnippetInlineAction(
    label: String,
    color: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BackupRestoreCard(
    copy: AppCopy,
    statusMessage: String?,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current

    KothaKeySectionCard(
        title = copy.backupCardTitle,
        subtitle = copy.backupCardSubtitle,
        modifier = Modifier.testTag("saved_card_backup"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Export / Back Up tile (semantic upward-out-of-tray arrow!)
            BackupTileButton(
                title = copy.backupExportTitle,
                subtitle = copy.backupExportSub,
                isExport = true,
                tag = "saved_backup_export_btn",
                onClick = onExport,
                modifier = Modifier.weight(1f),
            )
            // Import / Restore tile (semantic downward-into-tray arrow!)
            BackupTileButton(
                title = copy.backupImportTitle,
                subtitle = copy.backupImportSub,
                isExport = false,
                tag = "saved_backup_import_btn",
                onClick = onImport,
                modifier = Modifier.weight(1f),
            )
        }

        if (!statusMessage.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saved_backup_status"),
                shape = RoundedCornerShape(10.dp),
                color = colors.primaryContainer,
            ) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun BackupTileButton(
    title: String,
    subtitle: String,
    isExport: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKothaKeyAppColors.current
    Surface(
        modifier = modifier
            .heightIn(min = 84.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceMuted,
        border = BorderStroke(1.dp, colors.borderHairline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FileTransferArrowCanvas(isExport = isExport, tint = colors.primary)
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Semantic transfer icon:
 * - Export (`isExport = true`): arrow pointing UP out of tray (save/export out to file).
 * - Import (`isExport = false`): arrow pointing DOWN into tray (open/import in from file).
 */
@Composable
private fun FileTransferArrowCanvas(isExport: Boolean, tint: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Bottom tray
        val tray = Path().apply {
            moveTo(w * 0.16f, h * 0.64f)
            lineTo(w * 0.16f, h * 0.84f)
            lineTo(w * 0.84f, h * 0.84f)
            lineTo(w * 0.84f, h * 0.64f)
        }
        drawPath(tray, color = tint, style = stroke)
        // Vertical shaft
        drawLine(
            color = tint,
            start = Offset(w * 0.5f, h * 0.16f),
            end = Offset(w * 0.5f, h * 0.66f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round,
        )
        // Arrowhead (UP for export, DOWN for import)
        val head = Path().apply {
            if (isExport) {
                moveTo(w * 0.30f, h * 0.34f)
                lineTo(w * 0.50f, h * 0.14f)
                lineTo(w * 0.70f, h * 0.34f)
            } else {
                moveTo(w * 0.30f, h * 0.48f)
                lineTo(w * 0.50f, h * 0.68f)
                lineTo(w * 0.70f, h * 0.48f)
            }
        }
        drawPath(head, color = tint, style = stroke)
    }
}

@Composable
private fun VoiceAndPrivacyCard(
    config: KeyboardConfig,
    copy: AppCopy,
    onUpdateConfig: ((KeyboardConfig) -> KeyboardConfig) -> Unit,
    onOpenVoiceGuide: () -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current

    KothaKeySectionCard(
        title = copy.voicePrivacyCardTitle,
        subtitle = copy.voicePrivacyCardSubtitle,
        modifier = Modifier.testTag("saved_card_voice_privacy"),
    ) {
        KothaKeySettingSwitchRow(
            title = copy.voiceRowTitle,
            subtitle = copy.voiceRowDesc,
            checked = config.voiceTypingEnabled,
            modifier = Modifier.testTag("saved_switch_voice_typing"),
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(voiceTypingEnabled = enabled) } },
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenVoiceGuide)
                .testTag("saved_voice_pack_guide_btn"),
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
                    text = copy.voicePackGuideLink,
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

        // Password & Incognito Guard row (always enforced)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = copy.passwordGuardTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = copy.passwordGuardDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            KothaKeyStatusPill(
                label = copy.badgeProtected,
                tone = KothaKeyPillTone.SUCCESS,
            )
        }

        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)

        KothaKeySettingSwitchRow(
            title = copy.learningToggleTitle,
            subtitle = copy.learningToggleDesc,
            checked = config.personalLearningEnabled,
            modifier = Modifier.testTag("saved_switch_personal_learning"),
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(personalLearningEnabled = enabled) } },
        )
    }
}

@Composable
private fun ClearLocalDataCard(
    copy: AppCopy,
    clipboardCount: Int,
    learnedWordCount: Int,
    recentEmojiCount: Int,
    onRequestClear: (SavedClearTarget) -> Unit,
) {
    val clipCountLabel = formatCountWithUnit(clipboardCount, copy.unitItems, copy.isBangla)
    val wordCountLabel = formatCountWithUnit(learnedWordCount, copy.unitWords, copy.isBangla)
    val emojiCountLabel = formatCountWithUnit(recentEmojiCount, copy.unitItems, copy.isBangla)

    KothaKeySectionCard(
        title = copy.clearDataTitle,
        subtitle = copy.clearDataSubtitle,
        modifier = Modifier.testTag("saved_card_clear_data"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ClearDataTile(
                    title = copy.clearTileClipboard,
                    subtitle = clipCountLabel,
                    isDanger = false,
                    tag = "saved_clear_clipboard_tile",
                    onClick = { onRequestClear(SavedClearTarget.CLIPBOARD) },
                    modifier = Modifier.weight(1f),
                )
                ClearDataTile(
                    title = copy.clearTileMemory,
                    subtitle = wordCountLabel,
                    isDanger = false,
                    tag = "saved_clear_memory_tile",
                    onClick = { onRequestClear(SavedClearTarget.MEMORY) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ClearDataTile(
                    title = copy.clearTileEmojis,
                    subtitle = emojiCountLabel,
                    isDanger = false,
                    tag = "saved_clear_emojis_tile",
                    onClick = { onRequestClear(SavedClearTarget.EMOJIS) },
                    modifier = Modifier.weight(1f),
                )
                ClearDataTile(
                    title = copy.clearTileAllTitle,
                    subtitle = copy.clearTileAllSub,
                    isDanger = true,
                    tag = "saved_clear_all_tile",
                    onClick = { onRequestClear(SavedClearTarget.ALL) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ClearDataTile(
    title: String,
    subtitle: String,
    isDanger: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKothaKeyAppColors.current
    Surface(
        modifier = modifier
            .heightIn(min = 78.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        color = if (isDanger) colors.dangerBg else colors.surfaceMuted,
        border = BorderStroke(
            1.dp,
            if (isDanger) colors.danger.copy(alpha = 0.4f) else colors.borderHairline,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (isDanger) {
                    TrashIconCanvas(tint = colors.danger)
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isDanger) colors.danger else colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (isDanger) colors.danger.copy(alpha = 0.85f) else colors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrashIconCanvas(tint: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Lid bar + handle
        drawLine(tint, Offset(w * 0.16f, h * 0.24f), Offset(w * 0.84f, h * 0.24f), 1.5.dp.toPx(), StrokeCap.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.36f, h * 0.10f),
            size = Size(w * 0.28f, h * 0.14f),
            cornerRadius = CornerRadius(2f, 2f),
            style = stroke,
        )
        // Bin body
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.24f, h * 0.28f),
            size = Size(w * 0.52f, h * 0.60f),
            cornerRadius = CornerRadius(2.5f, 2.5f),
            style = stroke,
        )
        // Vertical ribs
        drawLine(tint, Offset(w * 0.42f, h * 0.42f), Offset(w * 0.42f, h * 0.74f), 1.3.dp.toPx(), StrokeCap.Round)
        drawLine(tint, Offset(w * 0.58f, h * 0.42f), Offset(w * 0.58f, h * 0.74f), 1.3.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun LearnedWordsCard(
    copy: AppCopy,
    words: List<UserWordEntity>,
    onRequestDeleteWord: (String) -> Unit,
    onRequestClearAll: () -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    var visibleLimit by rememberSaveable(words.size) { mutableIntStateOf(LEARNED_WORDS_PAGE_SIZE) }
    val countText = KothaKeyDigitFormatter.formatCount(words.size, copy.isBangla)

    KothaKeySectionCard(
        title = "${copy.learnedWordsTitle} ($countText)",
        subtitle = copy.learnedWordsSubtitle,
        trailing = if (words.isNotEmpty()) {
            {
                Surface(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onRequestClearAll)
                        .testTag("saved_learned_clear_all_btn"),
                    shape = RoundedCornerShape(999.dp),
                    color = colors.dangerBg,
                    border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.45f)),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = copy.btnClearAll,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.danger,
                            maxLines = 1,
                        )
                    }
                }
            }
        } else {
            null
        },
        modifier = Modifier.testTag("saved_card_learned_words"),
    ) {
        if (words.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saved_learned_empty"),
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceMuted,
                border = BorderStroke(1.dp, colors.borderHairline),
            ) {
                Text(
                    text = copy.learnedWordsEmpty,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(14.dp),
                )
            }
        } else {
            val shownWords = words.take(visibleLimit)
            Column {
                shownWords.forEachIndexed { idx, entry ->
                    val langLabel = if (entry.languageCode == "en") copy.langTagEn else copy.langTagBn
                    val boostNum = KothaKeyDigitFormatter.formatCount(entry.frequencyBoost, copy.isBangla)
                    val metaPill = "$langLabel • $boostNum ${copy.unitTimes}"

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = entry.word,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        KothaKeyStatusPill(
                            label = metaPill,
                            tone = KothaKeyPillTone.NEUTRAL,
                        )
                        Spacer(Modifier.weight(1f))
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onRequestDeleteWord(entry.word) }
                                .testTag("saved_word_delete_${entry.word}"),
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Transparent,
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = copy.btnDelete,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.danger,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    if (idx < shownWords.lastIndex) {
                        HorizontalDivider(color = colors.borderHairline, thickness = 1.dp)
                    }
                }
            }

            // Interactive pagination for 200+ learned words (zero nested scroll lag, zero fake captions!)
            if (words.size > LEARNED_WORDS_PAGE_SIZE) {
                val remaining = (words.size - shownWords.size).coerceAtLeast(0)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (remaining > 0) {
                        val nextBatch = remaining.coerceAtMost(LEARNED_WORDS_PAGE_SIZE)
                        val remainingText = KothaKeyDigitFormatter.formatCount(remaining, copy.isBangla)
                        KothaKeyActionButton(
                            label = "${copy.btnShowMore} ($remainingText)",
                            onClick = { visibleLimit += nextBatch },
                            variant = KothaKeyButtonVariant.SECONDARY,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("saved_learned_show_more_btn"),
                        )
                    }
                    if (visibleLimit > LEARNED_WORDS_PAGE_SIZE) {
                        KothaKeyActionButton(
                            label = copy.btnShowLess,
                            onClick = { visibleLimit = LEARNED_WORDS_PAGE_SIZE },
                            variant = KothaKeyButtonVariant.SECONDARY,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("saved_learned_show_less_btn"),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickSnippetEditorDialog(
    copy: AppCopy,
    editing: SnippetEntity?,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalKothaKeyAppColors.current
    var label by rememberSaveable(editing?.id) { mutableStateOf(editing?.label.orEmpty()) }
    var content by rememberSaveable(editing?.id) { mutableStateOf(editing?.content.orEmpty()) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surfaceMuted,
        unfocusedContainerColor = colors.surfaceMuted,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.borderHairline,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.primary,
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .testTag("saved_snippet_editor_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceCard,
            border = BorderStroke(1.dp, colors.borderHairline),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (editing == null) copy.quickMsgDialogAddTitle else copy.quickMsgDialogEditTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("saved_snippet_label_input"),
                    singleLine = true,
                    placeholder = {
                        Text(copy.quickMsgLabelHint, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("saved_snippet_content_input"),
                    minLines = 2,
                    maxLines = 4,
                    placeholder = {
                        Text(copy.quickMsgContentHint, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                )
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
                            if (label.isNotBlank() && content.isNotBlank()) {
                                onSave(label.trim(), content.trim())
                            }
                        },
                        enabled = label.isNotBlank() && content.isNotBlank(),
                        variant = KothaKeyButtonVariant.PRIMARY,
                        pillShape = true,
                        modifier = Modifier.testTag("saved_snippet_save_btn"),
                    )
                }
            }
        }
    }
}

private fun formatCountWithUnit(count: Int, unit: String, isBangla: Boolean): String {
    val num = KothaKeyDigitFormatter.formatCount(count, isBangla)
    return if (isBangla) "$num$unit" else "$num $unit"
}
