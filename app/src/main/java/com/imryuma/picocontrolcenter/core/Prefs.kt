package com.imryuma.picocontrolcenter.core

import android.content.Context
import androidx.core.content.edit

enum class FanMode { AUTO, FIXED, CURVE }

/** A value saved for startup, as listed in Settings. */
enum class SavedKey { FAN, BRIGHTNESS, REFRESH, SLEEP_DELAY, SLEEP_STATIC, STAY_AWAKE, FPS_OVERLAY, STATUS_OVERLAY }

/** [value] is an Int, a Boolean or, for [SavedKey.FAN], the [FanMode]. */
data class SavedItem(val key: SavedKey, val value: Any)

/** Temperature (°C) to fan duty (%) curves, linearly interpolated between points. */
enum class CurvePreset(val points: List<Pair<Int, Int>>) {
    SILENT(listOf(50 to 20, 60 to 30, 68 to 50, 74 to 75, 78 to 100)),
    BALANCED(listOf(45 to 35, 55 to 45, 65 to 65, 72 to 85, 76 to 100)),
    COOL(listOf(40 to 50, 50 to 65, 60 to 80, 68 to 100));

    fun dutyAt(temp: Float): Int {
        val first = points.first()
        val last = points.last()
        if (temp <= first.first) return first.second
        if (temp >= last.first) return last.second
        for (i in 0 until points.size - 1) {
            val (t0, d0) = points[i]
            val (t1, d1) = points[i + 1]
            if (temp <= t1) return (d0 + (d1 - d0) * (temp - t0) / (t1 - t0)).toInt()
        }
        return last.second
    }
}

/** Above this CPU temperature the fan is forced to 100% until it drops below [FAILSAFE_RELEASE]. */
const val FAILSAFE_TRIGGER = 82
const val FAILSAFE_RELEASE = 74

/** A single raw reading at or above this forces 100% immediately. */
const val FAILSAFE_SPIKE = 90

/**
 * User choices. System values are only stored once the user changes them, so that
 * "apply at startup" never touches a setting the user did not pick.
 */
class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var applyOnBoot: Boolean
        get() = sp.getBoolean("apply_on_boot", true)
        set(v) = sp.edit { putBoolean("apply_on_boot", v) }

    var fanMode: FanMode
        get() = runCatching { FanMode.valueOf(sp.getString("fan_mode", null)!!) }.getOrDefault(FanMode.AUTO)
        set(v) = sp.edit { putString("fan_mode", v.name) }

    var fanFixed: Int
        get() = sp.getInt("fan_fixed", 50).coerceAtLeast(Device.FAN_MIN_DUTY)
        set(v) = sp.edit { putInt("fan_fixed", v) }

    var fanCurve: CurvePreset
        get() = runCatching { CurvePreset.valueOf(sp.getString("fan_curve", null)!!) }.getOrDefault(CurvePreset.BALANCED)
        set(v) = sp.edit { putString("fan_curve", v.name) }

    var language: String
        get() = sp.getString("language", "") ?: ""
        set(v) = sp.edit { putString("language", v) }

    var brightness: Int?
        get() = int(K_BRIGHTNESS)
        set(v) = put(K_BRIGHTNESS, v)
    var refreshRate: Int?
        get() = int(K_REFRESH)
        set(v) = put(K_REFRESH, v)
    var sleepDelay: Int?
        get() = int(K_SLEEP_DELAY)
        set(v) = put(K_SLEEP_DELAY, v)
    var sleepStatic: Boolean?
        get() = bool(K_SLEEP_STATIC)
        set(v) = put(K_SLEEP_STATIC, v)
    var stayAwake: Boolean?
        get() = bool(K_STAY_AWAKE)
        set(v) = put(K_STAY_AWAKE, v)
    var fpsOverlay: Boolean?
        get() = bool(K_FPS)
        set(v) = put(K_FPS, v)
    var statusOverlay: Boolean?
        get() = bool(K_STATUS)
        set(v) = put(K_STATUS, v)

    /** Every value that will be restored at startup, in display order. */
    fun savedItems(): List<SavedItem> = buildList {
        if (fanMode != FanMode.AUTO) add(SavedItem(SavedKey.FAN, fanMode))
        brightness?.let { add(SavedItem(SavedKey.BRIGHTNESS, it)) }
        refreshRate?.let { add(SavedItem(SavedKey.REFRESH, it)) }
        sleepDelay?.let { add(SavedItem(SavedKey.SLEEP_DELAY, it)) }
        sleepStatic?.let { add(SavedItem(SavedKey.SLEEP_STATIC, it)) }
        stayAwake?.let { add(SavedItem(SavedKey.STAY_AWAKE, it)) }
        fpsOverlay?.let { add(SavedItem(SavedKey.FPS_OVERLAY, it)) }
        statusOverlay?.let { add(SavedItem(SavedKey.STATUS_OVERLAY, it)) }
    }

    /** Stops restoring one value at startup. Forgetting the fan mode means Auto. */
    fun forget(key: SavedKey) = sp.edit {
        when (key) {
            SavedKey.FAN -> putString("fan_mode", FanMode.AUTO.name)
            SavedKey.BRIGHTNESS -> remove(K_BRIGHTNESS)
            SavedKey.REFRESH -> remove(K_REFRESH)
            SavedKey.SLEEP_DELAY -> remove(K_SLEEP_DELAY)
            SavedKey.SLEEP_STATIC -> remove(K_SLEEP_STATIC)
            SavedKey.STAY_AWAKE -> remove(K_STAY_AWAKE)
            SavedKey.FPS_OVERLAY -> remove(K_FPS)
            SavedKey.STATUS_OVERLAY -> remove(K_STATUS)
        }
    }

    fun clearSaved() = sp.edit {
        SAVED_KEYS.forEach { remove(it) }
        putString("fan_mode", FanMode.AUTO.name)
    }

    private fun int(k: String): Int? = if (sp.contains(k)) sp.getInt(k, 0) else null
    private fun bool(k: String): Boolean? = if (sp.contains(k)) sp.getBoolean(k, false) else null
    private fun put(k: String, v: Int?) = sp.edit { if (v == null) remove(k) else putInt(k, v) }
    private fun put(k: String, v: Boolean?) = sp.edit { if (v == null) remove(k) else putBoolean(k, v) }

    companion object {
        private const val K_BRIGHTNESS = "brightness"
        private const val K_REFRESH = "refresh_rate"
        private const val K_SLEEP_DELAY = "sleep_delay"
        private const val K_SLEEP_STATIC = "sleep_static"
        private const val K_STAY_AWAKE = "stay_awake"
        private const val K_FPS = "fps_overlay"
        private const val K_STATUS = "status_overlay"
        private val SAVED_KEYS = listOf(K_BRIGHTNESS, K_REFRESH, K_SLEEP_DELAY, K_SLEEP_STATIC, K_STAY_AWAKE, K_FPS, K_STATUS)
    }
}

/** Restores every saved value. Runs on a background thread. */
object Applier {
    fun applyAll(ctx: Context) {
        val p = Prefs(ctx)
        if (!Shell.hasRoot()) return
        p.refreshRate?.let { Device.setRefreshRate(it) }
        p.sleepDelay?.let { Device.setSleepDelay(it) }
        p.sleepStatic?.let { Device.setSleepStatic(it) }
        p.stayAwake?.let { Device.setStayAwake(ctx, it) }
        p.fpsOverlay?.let { Device.setFpsOverlay(it) }
        p.statusOverlay?.let { Device.setStatusOverlay(it) }
        p.brightness?.let { Device.setBrightness(ctx, it) }
    }
}

/**
 * PICO OS refuses to start third-party processes for BOOT_COMPLETED ("ProcessIntercept"),
 * so startup restore goes through a Magisk boot script that starts [FanService] in boot mode.
 */
object BootScript {
    private const val PATH = "/data/adb/service.d/picocontrolcenter.sh"

    fun sync(ctx: Context) {
        if (!Shell.hasRoot()) return
        if (Prefs(ctx).applyOnBoot) {
            val component = "${ctx.packageName}/${FanService::class.java.name}"
            Shell.run(
                """
                mkdir -p /data/adb/service.d
                cat > $PATH <<'PTEOF'
                #!/system/bin/sh
                # Written by Pico Control Center: restores saved settings at startup.
                until [ "${'$'}(getprop sys.boot_completed)" = "1" ]; do sleep 2; done
                sleep 15
                am start-foreground-service -n $component --ez boot true
                PTEOF
                chmod 755 $PATH
                """.trimIndent()
            )
        } else {
            Shell.run("rm -f $PATH")
        }
    }
}
