package com.imryuma.picocontrolcenter

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.imryuma.picocontrolcenter.core.BootScript
import com.imryuma.picocontrolcenter.core.CurvePreset
import com.imryuma.picocontrolcenter.core.Device
import com.imryuma.picocontrolcenter.core.FanMode
import com.imryuma.picocontrolcenter.core.FanService
import com.imryuma.picocontrolcenter.core.Prefs
import com.imryuma.picocontrolcenter.core.SavedKey
import com.imryuma.picocontrolcenter.core.Shell
import com.imryuma.picocontrolcenter.core.Status
import com.imryuma.picocontrolcenter.core.SystemValues
import com.imryuma.picocontrolcenter.ui.ControlCenter
import android.provider.Settings
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(app: Application) : AndroidViewModel(app), ControlCenter {
    private val prefs = Prefs(app)

    override val status = MutableStateFlow(Status())
    override val system = MutableStateFlow(SystemValues())
    override val fan get() = FanService.state
    override val mcuVersion get() = Device.mcuVersion

    override fun canWriteSettings() = Settings.System.canWrite(getApplication())
    override fun canWriteSecure() = Device.canWriteSecure(getApplication())

    override var fanMode by mutableStateOf(prefs.fanMode)
        private set
    override var fanFixed by mutableIntStateOf(prefs.fanFixed)
        private set
    override var fanCurve by mutableStateOf(prefs.fanCurve)
        private set
    override var applyOnBoot by mutableStateOf(prefs.applyOnBoot)
        private set
    override var saved by mutableStateOf(prefs.savedItems())
        private set
    override var language by mutableStateOf(prefs.language)
        private set

    /** True while the status poll loop should run (activity visible). */
    var polling = true

    init {
        viewModelScope.launch(Dispatchers.IO) {
            refreshSystem()
            BootScript.sync(app)
            if (prefs.fanMode != FanMode.AUTO) FanService.start(app)
            while (true) {
                if (polling) status.value = smooth(Device.readStatus(getApplication()))
                delay(2_000)
            }
        }
    }

    private val rpmHistory = ArrayDeque<Int>()

    /** Averages the last 3 RPM readings and rounds to 10 RPM: the raw tachometer value jitters. */
    private fun smooth(s: com.imryuma.picocontrolcenter.core.Status): com.imryuma.picocontrolcenter.core.Status {
        val rpm = s.fanRpm ?: return s.also { rpmHistory.clear() }
        rpmHistory.addLast(rpm)
        while (rpmHistory.size > 3) rpmHistory.removeFirst()
        return s.copy(fanRpm = (rpmHistory.average() / 10).toInt() * 10)
    }

    private fun io(block: () -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        block()
        saved = prefs.savedItems()
    }

    private fun refreshSystem() {
        system.value = Device.readSystem(getApplication())
    }

    override fun retryRoot() {
        io {
            Shell.reset()
            Device.reset()
            Device.init()
            refreshSystem()
            BootScript.sync(getApplication())
            status.value = Device.readStatus(getApplication())
        }
    }

    // ---- Fan ----

    override fun selectFanMode(mode: FanMode) {
        fanMode = mode
        prefs.fanMode = mode
        saved = prefs.savedItems()
        val ctx = getApplication<Application>()
        if (mode == FanMode.AUTO) FanService.stop(ctx) else FanService.start(ctx)
    }

    override fun setFixed(value: Int, commit: Boolean) {
        fanFixed = value
        if (commit) {
            prefs.fanFixed = value
            saved = prefs.savedItems()
            if (fanMode == FanMode.FIXED) FanService.start(getApplication())
        }
    }

    override fun selectCurve(c: CurvePreset) {
        fanCurve = c
        prefs.fanCurve = c
        saved = prefs.savedItems()
        if (fanMode == FanMode.CURVE) FanService.start(getApplication())
    }

    // ---- Display & power ----

    override fun setBrightness(level: Int) {
        io {
            prefs.brightness = level
            Device.setBrightness(getApplication(), level)
        }
    }

    override fun setRefreshRate(hz: Int) {
        io {
            prefs.refreshRate = hz
            Device.setRefreshRate(hz)
            refreshSystem()
        }
    }

    override fun setSleepDelay(s: Int) {
        io {
            prefs.sleepDelay = s
            Device.setSleepDelay(s)
            refreshSystem()
        }
    }

    override fun setSleepStatic(on: Boolean) {
        io {
            prefs.sleepStatic = on
            Device.setSleepStatic(on)
            refreshSystem()
        }
    }

    override fun setStayAwake(on: Boolean) {
        io {
            prefs.stayAwake = on
            Device.setStayAwake(getApplication(), on)
            refreshSystem()
        }
    }

    override fun setFpsOverlay(on: Boolean) {
        io {
            prefs.fpsOverlay = on
            Device.setFpsOverlay(on)
            refreshSystem()
        }
    }

    override fun setStatusOverlay(on: Boolean) {
        io {
            prefs.statusOverlay = on
            Device.setStatusOverlay(on)
            refreshSystem()
        }
    }

    // ---- Tools & settings ----

    override fun launch(component: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (!Device.openComponent(getApplication(), component)) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(getApplication(), R.string.unavailable, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun reboot() {
        io { Device.reboot() }
    }

    override fun updateApplyOnBoot(on: Boolean) {
        applyOnBoot = on
        prefs.applyOnBoot = on
        io { BootScript.sync(getApplication()) }
    }

    override fun forget(key: SavedKey) {
        prefs.forget(key)
        if (key == SavedKey.FAN) selectFanMode(FanMode.AUTO)
        saved = prefs.savedItems()
    }

    override fun clearSaved() {
        prefs.clearSaved()
        selectFanMode(FanMode.AUTO)
        saved = prefs.savedItems()
    }

    override fun updateLanguage(tag: String) {
        language = tag
        prefs.language = tag
    }
}
