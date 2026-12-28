package io.github.saidur1004.kothakey

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.saidur1004.kothakey.core.data.BackupImportResult
import io.github.saidur1004.kothakey.core.data.ClipboardRepository
import io.github.saidur1004.kothakey.core.data.KeyboardConfig
import io.github.saidur1004.kothakey.core.data.KeyboardPreferencesRepository
import io.github.saidur1004.kothakey.core.data.LocalJsonBackupManager
import io.github.saidur1004.kothakey.core.data.PerAppLanguageRepository
import io.github.saidur1004.kothakey.core.data.PersonalDictionaryRepository
import io.github.saidur1004.kothakey.core.data.RecentEmojiRepository
import io.github.saidur1004.kothakey.core.data.SnippetRepository
import io.github.saidur1004.kothakey.core.data.db.SnippetEntity
import io.github.saidur1004.kothakey.core.data.db.UserWordEntity
import io.github.saidur1004.kothakey.core.design.AppThemeMode
import io.github.saidur1004.kothakey.core.design.DynamicThemeResolver
import io.github.saidur1004.kothakey.core.design.KeyShapeStyle
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
import io.github.saidur1004.kothakey.ui.components.KothaKeyAppHeader
import io.github.saidur1004.kothakey.ui.components.KothaKeySegmentedTabBar
import io.github.saidur1004.kothakey.ui.components.ResponsiveScreenContainer
import io.github.saidur1004.kothakey.ui.screens.TryScreen
import io.github.saidur1004.kothakey.ui.theme.KothaKeyAppTheme
import io.github.saidur1004.kothakey.ui.theme.LocalKothaKeyAppColors
import io.github.saidur1004.kothakey.ui.theme.resolveAppDarkMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class PanicClearTarget(val title: String, val description: String) {
    CLIPBOARD("Clear Clipboard History?", "All saved and pinned clipboard entries will be permanently deleted."),
    MEMORY("Clear Personal Spelling Memory?", "All locally learned words and ranking boosts will be erased."),
    EMOJIS("Clear Recent Emojis?", "Your recent emoji history will be reset."),
    ALL("Clear All Local Data?", "Clipboard clips, personal spelling memory, recent emojis, per-app languages, and saved snippets will all be permanently deleted."),
}

class MainActivity : ComponentActivity() {
    private val imeRefreshTick = mutableIntStateOf(0)

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            imeRefreshTick.intValue++
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val repository = KeyboardPreferencesRepository(applicationContext)
        val dictionaryRepository = PersonalDictionaryRepository(applicationContext)
        val clipboardRepository = ClipboardRepository(applicationContext)
        val snippetRepository = SnippetRepository(applicationContext)
        val recentEmojiRepository = RecentEmojiRepository(applicationContext)
        val perAppLangRepository = PerAppLanguageRepository(applicationContext)

        setContent {
            val config by repository.configFlow.collectAsState(initial = KeyboardConfig())
            val learnedWords by dictionaryRepository.observeLearnedWords(200)
                .collectAsState(initial = emptyList())
            val snippets by snippetRepository.observeSnippets()
                .collectAsState(initial = emptyList())
            val clips by clipboardRepository.observeClips()
                .collectAsState(initial = emptyList())
            val recentEmojis by recentEmojiRepository.observeRecent()
                .collectAsState(initial = emptyList())

            val palette = remember(
                config.themeId,
                config.customBgColorArgb,
                config.customAccentColorArgb,
                config.keyOpacity,
            ) {
                DynamicThemeResolver.resolve(
                    context = this,
                    themeId = config.themeId,
                    customBgArgb = config.customBgColorArgb,
                    customAccentArgb = config.customAccentColorArgb,
                    keyOpacity = config.keyOpacity,
                )
            }
            val copy = remember(config.appUiLanguage) { AppStrings.forLang(config.appUiLanguage) }
            val scope = rememberCoroutineScope()
            var backupStatusMessage by remember { mutableStateOf<String?>(null) }
            var tryTypingText by rememberSaveable { mutableStateOf("") }
            var tryStatusMessage by rememberSaveable { mutableStateOf<String?>(null) }

            // Scoped in-app speech recognition strictly targeting TryScreen's input box
            // (completely isolated from third-party IME PendingVoiceCommit).
            val inAppVoiceLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult(),
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    val spoken = result.data
                        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                        ?.firstOrNull()
                        ?.trim()
                    if (!spoken.isNullOrEmpty()) {
                        tryTypingText = if (tryTypingText.isBlank()) spoken else "$tryTypingText $spoken"
                        tryStatusMessage = null
                    } else {
                        tryStatusMessage = copy.tryVoiceCancelled
                    }
                } else {
                    tryStatusMessage = copy.tryVoiceCancelled
                }
            }

            val exportLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json"),
            ) { uri: Uri? ->
                if (uri == null) return@rememberLauncherForActivityResult
                scope.launch {
                    val resultMsg = withContext(Dispatchers.IO) {
                        runCatching {
                            val json = LocalJsonBackupManager.exportToJson(
                                config = config,
                                personalWords = learnedWords,
                                snippets = snippets,
                            )
                            contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(json.toByteArray(Charsets.UTF_8))
                            } ?: error("Cannot open output file")
                            "Exported ${learnedWords.size} words & ${snippets.size} snippets (Clipboard excluded)."
                        }.getOrElse { "Export failed: ${it.message}" }
                    }
                    backupStatusMessage = resultMsg
                }
            }

            val importLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri: Uri? ->
                if (uri == null) return@rememberLauncherForActivityResult
                scope.launch {
                    val resultMsg = withContext(Dispatchers.IO) {
                        runCatching {
                            val bytes = contentResolver.openInputStream(uri)?.use { input ->
                                input.readBytes()
                            } ?: return@runCatching "Cannot read selected file."
                            if (bytes.size > LocalJsonBackupManager.MAX_IMPORT_BYTES) {
                                return@runCatching "Import rejected: file exceeds 2 MB limit."
                            }
                            when (val parsed = LocalJsonBackupManager.importFromJson(bytes.toString(Charsets.UTF_8))) {
                                is BackupImportResult.Failure -> parsed.reason
                                is BackupImportResult.Success -> {
                                    val p = parsed.payload
                                    repository.updateConfig { p.config }
                                    p.personalWords.forEach { w ->
                                        dictionaryRepository.recordWordUsage(w.word, w.languageCode, w.lastUsedEpochMs)
                                    }
                                    p.snippets.forEach { s ->
                                        snippetRepository.saveSnippet(label = s.label, content = s.content, isPinned = s.isPinned)
                                    }
                                    "Restored settings, ${p.personalWords.size} words & ${p.snippets.size} snippets."
                                }
                            }
                        }.getOrElse { "Import error: ${it.message}" }
                    }
                    backupStatusMessage = resultMsg
                }
            }

            val isSystemDark = isSystemInDarkTheme()
            val resolvedAppDark = resolveAppDarkMode(config.appThemeMode, isSystemDark)
            SideEffect {
                val barStyle = if (resolvedAppDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            KothaKeyAppTheme(
                appThemeMode = config.appThemeMode,
                palette = palette,
                useFoundationColorScheme = true,
            ) {
                val appColors = LocalKothaKeyAppColors.current
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = appColors.background,
                ) {
                    KothaKeyCompanionScreen(
                        config = config,
                        copy = copy,
                        imeRefreshTick = imeRefreshTick.intValue,
                        learnedWords = learnedWords,
                        snippets = snippets,
                        clipboardCount = clips.size,
                        recentEmojiCount = recentEmojis.size,
                        palette = palette,
                        backupStatusMessage = backupStatusMessage,
                        tryTypingText = tryTypingText,
                        tryStatusMessage = tryStatusMessage,
                        onTryTextChange = {
                            tryTypingText = it
                            if (tryStatusMessage != null && it.isEmpty()) tryStatusMessage = null
                        },
                        onClearTryText = {
                            tryTypingText = ""
                            tryStatusMessage = null
                        },
                        onTryActionFeedback = { msg -> tryStatusMessage = msg },
                        onLaunchInAppVoice = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, config.defaultVoiceLocale)
                                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                            }
                            try {
                                inAppVoiceLauncher.launch(intent)
                            } catch (_: ActivityNotFoundException) {
                                tryStatusMessage = copy.tryVoiceUnavailable
                            } catch (_: SecurityException) {
                                tryStatusMessage = copy.tryVoiceUnavailable
                            }
                        },
                        onCycleAppThemeMode = {
                            scope.launch { repository.setAppThemeMode(config.appThemeMode.next()) }
                        },
                        onUpdateConfig = { transform ->
                            scope.launch { repository.updateConfig(transform) }
                        },
                        onSelectTheme = { id ->
                            scope.launch { repository.setTheme(id) }
                        },
                        onSaveSnippet = { label, content ->
                            scope.launch { snippetRepository.saveSnippet(label = label, content = content) }
                        },
                        onToggleSnippetPin = { snippet ->
                            scope.launch { snippetRepository.togglePin(snippet) }
                        },
                        onDeleteSnippet = { id ->
                            scope.launch { snippetRepository.deleteSnippet(id) }
                        },
                        onDeleteLearnedWord = { word ->
                            scope.launch { dictionaryRepository.deleteWord(word) }
                        },
                        onExportBackup = {
                            exportLauncher.launch("kothakey_backup_v1.json")
                        },
                        onImportBackup = {
                            importLauncher.launch(arrayOf("application/json", "text/plain"))
                        },
                        onPanicClear = { target ->
                            scope.launch {
                                when (target) {
                                    PanicClearTarget.CLIPBOARD -> clipboardRepository.clearAll()
                                    PanicClearTarget.MEMORY -> dictionaryRepository.clearAll()
                                    PanicClearTarget.EMOJIS -> recentEmojiRepository.clearAll()
                                    PanicClearTarget.ALL -> {
                                        clipboardRepository.clearAll()
                                        dictionaryRepository.clearAll()
                                        recentEmojiRepository.clearAll()
                                        snippetRepository.clearAll()
                                        perAppLangRepository.clearAll()
                                    }
                                }
                            }
                        },
                        onOpenInputSettings = {
                            runCatching { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
                        },
                        onOpenVoiceSettings = {
                            val opened = runCatching {
                                startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
                            }.isSuccess
                            if (!opened) {
                                runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
                            }
                        },
                        onShowInputMethodPicker = {
                            val imm = getSystemService(InputMethodManager::class.java)
                            imm?.showInputMethodPicker()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun KothaKeyCompanionScreen(
    config: KeyboardConfig,
    copy: AppCopy,
    imeRefreshTick: Int,
    learnedWords: List<UserWordEntity>,
    snippets: List<SnippetEntity>,
    clipboardCount: Int,
    recentEmojiCount: Int,
    palette: KothaKeyColorPalette,
    backupStatusMessage: String?,
    tryTypingText: String,
    tryStatusMessage: String?,
    onTryTextChange: (String) -> Unit,
    onClearTryText: () -> Unit,
    onTryActionFeedback: (String) -> Unit,
    onLaunchInAppVoice: () -> Unit,
    onCycleAppThemeMode: () -> Unit,
    onUpdateConfig: ((KeyboardConfig) -> KeyboardConfig) -> Unit,
    onSelectTheme: (KothaKeyThemeId) -> Unit,
    onSaveSnippet: (String, String) -> Unit,
    onToggleSnippetPin: (SnippetEntity) -> Unit,
    onDeleteSnippet: (Long) -> Unit,
    onDeleteLearnedWord: (String) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onPanicClear: (PanicClearTarget) -> Unit,
    onOpenInputSettings: () -> Unit,
    onOpenVoiceSettings: () -> Unit,
    onShowInputMethodPicker: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isImeEnabled by remember { mutableStateOf(false) }
    var isImeSelected by remember { mutableStateOf(false) }
    var activeTab by remember { mutableIntStateOf(0) } // 0=Sandbox, 1=Studio, 2=Controls, 3=Vault
    var pendingClearTarget by remember { mutableStateOf<PanicClearTarget?>(null) }

    fun refreshImeStatus() {
        val imm = context.getSystemService(InputMethodManager::class.java)
        val packageName = context.packageName
        isImeEnabled = imm?.enabledInputMethodList?.any {
            it.packageName == packageName
        } == true
        val defaultIme = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull()
        isImeSelected = defaultIme?.startsWith(packageName) == true
    }

    SideEffect {
        // Re-evaluates immediately when returning from system Choose Input Method dialog (onWindowFocusChanged)
        val unusedTick = imeRefreshTick
        if (unusedTick >= 0) {
            refreshImeStatus()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshImeStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    pendingClearTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingClearTarget = null },
            containerColor = Color(palette.appSurface),
            titleContentColor = Color(palette.primaryText),
            textContentColor = Color(palette.secondaryText),
            title = { Text(target.title, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = { Text(target.description, fontSize = 13.sp, lineHeight = 18.sp) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onPanicClear(target)
                        pendingClearTarget = null
                    },
                ) {
                    Text("Delete", color = Color(palette.accent), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingClearTarget = null }) {
                    Text("Cancel", color = Color(palette.secondaryText))
                }
            },
        )
    }

    ResponsiveScreenContainer(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 14.dp),
    ) { isExpandedLayout ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            KothaKeyAppHeader(
                appTitle = copy.appTitle,
                subtitle = copy.brandSubtitle,
                offlineBadgeLabel = copy.offlineBadge,
                languageToggleLabel = copy.languageToggleLabel,
                onToggleLanguage = {
                    val next = if (config.appUiLanguage == "bn") "en" else "bn"
                    onUpdateConfig { it.copy(appUiLanguage = next) }
                },
                appThemeMode = config.appThemeMode,
                onCycleAppThemeMode = onCycleAppThemeMode,
            )

            KothaKeySegmentedTabBar(
                tabs = listOf(copy.tabTry, copy.tabThemes, copy.tabTyping, copy.tabSaved),
                selectedIndex = activeTab,
                onSelectTab = { activeTab = it },
            )

            when (activeTab) {
                0 -> {
                    TryScreen(
                        copy = copy,
                        isImeEnabled = isImeEnabled,
                        isImeSelected = isImeSelected,
                        selectedThemeId = config.themeId,
                        tryText = tryTypingText,
                        tryStatusMessage = tryStatusMessage,
                        isExpandedLayout = isExpandedLayout,
                        onTryTextChange = onTryTextChange,
                        onClearTryText = onClearTryText,
                        onTryActionFeedback = onTryActionFeedback,
                        onLaunchInAppVoice = onLaunchInAppVoice,
                        onOpenInputSettings = onOpenInputSettings,
                        onShowInputMethodPicker = onShowInputMethodPicker,
                        onSelectKeyboardTheme = onSelectTheme,
                        onSeeAllThemes = { activeTab = 1 },
                    )
                }

                1 -> {
                    ThemePresetStrip(
                        palette = palette,
                        selectedTheme = config.themeId,
                        onSelectTheme = onSelectTheme,
                    )
                    ThemeStudioCard(
                        config = config,
                        copy = copy,
                        palette = palette,
                        onUpdateConfig = onUpdateConfig,
                    )
                }

                2 -> {
                    KeyboardControlsCard(
                        config = config,
                        copy = copy,
                        palette = palette,
                        onUpdateConfig = onUpdateConfig,
                    )
                }

                else -> {
                    LocalBackupCard(
                        copy = copy,
                        palette = palette,
                        statusMessage = backupStatusMessage,
                        onExport = onExportBackup,
                        onImport = onImportBackup,
                    )
                    QuickSnippetsVaultCard(
                        snippets = snippets,
                        copy = copy,
                        palette = palette,
                        onSaveSnippet = onSaveSnippet,
                        onTogglePin = onToggleSnippetPin,
                        onDeleteSnippet = onDeleteSnippet,
                    )
                    VoiceAndPrivacyCenterCard(
                        copy = copy,
                        palette = palette,
                        clipboardCount = clipboardCount,
                        learnedWordCount = learnedWords.size,
                        recentEmojiCount = recentEmojiCount,
                        onOpenVoiceSettings = onOpenVoiceSettings,
                        onRequestPanicClear = { pendingClearTarget = it },
                    )
                    PersonalDictionaryCard(
                        words = learnedWords,
                        copy = copy,
                        palette = palette,
                        onDeleteWord = onDeleteLearnedWord,
                        onRequestClearAll = { pendingClearTarget = PanicClearTarget.MEMORY },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ThemeStudioCard(
    config: KeyboardConfig,
    copy: AppCopy,
    palette: KothaKeyColorPalette,
    onUpdateConfig: ((KeyboardConfig) -> KeyboardConfig) -> Unit,
) {
    val cornerRadiusDp = config.effectiveCornerRadiusDp()
    val gapDp = config.keyGapDp
    val showBorders = config.showKeyBorders && config.keyShapeStyle != KeyShapeStyle.BORDERLESS

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(palette.appSurface),
        border = BorderStroke(1.dp, Color(palette.keyBorder)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = copy.studioTitle,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(palette.primaryText),
                )
                Text(
                    text = copy.studioReset,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            onUpdateConfig {
                                it.copy(
                                    customBgColorArgb = 0L,
                                    customAccentColorArgb = 0L,
                                    showKeyBorders = true,
                                    keyOpacity = 1.0f,
                                    keyGapDp = 5.0f,
                                    customCornerRadiusDp = -1f,
                                    banglaFontScaleBalance = 1.0f,
                                )
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(palette.accent),
                )
            }

            // Real-Time Interactive Mini Keyboard Preview
            Text(
                text = copy.studioPreviewLabel,
                fontSize = 11.5.sp,
                color = Color(palette.secondaryText),
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(palette.keyboardBackground),
                border = BorderStroke(1.dp, Color(palette.keyBorder)),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(gapDp.dp),
                ) {
                    // Mock Suggestion Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("বাংলাদেশ", "EN hello", "১১০০").forEachIndexed { idx, chip ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                color = if (idx == 0) Color(palette.accent).copy(alpha = 0.2f) else Color(palette.keyBackground),
                                border = BorderStroke(
                                    1.dp,
                                    if (idx == 0) Color(palette.accent) else Color(palette.keyBorder),
                                ),
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 5.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = chip,
                                        fontSize = (11.5f * config.banglaFontScaleBalance).sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (idx == 1) Color(palette.accent) else Color(palette.primaryText),
                                    )
                                }
                            }
                        }
                    }

                    // Mock QWERTY + Bangla Hint Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gapDp.dp),
                    ) {
                        listOf("k" to "ক", "o" to "অ", "t" to "ত", "h" to "হ", "a" to "আ", "r" to "র").forEach { (en, bn) ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(cornerRadiusDp.dp),
                                color = Color(palette.keyBackground),
                                border = if (showBorders) BorderStroke(1.dp, Color(palette.keyBorder)) else null,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                        .padding(3.dp),
                                ) {
                                    if (config.showBanglaKeyHints) {
                                        Text(
                                            text = bn,
                                            modifier = Modifier.align(Alignment.TopEnd),
                                            fontSize = (8.5f * config.banglaFontScaleBalance).sp,
                                            color = Color(palette.secondaryText),
                                        )
                                    }
                                    Text(
                                        text = en,
                                        modifier = Modifier.align(Alignment.Center),
                                        fontSize = 15.sp,
                                        color = Color(palette.primaryText),
                                    )
                                }
                            }
                        }
                    }

                    // Mock Spacebar + Accent Enter Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gapDp.dp),
                    ) {
                        Surface(
                            modifier = Modifier.weight(1.1f),
                            shape = RoundedCornerShape(cornerRadiusDp.dp),
                            color = Color(palette.specialKeyBackground),
                            border = if (showBorders) BorderStroke(1.dp, Color(palette.keyBorder)) else null,
                        ) {
                            Box(modifier = Modifier.height(36.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "বাং",
                                    fontSize = (12f * config.banglaFontScaleBalance).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(palette.accent),
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(3f),
                            shape = RoundedCornerShape(cornerRadiusDp.dp),
                            color = Color(palette.keyBackground),
                            border = if (showBorders) BorderStroke(1.dp, Color(palette.keyBorder)) else null,
                        ) {
                            Box(modifier = Modifier.height(36.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "বাংলা • ফোনেটিক",
                                    fontSize = (11.5f * config.banglaFontScaleBalance).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(palette.primaryText),
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1.4f),
                            shape = RoundedCornerShape(cornerRadiusDp.dp),
                            color = Color(palette.accent),
                        ) {
                            Box(modifier = Modifier.height(36.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Search",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(palette.onAccent),
                                )
                            }
                        }
                    }
                }
            }

            // Custom Background Color Swatches
            SwatchRow(
                title = "Custom Canvas Background",
                swatches = KothaKeyThemes.studioBackgroundSwatches,
                selectedArgb = config.customBgColorArgb,
                palette = palette,
                onPick = { argb -> onUpdateConfig { it.copy(customBgColorArgb = argb) } },
            )

            // Custom Accent Color Swatches
            SwatchRow(
                title = "Custom Accent Color",
                swatches = KothaKeyThemes.studioAccentSwatches,
                selectedArgb = config.customAccentColorArgb,
                palette = palette,
                onPick = { argb -> onUpdateConfig { it.copy(customAccentColorArgb = argb) } },
            )

            SettingSwitchRow(
                title = "Key Borders",
                subtitle = "Crisp tactile outlines around keycaps",
                checked = config.showKeyBorders && config.keyShapeStyle != KeyShapeStyle.BORDERLESS,
                palette = palette,
                onCheckedChange = { v ->
                    onUpdateConfig {
                        it.copy(
                            showKeyBorders = v,
                            keyShapeStyle = if (v && it.keyShapeStyle == KeyShapeStyle.BORDERLESS) {
                                KeyShapeStyle.ROUNDED
                            } else {
                                it.keyShapeStyle
                            },
                        )
                    }
                },
            )

            StudioSliderRow(
                label = "Key Opacity",
                valueLabel = "${(config.keyOpacity * 100).roundToInt()}%",
                value = config.keyOpacity,
                range = 0.65f..1.0f,
                palette = palette,
                onValueChange = { v -> onUpdateConfig { it.copy(keyOpacity = (v * 20f).roundToInt() / 20f) } },
            )
            StudioSliderRow(
                label = "Key Gap Spacing",
                valueLabel = "${config.keyGapDp}dp",
                value = config.keyGapDp,
                range = 2.5f..8.0f,
                palette = palette,
                onValueChange = { v -> onUpdateConfig { it.copy(keyGapDp = (v * 2f).roundToInt() / 2f) } },
            )
            StudioSliderRow(
                label = "Key Corner Radius",
                valueLabel = "${cornerRadiusDp.roundToInt()}dp",
                value = cornerRadiusDp,
                range = 0f..22f,
                palette = palette,
                onValueChange = { v -> onUpdateConfig { it.copy(customCornerRadiusDp = v.roundToInt().toFloat()) } },
            )
            StudioSliderRow(
                label = "Bangla / English Font Balance",
                valueLabel = "${(config.banglaFontScaleBalance * 100).roundToInt()}%",
                value = config.banglaFontScaleBalance,
                range = 0.85f..1.25f,
                palette = palette,
                onValueChange = { v -> onUpdateConfig { it.copy(banglaFontScaleBalance = (v * 20f).roundToInt() / 20f) } },
            )
        }
    }
}

@Composable
private fun SwatchRow(
    title: String,
    swatches: List<Pair<String, Long>>,
    selectedArgb: Long,
    palette: KothaKeyColorPalette,
    onPick: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = Color(palette.primaryText))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(swatches) { (name, argb) ->
                val selected = selectedArgb == argb
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onPick(argb) },
                    shape = RoundedCornerShape(10.dp),
                    color = Color(palette.surfaceElevated),
                    border = BorderStroke(
                        if (selected) 2.dp else 1.dp,
                        if (selected) Color(palette.accent) else Color(palette.keyBorder),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (argb == 0L) Color(palette.accent) else Color(argb))
                                .border(1.dp, Color(palette.keyBorder), CircleShape),
                        )
                        Text(name, fontSize = 11.sp, color = Color(palette.primaryText))
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    palette: KothaKeyColorPalette,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = Color(palette.primaryText))
            Text(valueLabel, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(palette.accent))
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color(palette.accent),
                activeTrackColor = Color(palette.accent),
                inactiveTrackColor = Color(palette.keyBorder),
            ),
        )
    }
}

@Composable
private fun LocalBackupCard(
    copy: AppCopy,
    palette: KothaKeyColorPalette,
    statusMessage: String?,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(palette.appSurface),
        border = BorderStroke(1.dp, Color(palette.keyBorder)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = copy.backupTitle,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(palette.primaryText),
            )
            Text(
                text = copy.backupDesc,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = Color(palette.secondaryText),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onExport,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(palette.accent),
                        contentColor = Color(palette.onAccent),
                    ),
                ) {
                    Text(copy.exportJson, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onImport),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(palette.surfaceElevated),
                    border = BorderStroke(1.dp, Color(palette.keyBorder)),
                ) {
                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = copy.importJson,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = Color(palette.primaryText),
                        )
                    }
                }
            }
            if (!statusMessage.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(palette.accent).copy(alpha = 0.12f),
                ) {
                    Text(
                        text = statusMessage,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        fontSize = 11.5.sp,
                        color = Color(palette.accent),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePresetStrip(
    palette: KothaKeyColorPalette,
    selectedTheme: KothaKeyThemeId,
    onSelectTheme: (KothaKeyThemeId) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(
            text = "Theme Presets & Material You",
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(palette.primaryText),
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 4.dp),
        ) {
            items(KothaKeyThemes.all) { preset ->
                val isSelected = preset.id == selectedTheme
                Surface(
                    modifier = Modifier
                        .width(148.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectTheme(preset.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = Color(preset.appSurface),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) Color(preset.accent) else Color(preset.keyBorder),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.keyboardBackground))
                                    .border(1.dp, Color(preset.keyBorder), CircleShape),
                            )
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.keyBackground))
                                    .border(1.dp, Color(preset.keyBorder), CircleShape),
                            )
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.accent)),
                            )
                        }
                        Text(preset.id.displayName, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(preset.primaryText))
                        Text(preset.id.subtitle, fontSize = 10.5.sp, lineHeight = 14.sp, color = Color(preset.secondaryText))
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardControlsCard(
    config: KeyboardConfig,
    copy: AppCopy,
    palette: KothaKeyColorPalette,
    onUpdateConfig: ((KeyboardConfig) -> KeyboardConfig) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(palette.appSurface),
        border = BorderStroke(1.dp, Color(palette.keyBorder)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(copy.controlsTitle, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(palette.primaryText))

            SettingSwitchRow("Per-App Language Memory", "Remember Bangla/English per app (WhatsApp vs Chrome)", config.perAppLanguageMemory, palette) {
                onUpdateConfig { c -> c.copy(perAppLanguageMemory = it) }
            }
            SettingSwitchRow("Number Row", "Show 1–0 (or ১–০) row above QWERTY", config.showNumberRow, palette) {
                onUpdateConfig { c -> c.copy(showNumberRow = it) }
            }
            SettingSwitchRow("Bangla Key Hints", "Show subtle Bangla phonetic hints on keycaps", config.showBanglaKeyHints, palette) {
                onUpdateConfig { c -> c.copy(showBanglaKeyHints = it) }
            }
            SettingSwitchRow("Bengali Digits (০–৯)", "Also toggleable in 1 tap from the keyboard toolbar", config.bengaliDigitsByDefault, palette) {
                onUpdateConfig { c -> c.copy(bengaliDigitsByDefault = it) }
            }
            SettingSwitchRow("Double-Space Punctuation", "Double-tap Space for । (Bangla) or . (English)", config.doubleSpacePunctuation, palette) {
                onUpdateConfig { c -> c.copy(doubleSpacePunctuation = it) }
            }
            SettingSwitchRow("Clipboard History", "Offline clipboard with 8KB limit & 60-item cap", config.clipboardHistoryEnabled, palette) {
                onUpdateConfig { c -> c.copy(clipboardHistoryEnabled = it) }
            }
            SettingSwitchRow("OTP / PIN Auto-Skip", "Skip 4–8 digit codes, cards & tokens automatically", config.clipboardOtpHeuristicSkip, palette) {
                onUpdateConfig { c -> c.copy(clipboardOtpHeuristicSkip = it) }
            }
            SettingSwitchRow("Haptic Feedback", "Zero-permission native tactile tap", config.hapticEnabled, palette) {
                onUpdateConfig { c -> c.copy(hapticEnabled = it) }
            }
            SettingSwitchRow("Key Press Sound", "System audio feedback on tap", config.soundEnabled, palette) {
                onUpdateConfig { c -> c.copy(soundEnabled = it) }
            }
            SettingSwitchRow("Auto-Capitalize (English)", "Disabled automatically in Bangla Phonetic mode", config.autoCapitalize, palette) {
                onUpdateConfig { c -> c.copy(autoCapitalize = it) }
            }

            OptionChipRow(
                title = "Clipboard Auto-Expire (Unpinned Clips)",
                options = listOf(1 to "1 Hour", 24 to "24 Hours", 72 to "3 Days"),
                selectedValue = config.clipboardAutoExpireHours,
                palette = palette,
                onSelect = { hours -> onUpdateConfig { it.copy(clipboardAutoExpireHours = hours) } },
            )
            OptionChipRow(
                title = "Default Voice Typing Language (Long-press 🎤 to switch)",
                options = listOf("bn-BD" to "বাংলা (BD)", "bn-IN" to "বাংলা (IN)", "en-US" to "English"),
                selectedValue = config.defaultVoiceLocale,
                palette = palette,
                onSelect = { loc -> onUpdateConfig { it.copy(defaultVoiceLocale = loc) } },
            )
            OptionChipRow(
                title = "Key Shape Style",
                options = KeyShapeStyle.entries.map { it to it.displayName },
                selectedValue = config.keyShapeStyle,
                palette = palette,
                onSelect = { shape -> onUpdateConfig { it.copy(keyShapeStyle = shape, customCornerRadiusDp = -1f) } },
            )
            StudioSliderRow(
                label = "Keyboard Height",
                valueLabel = "${(config.heightScale * 100).roundToInt()}%",
                value = config.heightScale,
                range = 0.85f..1.50f,
                palette = palette,
                onValueChange = { scale ->
                    val snapped = (scale * 20f).roundToInt() / 20f
                    onUpdateConfig { it.copy(heightScale = snapped) }
                },
            )
        }
    }
}

@Composable
private fun <T> OptionChipRow(
    title: String,
    options: List<Pair<T, String>>,
    selectedValue: T,
    palette: KothaKeyColorPalette,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = Color(palette.primaryText))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { (value, label) ->
                val selected = value == selectedValue
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(value) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) Color(palette.accent) else Color(palette.surfaceElevated),
                    border = BorderStroke(1.dp, if (selected) Color(palette.accent) else Color(palette.keyBorder)),
                ) {
                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color(palette.onAccent) else Color(palette.primaryText),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSnippetsVaultCard(
    snippets: List<SnippetEntity>,
    copy: AppCopy,
    palette: KothaKeyColorPalette,
    onSaveSnippet: (String, String) -> Unit,
    onTogglePin: (SnippetEntity) -> Unit,
    onDeleteSnippet: (Long) -> Unit,
) {
    var labelInput by remember { mutableStateOf("") }
    var contentInput by remember { mutableStateOf("") }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color(palette.accent),
        unfocusedBorderColor = Color(palette.keyBorder),
        focusedTextColor = Color(palette.primaryText),
        unfocusedTextColor = Color(palette.primaryText),
        focusedLabelColor = Color(palette.accent),
        unfocusedLabelColor = Color(palette.secondaryText),
        cursorColor = Color(palette.accent),
        focusedContainerColor = Color(palette.surfaceElevated),
        unfocusedContainerColor = Color(palette.surfaceElevated),
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(palette.appSurface),
        border = BorderStroke(1.dp, Color(palette.keyBorder)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("${copy.snippetsTitle} (${snippets.size})", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(palette.primaryText))
            OutlinedTextField(
                value = labelInput,
                onValueChange = { labelInput = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Snippet Label (e.g., Office Address)") },
                shape = RoundedCornerShape(10.dp),
                colors = textFieldColors,
            )
            OutlinedTextField(
                value = contentInput,
                onValueChange = { contentInput = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 3,
                label = { Text("Snippet Text") },
                shape = RoundedCornerShape(10.dp),
                colors = textFieldColors,
            )
            Button(
                onClick = {
                    if (labelInput.isNotBlank() && contentInput.isNotBlank()) {
                        onSaveSnippet(labelInput.trim(), contentInput.trim())
                        labelInput = ""
                        contentInput = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(palette.accent), contentColor = Color(palette.onAccent)),
            ) {
                Text("Save Snippet", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }

            snippets.forEach { snippet ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(palette.surfaceElevated),
                    border = BorderStroke(1.dp, Color(palette.keyBorder)),
                ) {
                    Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (snippet.isPinned) "📌 ${snippet.label}" else snippet.label,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(palette.accent),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (snippet.isPinned) "Unpin" else "Pin",
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onTogglePin(snippet) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(palette.primaryText),
                                )
                                Text(
                                    text = "Delete",
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onDeleteSnippet(snippet.id) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(palette.accent),
                                )
                            }
                        }
                        Text(snippet.content, fontSize = 12.5.sp, color = Color(palette.primaryText))
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceAndPrivacyCenterCard(
    copy: AppCopy,
    palette: KothaKeyColorPalette,
    clipboardCount: Int,
    learnedWordCount: Int,
    recentEmojiCount: Int,
    onOpenVoiceSettings: () -> Unit,
    onRequestPanicClear: (PanicClearTarget) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(palette.appSurface),
        border = BorderStroke(1.dp, Color(palette.keyBorder)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(copy.voicePrivacyTitle, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(palette.primaryText))
            Text(copy.voicePrivacyDesc, fontSize = 12.sp, lineHeight = 17.sp, color = Color(palette.secondaryText))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenVoiceSettings),
                shape = RoundedCornerShape(10.dp),
                color = Color(palette.surfaceElevated),
                border = BorderStroke(1.dp, Color(palette.keyBorder)),
            ) {
                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text(copy.openVoiceSettings, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color(palette.accent))
                }
            }

            Spacer(Modifier.height(2.dp))
            Text(copy.panicClearTitle, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color(palette.primaryText))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PanicActionButton("Clipboard ($clipboardCount)", palette, modifier = Modifier.weight(1f)) {
                    onRequestPanicClear(PanicClearTarget.CLIPBOARD)
                }
                PanicActionButton("Memory ($learnedWordCount)", palette, modifier = Modifier.weight(1f)) {
                    onRequestPanicClear(PanicClearTarget.MEMORY)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PanicActionButton("Emojis ($recentEmojiCount)", palette, modifier = Modifier.weight(1f)) {
                    onRequestPanicClear(PanicClearTarget.EMOJIS)
                }
                PanicActionButton("Clear All Data", palette, emphasized = true, modifier = Modifier.weight(1f)) {
                    onRequestPanicClear(PanicClearTarget.ALL)
                }
            }
        }
    }
}

@Composable
private fun PanicActionButton(
    label: String,
    palette: KothaKeyColorPalette,
    emphasized: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (emphasized) Color(palette.accent).copy(alpha = 0.16f) else Color(palette.surfaceElevated),
        border = BorderStroke(1.dp, if (emphasized) Color(palette.accent) else Color(palette.keyBorder)),
    ) {
        Box(modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (emphasized) Color(palette.accent) else Color(palette.primaryText),
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    palette: KothaKeyColorPalette,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(palette.primaryText))
            Text(subtitle, fontSize = 11.sp, color = Color(palette.secondaryText))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(palette.onAccent),
                checkedTrackColor = Color(palette.accent),
                uncheckedTrackColor = Color(palette.surfaceElevated),
                uncheckedBorderColor = Color(palette.keyBorder),
            ),
        )
    }
}

@Composable
private fun PersonalDictionaryCard(
    words: List<UserWordEntity>,
    copy: AppCopy,
    palette: KothaKeyColorPalette,
    onDeleteWord: (String) -> Unit,
    onRequestClearAll: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(palette.appSurface),
        border = BorderStroke(1.dp, Color(palette.keyBorder)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${copy.personalMemoryTitle} (${words.size})", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(palette.primaryText))
                    Text("100% offline • Disabled in Password & Incognito fields", fontSize = 11.sp, color = Color(palette.secondaryText))
                }
                if (words.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onRequestClearAll),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(palette.surfaceElevated),
                        border = BorderStroke(1.dp, Color(palette.keyBorder)),
                    ) {
                        Text(
                            text = "Clear",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(palette.accent),
                        )
                    }
                }
            }

            if (words.isEmpty()) {
                Text(
                    text = "No learned words yet. Pick suggestions while typing in non-sensitive fields to remember your preferred spellings.",
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = Color(palette.secondaryText),
                )
            } else {
                words.take(15).forEach { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(palette.surfaceElevated))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(entry.word, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(palette.primaryText))
                            Text("${entry.languageCode.uppercase()} • ×${entry.frequencyBoost}", fontSize = 10.5.sp, color = Color(palette.secondaryText))
                        }
                        Text(
                            text = "Delete",
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onDeleteWord(entry.word) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(palette.accent),
                        )
                    }
                }
            }
        }
    }
}
