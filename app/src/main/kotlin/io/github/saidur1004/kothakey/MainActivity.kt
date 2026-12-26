package io.github.saidur1004.kothakey

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.saidur1004.kothakey.core.data.KeyboardConfig
import io.github.saidur1004.kothakey.core.data.KeyboardPreferencesRepository
import io.github.saidur1004.kothakey.core.data.PersonalDictionaryRepository
import io.github.saidur1004.kothakey.core.data.db.UserWordEntity
import io.github.saidur1004.kothakey.core.design.KeyShapeStyle
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
import io.github.saidur1004.kothakey.ui.theme.KothaKeyAppTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val repository = KeyboardPreferencesRepository(applicationContext)
        val dictionaryRepository = PersonalDictionaryRepository(applicationContext)

        setContent {
            val config by repository.configFlow.collectAsState(initial = KeyboardConfig())
            val learnedWords by dictionaryRepository.observeLearnedWords(100)
                .collectAsState(initial = emptyList())
            val palette = remember(config.themeId) { KothaKeyThemes.byId(config.themeId) }
            val scope = rememberCoroutineScope()

            SideEffect {
                val barStyle = if (palette.id.isDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            KothaKeyAppTheme(palette = palette) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    KothaKeyCompanionScreen(
                        config = config,
                        learnedWords = learnedWords,
                        palette = palette,
                        onUpdateConfig = { transform ->
                            scope.launch { repository.updateConfig(transform) }
                        },
                        onSelectTheme = { id ->
                            scope.launch { repository.setTheme(id) }
                        },
                        onDeleteLearnedWord = { word ->
                            scope.launch { dictionaryRepository.deleteWord(word) }
                        },
                        onClearLearnedWords = {
                            scope.launch { dictionaryRepository.clearAll() }
                        },
                        onOpenInputSettings = {
                            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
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
    learnedWords: List<UserWordEntity>,
    palette: KothaKeyColorPalette,
    onUpdateConfig: ((KeyboardConfig) -> KeyboardConfig) -> Unit,
    onSelectTheme: (KothaKeyThemeId) -> Unit,
    onDeleteLearnedWord: (String) -> Unit,
    onClearLearnedWords: () -> Unit,
    onOpenInputSettings: () -> Unit,
    onShowInputMethodPicker: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isImeEnabled by remember { mutableStateOf(false) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Sandbox & Setup, 1 = Appearance & Controls

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val imm = context.getSystemService(InputMethodManager::class.java)
                val packageName = context.packageName
                isImeEnabled = imm?.enabledInputMethodList?.any {
                    it.packageName == packageName
                } == true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Brand Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "KothaKey",
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = Color(palette.primaryText),
                )
                Text(
                    text = "Phase 3 • Smart Offline Bangla/EN Engine",
                    fontSize = 12.sp,
                    color = Color(palette.secondaryText),
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(palette.accent).copy(alpha = 0.14f),
                border = BorderStroke(1.dp, Color(palette.accent).copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color(palette.accent)),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "0% Internet",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(palette.accent),
                    )
                }
            }
        }

        // Minimal Segmented Tab Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color(palette.surfaceElevated),
            border = BorderStroke(1.dp, Color(palette.keyBorder)),
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                SegmentedTabItem(
                    label = "Setup & Sandbox",
                    selected = activeTab == 0,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = { activeTab = 0 },
                )
                SegmentedTabItem(
                    label = "Themes & Controls",
                    selected = activeTab == 1,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = { activeTab = 1 },
                )
            }
        }

        if (activeTab == 0) {
            SetupCard(
                palette = palette,
                isImeEnabled = isImeEnabled,
                onOpenInputSettings = onOpenInputSettings,
                onShowInputMethodPicker = onShowInputMethodPicker,
            )
            LiveTypingSandboxCard(palette = palette)
            BanglaTestPromptsCard(palette = palette)
            ThemePresetStrip(
                palette = palette,
                selectedTheme = config.themeId,
                onSelectTheme = onSelectTheme,
            )
        } else {
            ThemePresetStrip(
                palette = palette,
                selectedTheme = config.themeId,
                onSelectTheme = onSelectTheme,
            )
            KeyboardControlsCard(
                config = config,
                palette = palette,
                onUpdateConfig = onUpdateConfig,
            )
            PersonalDictionaryCard(
                words = learnedWords,
                palette = palette,
                onDeleteWord = onDeleteLearnedWord,
                onClearAll = onClearLearnedWords,
            )
            PrivacyGuaranteeCard(palette = palette)
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SegmentedTabItem(
    label: String,
    selected: Boolean,
    palette: KothaKeyColorPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) Color(palette.accent) else Color.Transparent,
    ) {
        Box(
            modifier = Modifier.padding(vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Color(palette.onAccent) else Color(palette.secondaryText),
            )
        }
    }
}

@Composable
private fun SetupCard(
    palette: KothaKeyColorPalette,
    isImeEnabled: Boolean,
    onOpenInputSettings: () -> Unit,
    onShowInputMethodPicker: () -> Unit,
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
                text = if (isImeEnabled) "KothaKey Enabled" else "Enable KothaKey Keyboard",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(palette.primaryText),
            )
            Text(
                text = if (isImeEnabled) {
                    "Switch to KothaKey and test every field in the Live Sandbox below."
                } else {
                    "Step 1: Enable KothaKey in system input settings. Step 2: Switch keyboard."
                },
                fontSize = 12.sp,
                color = Color(palette.secondaryText),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenInputSettings,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(palette.accent),
                        contentColor = Color(palette.onAccent),
                    ),
                ) {
                    Text(
                        text = if (isImeEnabled) "IME Settings" else "Enable IME",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onShowInputMethodPicker),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(palette.surfaceElevated),
                    border = BorderStroke(1.dp, Color(palette.keyBorder)),
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Switch Keyboard",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = Color(palette.primaryText),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTypingSandboxCard(palette: KothaKeyColorPalette) {
    var composeMultilineText by remember { mutableStateOf("") }
    var passwordText by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }
    var sendText by remember { mutableStateOf("") }
    var lastImeActionLog by remember { mutableStateOf("Tap Search or Send Enter key to test IME actions.") }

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
        shape = RoundedCornerShape(20.dp),
        color = Color(palette.appSurface),
        border = BorderStroke(1.dp, Color(palette.keyBorder)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Live Typing Sandbox",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(palette.primaryText),
                )
                Text(
                    text = "Test multi-touch Shift, Spacebar cursor swipe, Backspace repeat, Compose vs EditText, and Auto-Incognito.",
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = Color(palette.secondaryText),
                )
            }

            // 1. Classic Android EditText (View InputConnection)
            Text(
                text = "1. Classic EditText (Multi-line)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(palette.secondaryText),
            )
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp),
                factory = { ctx ->
                    EditText(ctx).apply {
                        hint = "Type here (classic Android EditText)..."
                        inputType = InputType.TYPE_CLASS_TEXT or
                            InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                        gravity = Gravity.TOP or Gravity.START
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                        val pad = (12 * ctx.resources.displayMetrics.density).toInt()
                        setPadding(pad, pad, pad, pad)
                    }
                },
                update = { editText ->
                    editText.setTextColor(palette.primaryText.toInt())
                    editText.setHintTextColor(palette.secondaryText.toInt())
                    val bg = GradientDrawable().apply {
                        setColor(palette.surfaceElevated.toInt())
                        val r = 12f * editText.resources.displayMetrics.density
                        cornerRadius = r
                        setStroke(
                            (1f * editText.resources.displayMetrics.density).toInt().coerceAtLeast(1),
                            palette.keyBorder.toInt(),
                        )
                    }
                    editText.background = bg
                },
            )

            // 2. Jetpack Compose Multi-line OutlinedTextField
            OutlinedTextField(
                value = composeMultilineText,
                onValueChange = { composeMultilineText = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4,
                label = { Text("2. Jetpack Compose TextField (Multi-line)") },
                placeholder = { Text("Test rapid backspace & Spacebar swipe here...") },
                shape = RoundedCornerShape(12.dp),
                colors = textFieldColors,
            )

            // 3. Password Field (Auto-Incognito verification)
            OutlinedTextField(
                value = passwordText,
                onValueChange = { passwordText = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("3. Password Field (Triggers Auto-Incognito)") },
                placeholder = { Text("Verify 'Incognito • Sensitive Field' bar") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { lastImeActionLog = "IME Action triggered: DONE (Password)" },
                ),
                shape = RoundedCornerShape(12.dp),
                colors = textFieldColors,
            )

            // 4. Dynamic IME Action Fields (Search & Send)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("4a. Search") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { lastImeActionLog = "IME Action triggered: SEARCH (\"$searchText\")" },
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = textFieldColors,
                )
                OutlinedTextField(
                    value = sendText,
                    onValueChange = { sendText = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("4b. Send") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = { lastImeActionLog = "IME Action triggered: SEND (\"$sendText\")" },
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = textFieldColors,
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = Color(palette.accent).copy(alpha = 0.11f),
            ) {
                Text(
                    text = lastImeActionLog,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    fontSize = 12.sp,
                    color = Color(palette.accent),
                    fontWeight = FontWeight.Medium,
                )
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
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Theme Presets (Instant Live Sync)",
            fontSize = 15.sp,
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
                        .width(152.dp)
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
                        modifier = Modifier.padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.keyboardBackground))
                                    .border(1.dp, Color(preset.keyBorder), CircleShape),
                            )
                            Box(
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.keyBackground))
                                    .border(1.dp, Color(preset.keyBorder), CircleShape),
                            )
                            Box(
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.accent)),
                            )
                        }
                        Text(
                            text = preset.id.displayName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(preset.primaryText),
                        )
                        Text(
                            text = preset.id.subtitle,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            color = Color(preset.secondaryText),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardControlsCard(
    config: KeyboardConfig,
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
            Text(
                text = "Live Keyboard Controls",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(palette.primaryText),
            )

            SettingSwitchRow(
                title = "Number Row",
                subtitle = "Show 1–0 (or ১–০) row above QWERTY",
                checked = config.showNumberRow,
                palette = palette,
                onCheckedChange = { enabled -> onUpdateConfig { it.copy(showNumberRow = enabled) } },
            )
            SettingSwitchRow(
                title = "Bangla Key Hints",
                subtitle = "Show subtle Bangla phonetic hints on keycaps",
                checked = config.showBanglaKeyHints,
                palette = palette,
                onCheckedChange = { enabled -> onUpdateConfig { it.copy(showBanglaKeyHints = enabled) } },
            )
            SettingSwitchRow(
                title = "Bengali Digits (০–৯)",
                subtitle = "Use Bengali numerals in Bangla mode number row",
                checked = config.bengaliDigitsByDefault,
                palette = palette,
                onCheckedChange = { enabled -> onUpdateConfig { it.copy(bengaliDigitsByDefault = enabled) } },
            )
            SettingSwitchRow(
                title = "Haptic Feedback",
                subtitle = "Zero-permission native tactile tap",
                checked = config.hapticEnabled,
                palette = palette,
                onCheckedChange = { enabled -> onUpdateConfig { it.copy(hapticEnabled = enabled) } },
            )
            SettingSwitchRow(
                title = "Key Press Sound",
                subtitle = "System audio feedback on tap",
                checked = config.soundEnabled,
                palette = palette,
                onCheckedChange = { enabled -> onUpdateConfig { it.copy(soundEnabled = enabled) } },
            )
            SettingSwitchRow(
                title = "Auto-Capitalize",
                subtitle = "Capitalize first letter of sentences",
                checked = config.autoCapitalize,
                palette = palette,
                onCheckedChange = { enabled -> onUpdateConfig { it.copy(autoCapitalize = enabled) } },
            )

            // Key Shape selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Key Shape Style",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(palette.primaryText),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    KeyShapeStyle.entries.forEach { shape ->
                        val selected = config.keyShapeStyle == shape
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUpdateConfig { it.copy(keyShapeStyle = shape) } },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Color(palette.accent) else Color(palette.surfaceElevated),
                            border = BorderStroke(1.dp, if (selected) Color(palette.accent) else Color(palette.keyBorder)),
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = shape.displayName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color(palette.onAccent) else Color(palette.primaryText),
                                )
                            }
                        }
                    }
                }
            }

            // Height Scale Slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Keyboard Height",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(palette.primaryText),
                    )
                    Text(
                        text = "${(config.heightScale * 100).roundToInt()}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(palette.accent),
                    )
                }
                Slider(
                    value = config.heightScale,
                    onValueChange = { scale ->
                        val snapped = (scale * 20f).roundToInt() / 20f
                        onUpdateConfig { it.copy(heightScale = snapped) }
                    },
                    valueRange = 0.8f..1.3f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(palette.accent),
                        activeTrackColor = Color(palette.accent),
                        inactiveTrackColor = Color(palette.keyBorder),
                    ),
                )
            }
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
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(palette.primaryText),
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = Color(palette.secondaryText),
            )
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
private fun BanglaTestPromptsCard(palette: KothaKeyColorPalette) {
    val examples = listOf(
        "amra / hothat" to "আমরা / হঠাৎ (No Shift!)",
        "chad / dukkho" to "চাঁদ / দুঃখ (Casual)",
        "brahmonbaria" to "ব্রাহ্মণবাড়িয়া",
        "biggan / shringkhola" to "বিজ্ঞান / শৃঙ্খলা",
        "valo / kori / tar" to "ভালো·ভাল / করি·কড়ি / তার·তাঁর",
        "hello / office / pdf" to "1-tap EN Toggle chip",
        "assalamu → Space" to "Bigram: আলাইকুম",
        "=250*4+100" to "Calc chip: ১১০০ / 1100",
        "aj / today" to "Offline Date chip",
        "https://kothakey.io" to "Auto-English URL guard",
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(palette.appSurface),
        border = BorderStroke(1.dp, Color(palette.keyBorder)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Bangla Phonetic Test Prompts",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(palette.primaryText),
            )
            Text(
                text = "Switch to বাং mode and try typing these in either Sandbox field above (':' is on ?123, '^' & '`' are on =\\<):",
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = Color(palette.secondaryText),
            )
            examples.chunked(2).forEach { pairRow ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pairRow.forEach { (roman, bangla) ->
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(palette.surfaceElevated),
                            border = BorderStroke(1.dp, Color(palette.keyBorder)),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = bangla,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(palette.primaryText),
                                )
                                Text(
                                    text = roman,
                                    fontSize = 10.5.sp,
                                    color = Color(palette.accent),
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
private fun PersonalDictionaryCard(
    words: List<UserWordEntity>,
    palette: KothaKeyColorPalette,
    onDeleteWord: (String) -> Unit,
    onClearAll: () -> Unit,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Personal Spelling Memory (${words.size})",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(palette.primaryText),
                    )
                    Text(
                        text = "100% offline • Disabled in Password & Incognito fields",
                        fontSize = 11.sp,
                        color = Color(palette.secondaryText),
                    )
                }
                if (words.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onClearAll),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(palette.surfaceElevated),
                        border = BorderStroke(1.dp, Color(palette.keyBorder)),
                    ) {
                        Text(
                            text = "Clear All",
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = entry.word,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(palette.primaryText),
                            )
                            Text(
                                text = "${entry.languageCode.uppercase()} • ×${entry.frequencyBoost}",
                                fontSize = 10.5.sp,
                                color = Color(palette.secondaryText),
                            )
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

@Composable
private fun PrivacyGuaranteeCard(palette: KothaKeyColorPalette) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(palette.surfaceElevated),
        border = BorderStroke(1.dp, Color(palette.keyBorder)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "Verifiable Zero-Internet Privacy",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(palette.primaryText),
            )
            Text(
                text = "Zero INTERNET permission • Zero VIBRATE permission • No ads • Auto-incognito on password/sensitive fields • Pure Kotlin KMP-ready core.",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = Color(palette.secondaryText),
            )
        }
    }
}
