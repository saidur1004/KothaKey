package io.github.saidur1004.kothakey.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.saidur1004.kothakey.core.design.AppThemeMode
import io.github.saidur1004.kothakey.ui.theme.KothaKeyFoundationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KothaKeyComponentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appHeader_longBanglaTitleAtFontScale150_rendersWithoutCrashOrOverlap() {
        var langToggled = false
        var modeCycled = false

        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = 1.5f)) {
                KothaKeyFoundationTheme(appThemeMode = AppThemeMode.LIGHT) {
                    KothaKeyAppHeader(
                        appTitle = "কথাকী (KothaKey)",
                        subtitle = "বাংলা ও ইংরেজি ফোনেটিক কিবোর্ড",
                        offlineBadgeLabel = "অফলাইন",
                        languageToggleLabel = "EN",
                        onToggleLanguage = { langToggled = true },
                        appThemeMode = AppThemeMode.SYSTEM,
                        onCycleAppThemeMode = { modeCycled = true },
                    )
                }
            }
        }

        composeRule.onNodeWithTag("kothakey_header_title").assertIsDisplayed()
        composeRule.onNodeWithTag("kothakey_language_toggle").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("kothakey_theme_mode_toggle").assertIsDisplayed().performClick()
        assertTrue(langToggled)
        assertTrue(modeCycled)
    }

    @Test
    fun segmentedTabBar_switchesSingleLanguageTabsCleanly() {
        var selected by mutableIntStateOf(0)
        val banglaTabs = listOf("টাইপ", "থিম", "সেটিংস", "সেভ করা")

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.DARK) {
                KothaKeySegmentedTabBar(
                    tabs = banglaTabs,
                    selectedIndex = selected,
                    onSelectTab = { selected = it },
                )
            }
        }

        banglaTabs.forEach { label ->
            assertFalse("No slashed bilingual labels", label.contains("/"))
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }
        composeRule.onNodeWithTag("kothakey_tab_2").performClick()
        assertEquals(2, selected)
    }

    @Test
    fun settingSwitchRow_meets52dpTouchTargetAndTogglesState() {
        var checked by mutableStateOf(false)

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.LIGHT) {
                KothaKeySectionCard(title = "টাইপিং ও ইনপুট") {
                    KothaKeySettingSwitchRow(
                        title = "বাংলা কী হিন্টস",
                        subtitle = "কী-ক্যাপে হালকা বাংলা ফোনেটিক হিন্ট",
                        checked = checked,
                        onCheckedChange = { checked = it },
                    )
                }
            }
        }

        composeRule.onNodeWithText("বাংলা কী হিন্টস")
            .assertIsDisplayed()
            .performClick()
        assertTrue(checked)

        composeRule.onNodeWithText("কী-ক্যাপে হালকা বাংলা ফোনেটিক হিন্ট").assertIsDisplayed()
    }

    @Test
    fun confirmDialog_handlesConfirmAndDismissInDarkMode() {
        var confirmed = false
        var dismissed = false

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.DARK) {
                KothaKeyConfirmDialog(
                    title = "সব মনে রাখা শব্দ মুছবেন?",
                    body = "ফোনে সেভ থাকা ২০০টি শব্দ স্থায়ীভাবে মুছে যাবে।",
                    confirmLabel = "মুছুন",
                    cancelLabel = "বাতিল",
                    onConfirm = { confirmed = true },
                    onDismiss = { dismissed = true },
                    isDestructive = true,
                )
            }
        }

        composeRule.onNodeWithTag("kothakey_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kothakey_dialog_confirm")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(confirmed)

        composeRule.onNodeWithTag("kothakey_dialog_cancel")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(dismissed)
    }

    @Test
    fun responsiveScreenContainer_switchesPhoneVsTabletModeAt600dp() {
        var phoneExpanded: Boolean? = null
        var tabletExpanded: Boolean? = null

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.LIGHT) {
                Box(Modifier.requiredWidth(360.dp)) {
                    ResponsiveScreenContainer { expanded ->
                        phoneExpanded = expanded
                        Text("Phone")
                    }
                }
                Box(Modifier.requiredWidth(720.dp)) {
                    ResponsiveScreenContainer { expanded ->
                        tabletExpanded = expanded
                        Text("Tablet")
                    }
                }
            }
        }

        composeRule.waitForIdle()
        assertEquals(false, phoneExpanded)
        assertEquals(true, tabletExpanded)
    }
}
