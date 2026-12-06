package com.imryuma.picocontrolcenter.core

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.provider.Settings
import kotlin.math.roundToInt

data class Status(
    val loaded: Boolean = false,
    val root: Boolean = false,
    /** The display MCU client answers (works with or without root on stock PICO firmware). */
    val mcu: Boolean = false,
    val cpuTemp: Float? = null,
    val gpuTemp: Float? = null,
    val batteryLevel: Int? = null,
    val batteryTemp: Float? = null,
    val charging: Boolean = false,
    val fanDuty: Int? = null,
    val fanRpm: Int? = null,
    val brightness: Int? = null,
    val ipdMm: Float? = null,
    val refreshRate: Int? = null,
)

data class SystemValues(
    val refreshRate: Int? = null,
    val sleepDelay: Int? = null,
    val sleepStatic: Boolean? = null,
    val stayAwake: Boolean? = null,
    val fpsOverlay: Boolean? = null,
    val statusOverlay: Boolean? = null,
)

/**
 * Hardware access for PICO 4 / 4 Pro headsets.
 *
 * Fan, backlight and IPD go through the GD32 display MCU client shipped with the firmware
 * (`gd32ipdclient_test`). Fan "test mode" overrides the stock pxrfanservice until it is exited,
 * which hands control back to the stock service. System properties need root; everything else
 * falls back to non-root paths when possible.
 */
object Device {
    /** The MCU client retries forever when SELinux denies it (third-party apps without root): always bound it. */
    private const val MCU = "timeout 3 gd32ipdclient_test"

    const val PROP_DISPLAY_TYPE = "persist.pvr.display.type"
    const val PROP_SLEEP_DELAY = "persist.psensor.sleep.delay"
    const val PROP_SLEEP_STATIC = "persist.pvr.sleep_by_static"
    const val PROP_FPS_OVERLAY = "persist.pvr.debug.appfps"
    const val PROP_STATUS_OVERLAY = "persist.pvr.debug.sysstatus"

    private var cpuZones: List<String> = emptyList()
    private var gpuZones: List<String> = emptyList()

    var mcuVersion: String? = null
        private set

    /** Whether this process can reach the display MCU service. Null until [init] runs. */
    @Volatile
    var mcuAvailable: Boolean? = null
        private set

    private var initialized = false

    /** Forget detected capabilities, e.g. after root access was granted. */
    @Synchronized
    fun reset() {
        initialized = false
        mcuAvailable = null
    }

    @Synchronized
    fun init() {
        if (initialized) return
        initialized = true
        val out = Shell.run("for z in /sys/class/thermal/thermal_zone*; do echo \"\$z \$(cat \$z/type 2>/dev/null)\"; done")
        val cpu = Regex("^cpu-\\d+-\\d+-usr$")
        val gpu = Regex("^gpuss-\\d+-usr$")
        val c = mutableListOf<String>()
        val g = mutableListOf<String>()
        out.lineSequence().forEach { line ->
            val parts = line.trim().split(' ')
            if (parts.size == 2) {
                if (cpu.matches(parts[1])) c += parts[0]
                if (gpu.matches(parts[1])) g += parts[0]
            }
        }
        cpuZones = c
        gpuZones = g
        mcuAvailable = Shell.run("$MCU getfaninfo 2>&1").contains("duty=")
        if (mcuAvailable == true) {
            mcuVersion = Regex("sw_version:\\s*(\\S+)").find(Shell.run("$MCU mcuversion 2>&1"))?.groupValues?.get(1)
        }
    }

    private fun maxTemp(zones: List<String>): Float? {
        if (zones.isEmpty()) return null
        val out = Shell.run("cat ${zones.joinToString(" ") { "$it/temp" }} 2>/dev/null")
        return out.lineSequence()
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..150_000 }
            .maxOrNull()?.div(1000f)
    }

    fun cpuTemp(): Float? = maxTemp(cpuZones)

    fun readStatus(ctx: Context): Status {
        val battery = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)?.takeIf { it >= 0 }
        val temp = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            ?.takeIf { it != Int.MIN_VALUE }?.div(10f)
        val st = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL

        val root = Shell.hasRoot()
        init()
        val mcu = mcuAvailable == true
        val out = Shell.run(
            (if (mcu) "$MCU getfaninfo 2>&1; $MCU getbrightness 2>&1; $MCU getipdposition 2>&1; " else "") +
                "getprop $PROP_DISPLAY_TYPE"
        )
        val duty = intAfter(out, "duty=")
        val brightness = intAfter(out, "GetBrightness = ")
            ?: Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, -1)
                .takeIf { it >= 0 }?.let { (it * 100f / 255f).roundToInt() }
        return Status(
            loaded = true,
            root = root,
            mcu = mcu,
            cpuTemp = cpuTemp(),
            gpuTemp = maxTemp(gpuZones),
            batteryLevel = level,
            batteryTemp = temp,
            charging = charging,
            fanDuty = duty,
            fanRpm = Regex("(?m)^rpm=(\\d+)").find(out)?.groupValues?.get(1)?.toIntOrNull(),
            brightness = brightness,
            ipdMm = intAfter(out, "GetIPDPosition = ")?.div(100f),
            refreshRate = refreshFromType(out.lineSequence().lastOrNull { it.isNotBlank() }?.trim()),
        )
    }

    private fun intAfter(text: String, key: String): Int? =
        Regex(Regex.escape(key) + "(\\d+)").find(text)?.groupValues?.get(1)?.toIntOrNull()

    private fun refreshFromType(type: String?): Int? = when {
        type == null -> null
        type.endsWith("120") -> 120
        type.endsWith("90") -> 90
        type.endsWith("72") -> 72
        else -> null
    }

    // ---- Fan (MCU, no root needed on stock firmware) ----

    /** Current fan duty in %, or null when the MCU is unreachable. */
    fun fanDuty(): Int? {
        if (mcuAvailable != true) return null
        return intAfter(Shell.run("$MCU getfaninfo 2>&1"), "duty=")
    }

    /** The MCU clamps any duty below this value. */
    const val FAN_MIN_DUTY = 20

    fun fanManual(duty: Int): Boolean {
        if (mcuAvailable != true) return false
        val d = duty.coerceIn(FAN_MIN_DUTY, 100)
        return Shell.run("$MCU setfantestmode 1 2>&1; $MCU setfantestspeed $d 2>&1").contains("success")
    }

    fun fanAuto() {
        if (mcuAvailable != true) return
        Shell.run("$MCU setfantestmode 0 2>&1")
    }

    private const val STOCK_FAN = "sys.pxrfanservice.state"

    /**
     * Pauses the stock pxrfanservice, which otherwise drops the MCU out of test mode every 10 s
     * (the fan dips for a second or two each time). Root only; safe to call repeatedly.
     * A root watchdog resumes the stock control if [pid] dies while the pause is active.
     */
    fun pauseStockFan(pid: Int): Boolean {
        if (!Shell.hasRoot()) return false
        val watchdog = "while [ -d /proc/$pid ] && [ \"\$(getprop $STOCK_FAN)\" = 0 ]; do sleep 5; done; " +
            "if [ \"\$(getprop $STOCK_FAN)\" = 0 ]; then $MCU setfantestmode 0; setprop $STOCK_FAN 1; fi"
        Shell.run(
            "if [ \"\$(getprop $STOCK_FAN)\" != 0 ]; then setprop $STOCK_FAN 0; " +
                "nohup sh -c '$watchdog' >/dev/null 2>&1 & fi; " +
                "[ \"\$(getprop init.svc.pxrfanservice)\" = running ] && stop pxrfanservice; true"
        )
        return true
    }

    /** Hands the fan back to pxrfanservice if [pauseStockFan] paused it. */
    fun resumeStockFan() {
        if (!Shell.hasRoot()) return
        Shell.run("[ \"\$(getprop $STOCK_FAN)\" = 0 ] && setprop $STOCK_FAN 1; true")
    }

    // ---- Display ----

    /** MCU first; falls back to the Android brightness setting (needs "modify system settings"). */
    fun setBrightness(ctx: Context, level: Int): Boolean {
        val l = level.coerceIn(1, 100)
        if (mcuAvailable == true && Shell.run("$MCU setbrightness $l 2>&1").contains("success")) return true
        if (!Settings.System.canWrite(ctx)) return false
        return Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, (l * 255f / 100f).roundToInt())
    }

    fun setRefreshRate(hz: Int) {
        val current = Shell.run("getprop $PROP_DISPLAY_TYPE").trim()
        val prefix = current.removeSuffix("120").removeSuffix("90").removeSuffix("72").ifEmpty { "jdi493" }
        Shell.run("setprop $PROP_DISPLAY_TYPE $prefix$hz; settings put global $PROP_DISPLAY_TYPE $hz")
    }

    // ---- System values ----

    fun readSystem(ctx: Context): SystemValues {
        val out = Shell.run(
            "getprop $PROP_DISPLAY_TYPE; getprop $PROP_SLEEP_DELAY; getprop $PROP_SLEEP_STATIC; " +
                "getprop $PROP_FPS_OVERLAY; getprop $PROP_STATUS_OVERLAY"
        )
        val l = out.split('\n').map { it.trim() }
        val stay = Settings.Global.getInt(ctx.contentResolver, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, 0) != 0
        if (l.size < 5) return SystemValues(stayAwake = stay)
        return SystemValues(
            refreshRate = refreshFromType(l[0]),
            sleepDelay = l[1].toIntOrNull() ?: 300,
            sleepStatic = l[2] == "1",
            stayAwake = stay,
            fpsOverlay = l[3] == "1",
            statusOverlay = l[4] == "1",
        )
    }

    fun setSleepDelay(seconds: Int) = Shell.run("setprop $PROP_SLEEP_DELAY $seconds")
    fun setSleepStatic(on: Boolean) = Shell.run("setprop $PROP_SLEEP_STATIC ${if (on) 1 else 0}")
    fun setFpsOverlay(on: Boolean) = Shell.run("setprop $PROP_FPS_OVERLAY ${if (on) 1 else 0}")
    fun setStatusOverlay(on: Boolean) = Shell.run(
        "setprop $PROP_STATUS_OVERLAY ${if (on) 1 else 0}; " +
            "am startservice -n com.android.systemui/.LoadPvrSysStatusService >/dev/null 2>&1"
    )

    fun canWriteSecure(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    /** Root, or WRITE_SECURE_SETTINGS granted once over adb. */
    fun setStayAwake(ctx: Context, on: Boolean) {
        val value = if (on) 7 else 0
        if (canWriteSecure(ctx)) {
            Settings.Global.putInt(ctx.contentResolver, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, value)
        } else {
            Shell.run("settings put global stay_on_while_plugged_in $value")
        }
    }

    // ---- Tools ----

    /** Opens an activity normally when it is exported, otherwise through root. */
    fun openComponent(ctx: Context, component: String): Boolean {
        val cn = ComponentName.unflattenFromString(component) ?: return false
        try {
            ctx.startActivity(Intent().setComponent(cn).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return true
        } catch (e: SecurityException) {
        } catch (e: ActivityNotFoundException) {
            return false
        }
        return Shell.hasRoot() && !Shell.run("am start -n $component 2>&1").contains("Error")
    }

    fun reboot() = Shell.run("svc power reboot || reboot")
}
