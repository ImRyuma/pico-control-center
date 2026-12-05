package com.imryuma.picocontrolcenter.ui

import com.imryuma.picocontrolcenter.core.CurvePreset
import com.imryuma.picocontrolcenter.core.FanMode
import com.imryuma.picocontrolcenter.core.FanRuntime
import com.imryuma.picocontrolcenter.core.SavedItem
import com.imryuma.picocontrolcenter.core.SavedKey
import com.imryuma.picocontrolcenter.core.Status
import com.imryuma.picocontrolcenter.core.SystemValues
import kotlinx.coroutines.flow.StateFlow

/**
 * Everything the UI reads and does. The app implements it with the headset-backed view model;
 * screenshot tests implement it with fixed sample values.
 */
interface ControlCenter {
    val status: StateFlow<Status>
    val system: StateFlow<SystemValues>
    val fan: StateFlow<FanRuntime>
    val mcuVersion: String?

    val fanMode: FanMode
    val fanFixed: Int
    val fanCurve: CurvePreset
    val applyOnBoot: Boolean
    val saved: List<SavedItem>
    val language: String

    /** Brightness can be written without root ("Modify system settings" allowed). */
    fun canWriteSettings(): Boolean

    /** "Stay awake while charging" can be written without root (WRITE_SECURE_SETTINGS granted). */
    fun canWriteSecure(): Boolean

    fun retryRoot()
    fun selectFanMode(mode: FanMode)
    fun setFixed(value: Int, commit: Boolean)
    fun selectCurve(c: CurvePreset)
    fun setBrightness(level: Int)
    fun setRefreshRate(hz: Int)
    fun setSleepDelay(s: Int)
    fun setSleepStatic(on: Boolean)
    fun setStayAwake(on: Boolean)
    fun setFpsOverlay(on: Boolean)
    fun setStatusOverlay(on: Boolean)
    fun launch(component: String)
    fun reboot()
    fun updateApplyOnBoot(on: Boolean)
    fun forget(key: SavedKey)
    fun clearSaved()
    fun updateLanguage(tag: String)
}
