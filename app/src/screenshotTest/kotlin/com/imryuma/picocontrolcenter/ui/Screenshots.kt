package com.imryuma.picocontrolcenter.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.imryuma.picocontrolcenter.core.CurvePreset
import com.imryuma.picocontrolcenter.core.FanMode
import com.imryuma.picocontrolcenter.core.FanRuntime
import com.imryuma.picocontrolcenter.core.SavedItem
import com.imryuma.picocontrolcenter.core.SavedKey
import com.imryuma.picocontrolcenter.core.Status
import com.imryuma.picocontrolcenter.core.SystemValues
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * README screenshots, rendered on the build machine with sample values.
 * The canvas matches the PICO app window (1602 x 902 px at 200 dpi), drawn at twice the resolution.
 * Regenerate with: ./gradlew updateDebugScreenshotTest
 */
private class SampleControlCenter : ControlCenter {
    override val status = MutableStateFlow(
        Status(
            loaded = true, root = true, mcu = true,
            cpuTemp = 64f, gpuTemp = 61f,
            batteryLevel = 82, batteryTemp = 27f, charging = false,
            fanDuty = 56, fanRpm = 9730,
            brightness = 62, ipdMm = 65.4f, refreshRate = 90,
        )
    )
    override val system = MutableStateFlow(
        SystemValues(
            refreshRate = 90, sleepDelay = 300, sleepStatic = false,
            stayAwake = true, fpsOverlay = true, statusOverlay = false,
        )
    )
    override val fan = MutableStateFlow(FanRuntime(running = true, target = 56))
    override val mcuVersion = "P1M158"

    override val fanMode = FanMode.CURVE
    override val fanFixed = 40
    override val fanCurve = CurvePreset.SILENT
    override val applyOnBoot = true
    override val saved = listOf(
        SavedItem(SavedKey.FAN, FanMode.CURVE),
        SavedItem(SavedKey.BRIGHTNESS, 62),
        SavedItem(SavedKey.SLEEP_DELAY, 300),
        SavedItem(SavedKey.STAY_AWAKE, true),
    )
    override val language = "en"

    override fun canWriteSettings() = true
    override fun canWriteSecure() = true

    override fun retryRoot() {}
    override fun selectFanMode(mode: FanMode) {}
    override fun setFixed(value: Int, commit: Boolean) {}
    override fun selectCurve(c: CurvePreset) {}
    override fun setBrightness(level: Int) {}
    override fun setRefreshRate(hz: Int) {}
    override fun setSleepDelay(s: Int) {}
    override fun setSleepStatic(on: Boolean) {}
    override fun setStayAwake(on: Boolean) {}
    override fun setFpsOverlay(on: Boolean) {}
    override fun setStatusOverlay(on: Boolean) {}
    override fun launch(component: String) {}
    override fun reboot() {}
    override fun updateApplyOnBoot(on: Boolean) {}
    override fun forget(key: SavedKey) {}
    override fun clearSaved() {}
    override fun updateLanguage(tag: String) {}
}

private const val PICO_WINDOW = "spec:width=3204px,height=1804px,dpi=400"

@Composable
private fun Screen(tab: Tab) = AppTheme { AppRoot(SampleControlCenter(), onLanguageChanged = {}, startTab = tab) }

@PreviewTest @Preview(device = PICO_WINDOW, locale = "en")
@Composable
fun Dashboard() = Screen(Tab.DASHBOARD)

@PreviewTest @Preview(device = PICO_WINDOW, locale = "en")
@Composable
fun Fan() = Screen(Tab.FAN)

@PreviewTest @Preview(device = PICO_WINDOW, locale = "en")
@Composable
fun Display() = Screen(Tab.DISPLAY)

@PreviewTest @Preview(device = PICO_WINDOW, locale = "en")
@Composable
fun Tools() = Screen(Tab.TOOLS)

@PreviewTest @Preview(device = PICO_WINDOW, locale = "en")
@Composable
fun SettingsTab() = Screen(Tab.SETTINGS)
