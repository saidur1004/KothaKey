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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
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
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import io.github.saidur1004.kothakey.ui.components.KothaKeyAboutPrivacyDialog
import io.github.saidur1004.kothakey.ui.components.KothaKeyAppHeader
import io.github.saidur1004.kothakey.ui.components.KothaKeySegmentedTabBar
import io.github.saidur1004.kothakey.ui.components.KothaKeyVoicePackHelpDialog
import io.github.saidur1004.kothakey.ui.components.ResponsiveScreenContainer
import io.github.saidur1004.kothakey.ui.screens.SavedClearTarget
import io.github.saidur1004.kothakey.ui.screens.SavedScreen
import io.github.saidur1004.kothakey.ui.screens.ThemesScreen
import io.github.saidur1004.kothakey.ui.screens.TryScreen
import io.github.saidur1004.kothakey.ui.screens.TypingScreen
import io.github.saidur1004.kothakey.ui.theme.KothaKeyAppTheme
import io.github.saidur1004.kothakey.ui.theme.LocalKothaKeyAppColors
import io.github.saidur1004.kothakey.ui.theme.resolveAppDarkMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !resolvedAppDark
                    isAppearanceLightNavigationBars = !resolvedAppDark
                }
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
                        onSelectAppThemeMode = { mode ->
                            scope.launch { repository.setAppThemeMode(mode) }
                        },
                        onUpdateConfig = { transform ->
                            scope.launch { repository.updateConfig(transform) }
                        },
                        onSelectTheme = { id ->
                            scope.launch { repository.setTheme(id) }
                        },
                        onSaveSnippet = { id, label, content, isPinned ->
                            scope.launch {
                                snippetRepository.saveSnippet(
                                    id = id,
                                    label = label,
                                    content = content,
                                    isPinned = isPinned,
                                )
                            }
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
                        onClearLocalData = { target ->
                            scope.launch {
                                when (target) {
                                    SavedClearTarget.CLIPBOARD -> clipboardRepository.clearAll()
                                    SavedClearTarget.MEMORY -> dictionaryRepository.clearAll()
                                    SavedClearTarget.EMOJIS -> recentEmojiRepository.clearAll()
                                    SavedClearTarget.ALL -> {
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
                        onOpenAppInfo = {
                            val appInfoIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", packageName, null)
                            }
                            runCatching { startActivity(appInfoIntent) }
                                .onFailure { runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                        },
                        onOpenVoiceSettings = {
                            val openedVoice = runCatching {
                                startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
                            }.isSuccess
                            if (openedVoice) {
                                true
                            } else {
                                val openedIme = runCatching {
                                    startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                                }.isSuccess
                                if (openedIme) {
                                    true
                                } else {
                                    runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }.isSuccess
                                }
                            }
                        },
                        onShowInputMethodPicker = {
                            // Post to decorView so Pixel / Android 15–16 always has a live attached window token
                            window.decorView.post {
                                runCatching {
                                    getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
                                }
                            }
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
    onSelectAppThemeMode: (AppThemeMode) -> Unit,
    onUpdateConfig: ((KeyboardConfig) -> KeyboardConfig) -> Unit,
    onSelectTheme: (KothaKeyThemeId) -> Unit,
    onSaveSnippet: (id: Long, label: String, content: String, isPinned: Boolean) -> Unit,
    onToggleSnippetPin: (SnippetEntity) -> Unit,
    onDeleteSnippet: (Long) -> Unit,
    onDeleteLearnedWord: (String) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onClearLocalData: (SavedClearTarget) -> Unit,
    onOpenInputSettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenVoiceSettings: () -> Boolean,
    onShowInputMethodPicker: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isImeRegistered by remember { mutableStateOf(true) }
    var isImeEnabled by remember { mutableStateOf(false) }
    var isImeSelected by remember { mutableStateOf(false) }
    var enabledSubtypeCount by remember { mutableIntStateOf(1) }
    var activeTab by rememberSaveable { mutableIntStateOf(0) } // 0=Try, 1=Themes, 2=Typing, 3=Saved
    var showAboutPrivacyDialog by rememberSaveable { mutableStateOf(false) }
    var showTypingVoiceGuideDialog by rememberSaveable { mutableStateOf(false) }

    if (showAboutPrivacyDialog) {
        KothaKeyAboutPrivacyDialog(
            copy = copy,
            versionName = BuildConfig.VERSION_NAME,
            onDismiss = { showAboutPrivacyDialog = false },
        )
    }

    if (showTypingVoiceGuideDialog) {
        KothaKeyVoicePackHelpDialog(
            copy = copy,
            onOpenVoiceSettings = onOpenVoiceSettings,
            onDismiss = { showTypingVoiceGuideDialog = false },
        )
    }

    fun refreshImeStatus() {
        val imm = context.getSystemService(InputMethodManager::class.java)
        val packageName = context.packageName
        val allImes = runCatching { imm?.inputMethodList.orEmpty() }.getOrDefault(emptyList())
        val registeredImi = allImes.firstOrNull { it.packageName == packageName }
        isImeRegistered = registeredImi != null || allImes.isEmpty()

        val enabledImes = runCatching { imm?.enabledInputMethodList.orEmpty() }.getOrDefault(emptyList())
        val enabledImi = enabledImes.firstOrNull { it.packageName == packageName }
        val secureEnabled = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_INPUT_METHODS)
        }.getOrNull().orEmpty()
        isImeEnabled = enabledImi != null || secureEnabled.contains("$packageName/")

        enabledSubtypeCount = if (enabledImi != null && imm != null) {
            runCatching {
                imm.getEnabledInputMethodSubtypeList(enabledImi, true).size
            }.getOrDefault(enabledImi.subtypeCount.coerceAtLeast(1))
        } else if (isImeEnabled) {
            1
        } else {
            0
        }

        val defaultIme = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull()
        isImeSelected = defaultIme?.startsWith("$packageName/") == true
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
                onOfflineBadgeClick = { showAboutPrivacyDialog = true },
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
                        isImeRegistered = isImeRegistered,
                        enabledSubtypeCount = enabledSubtypeCount,
                        selectedThemeId = config.themeId,
                        tryText = tryTypingText,
                        tryStatusMessage = tryStatusMessage,
                        isExpandedLayout = isExpandedLayout,
                        onTryTextChange = onTryTextChange,
                        onClearTryText = onClearTryText,
                        onTryActionFeedback = onTryActionFeedback,
                        onLaunchInAppVoice = onLaunchInAppVoice,
                        onOpenInputSettings = onOpenInputSettings,
                        onOpenAppInfo = onOpenAppInfo,
                        onShowInputMethodPicker = onShowInputMethodPicker,
                        onSelectKeyboardTheme = onSelectTheme,
                        onSeeAllThemes = { activeTab = 1 },
                    )
                }

                1 -> {
                    ThemesScreen(
                        config = config,
                        copy = copy,
                        keyboardPalette = palette,
                        isExpandedLayout = isExpandedLayout,
                        onSelectAppThemeMode = onSelectAppThemeMode,
                        onSelectKeyboardTheme = onSelectTheme,
                        onUpdateConfig = onUpdateConfig,
                    )
                }

                2 -> {
                    TypingScreen(
                        config = config,
                        copy = copy,
                        isExpandedLayout = isExpandedLayout,
                        onUpdateConfig = onUpdateConfig,
                        onOpenVoiceSettings = { showTypingVoiceGuideDialog = true },
                    )
                }

                else -> {
                    SavedScreen(
                        config = config,
                        copy = copy,
                        snippets = snippets,
                        learnedWords = learnedWords,
                        clipboardCount = clipboardCount,
                        recentEmojiCount = recentEmojiCount,
                        backupStatusMessage = backupStatusMessage,
                        isExpandedLayout = isExpandedLayout,
                        onUpdateConfig = onUpdateConfig,
                        onSaveSnippet = onSaveSnippet,
                        onToggleSnippetPin = onToggleSnippetPin,
                        onDeleteSnippet = onDeleteSnippet,
                        onDeleteLearnedWord = onDeleteLearnedWord,
                        onExportBackup = onExportBackup,
                        onImportBackup = onImportBackup,
                        onClearData = onClearLocalData,
                        onOpenVoiceSettings = onOpenVoiceSettings,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
