package io.github.saidur1004.kothakey

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.saidur1004.kothakey.core.data.KeyboardConfig
import io.github.saidur1004.kothakey.core.data.KeyboardPreferencesRepository
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
import io.github.saidur1004.kothakey.ui.theme.KothaKeyAppTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val repository = KeyboardPreferencesRepository(applicationContext)

        setContent {
            val config by repository.configFlow.collectAsState(initial = KeyboardConfig())
            val palette = remember(config.themeId) { KothaKeyThemes.byId(config.themeId) }
            val scope = rememberCoroutineScope()

            KothaKeyAppTheme(palette = palette) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    KothaKeyDashboard(
                        palette = palette,
                        selectedTheme = config.themeId,
                        onSelectTheme = { id ->
                            scope.launch { repository.setTheme(id) }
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
private fun KothaKeyDashboard(
    palette: KothaKeyColorPalette,
    selectedTheme: KothaKeyThemeId,
    onSelectTheme: (KothaKeyThemeId) -> Unit,
    onOpenInputSettings: () -> Unit,
    onShowInputMethodPicker: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isImeEnabled by remember { mutableStateOf(false) }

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
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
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
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = Color(palette.primaryText),
                )
                Text(
                    text = "Bangla Phonetic • Offline First",
                    fontSize = 13.sp,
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

        // Live Theme Preview Card
        KeyboardMiniPreview(palette = palette)

        // Setup Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color(palette.appSurface),
            border = BorderStroke(1.dp, Color(palette.keyBorder)),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Keyboard Setup",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(palette.primaryText),
                )
                Text(
                    text = if (isImeEnabled) {
                        "KothaKey is enabled. Switch to it when you are ready to test."
                    } else {
                        "Step 1: Enable KothaKey in Android system input settings."
                    },
                    fontSize = 13.sp,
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
                            text = if (isImeEnabled) "Settings" else "Enable IME",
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

        // Theme Preset Strip
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Appearance Presets",
                fontSize = 16.sp,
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
                            .width(156.dp)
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
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.keyboardBackground))
                                        .border(1.dp, Color(preset.keyBorder), CircleShape),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.keyBackground))
                                        .border(1.dp, Color(preset.keyBorder), CircleShape),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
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

        // Privacy Guarantee Footer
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
                    text = "Verifiable Privacy Architecture",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(palette.primaryText),
                )
                Text(
                    text = "Zero INTERNET permission • No ads • Auto-incognito on password & sensitive fields • Pure Kotlin local phonetic engine.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = Color(palette.secondaryText),
                )
            }
        }
    }
}

@Composable
private fun KeyboardMiniPreview(palette: KothaKeyColorPalette) {
    val rows = listOf(
        listOf("ক" to "k", "খ" to "kh", "গ" to "g", "ঘ" to "gh", "চ" to "c", "ছ" to "ch"),
        listOf("ত" to "t", "দ" to "d", "ন" to "n", "প" to "p", "ব" to "b", "ম" to "m"),
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(palette.keyboardBackground),
        border = BorderStroke(1.dp, Color(palette.keyBorder)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "আমি বাংলায় লিখি",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(palette.primaryText),
                )
                Text(
                    text = "১ ২ ৩",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(palette.accent),
                )
            }
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    row.forEach { (bn, en) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(palette.keyBackground))
                                .border(1.dp, Color(palette.keyBorder), RoundedCornerShape(9.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = bn,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(palette.primaryText),
                                )
                                Text(
                                    text = en,
                                    fontSize = 8.sp,
                                    color = Color(palette.secondaryText),
                                )
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(palette.specialKeyBackground)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "বাং/EN",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(palette.primaryText),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(3.2f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(palette.keyBackground))
                        .border(1.dp, Color(palette.keyBorder), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "KothaKey Phonetic",
                        fontSize = 11.sp,
                        color = Color(palette.secondaryText),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(palette.accent)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "↵",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(palette.onAccent),
                    )
                }
            }
        }
    }
}
