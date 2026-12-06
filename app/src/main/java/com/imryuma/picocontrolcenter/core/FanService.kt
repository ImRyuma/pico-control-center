package com.imryuma.picocontrolcenter.core

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.imryuma.picocontrolcenter.MainActivity
import com.imryuma.picocontrolcenter.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

data class FanRuntime(val running: Boolean = false, val target: Int? = null, val failsafe: Boolean = false)

/**
 * Keeps the fan at the user's fixed speed or curve, with a thermal failsafe.
 * The stock pxrfanservice is paused while it runs; stopping the service hands the fan back to it.
 */
class FanService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val kick = Channel<Unit>(Channel.CONFLATED)
    private var loopStarted = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun attachBaseContext(base: Context) = super.attachBaseContext(Locales.wrap(base))

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.service_channel), NotificationManager.IMPORTANCE_LOW)
        )
        val n = notification(getString(R.string.service_title))
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.getBooleanExtra("boot", false) == true) {
            // Started by the boot script: restore saved values, then keep running only for fan control.
            val prefs = Prefs(this)
            if (!prefs.applyOnBoot) {
                stopSelf()
                return START_NOT_STICKY
            }
            scope.launch {
                Applier.applyAll(this@FanService)
                if (prefs.fanMode == FanMode.AUTO) stopSelf() else startLoop()
            }
            return START_STICKY
        }
        if (Prefs(this).fanMode == FanMode.AUTO) {
            stopSelf()
            return START_NOT_STICKY
        }
        startLoop()
        return START_STICKY
    }

    @Synchronized
    private fun startLoop() {
        kick.trySend(Unit)
        if (!loopStarted) {
            loopStarted = true
            scope.launch { loop() }
        }
    }

    private suspend fun loop() {
        Device.init()
        if (Device.mcuAvailable != true) {
            // No access to the fan controller (third-party app without root): nothing to drive.
            stopSelf()
            return
        }
        var last = -1
        var lastApply = 0L
        var failsafe = false
        var smoothed: Float? = null
        val nm = getSystemService(NotificationManager::class.java)
        while (scope.isActive) {
            val p = Prefs(this)
            if (p.fanMode == FanMode.AUTO) {
                stopSelf()
                return
            }
            val raw = Device.cpuTemp()
            // The hottest core spikes for a second or two: follow a moving average so the fan does not
            // jump between steps. A real spike above FAILSAFE_SPIKE still triggers the failsafe at once.
            if (raw != null) smoothed = smoothed?.let { it * 0.7f + raw * 0.3f } ?: raw
            val t = smoothed
            if (t != null && raw != null) {
                if (t >= FAILSAFE_TRIGGER || raw >= FAILSAFE_SPIKE) failsafe = true
                else if (t <= FAILSAFE_RELEASE) failsafe = false
            }
            val target = when {
                failsafe -> 100
                p.fanMode == FanMode.FIXED -> p.fanFixed
                else -> p.fanCurve.dutyAt(t ?: 70f)
            }
            val now = System.currentTimeMillis()
            // The stock pxrfanservice drops the MCU out of test mode every 10 s, so it is paused while we
            // drive the fan (a root watchdog resumes it if this process dies). Without that pause, the real
            // duty is still checked every loop and re-applied as soon as it drifts.
            Device.pauseStockFan(android.os.Process.myPid())
            val actual = Device.fanDuty()
            val overridden = actual != null && last >= 0 && abs(actual - last) > 2
            // Re-apply periodically: the stock service resets the MCU on screen on/off.
            if (last < 0 || abs(target - last) >= 3 || (target == 100 && last != 100) || overridden || now - lastApply > 30_000) {
                Device.fanManual(target)
                last = target
                lastApply = now
            }
            state.value = FanRuntime(running = true, target = target, failsafe = failsafe)
            val mode = getString(if (p.fanMode == FanMode.FIXED) R.string.fan_fixed else curveName(p.fanCurve))
            val temp = t?.let { "%.0f °C".format(it) } ?: "—"
            if (Build.VERSION.SDK_INT < 33 ||
                checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            ) {
                nm.notify(NOTIF_ID, notification(getString(R.string.service_text, mode, temp, target)))
            }
            withTimeoutOrNull(2_000) { kick.receive() }
        }
    }

    private fun curveName(c: CurvePreset) = when (c) {
        CurvePreset.SILENT -> R.string.curve_silent
        CurvePreset.BALANCED -> R.string.curve_balanced
        CurvePreset.COOL -> R.string.curve_cool
    }

    private fun notification(text: String): Notification {
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_logo)
            .setContentTitle(getString(R.string.service_title))
            .setContentText(text)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        scope.cancel()
        state.value = FanRuntime()
        // Always hand the fan back to the stock controller when we stop.
        Thread {
            Device.fanAuto()
            Device.resumeStockFan()
        }.start()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "fan"
        private const val NOTIF_ID = 1
        val state = MutableStateFlow(FanRuntime())

        fun start(ctx: Context) {
            ctx.startForegroundService(Intent(ctx, FanService::class.java))
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, FanService::class.java))
        }
    }
}
