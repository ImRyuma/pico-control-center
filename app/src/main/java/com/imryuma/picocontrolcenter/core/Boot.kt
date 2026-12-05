package com.imryuma.picocontrolcenter.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import java.util.Locale

/** Restores saved settings after the headset boots. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!Prefs(context).applyOnBoot) return
        // On PICO OS this broadcast never reaches third-party apps; the Magisk boot script does the same job.
        context.startForegroundService(Intent(context, FanService::class.java).putExtra("boot", true))
    }
}

/** In-app language override (works on Android 10, which has no per-app locale API). */
object Locales {
    val supported = listOf("", "en", "fr", "es", "de", "pt", "ru", "ja", "zh-CN", "ko")

    fun displayName(tag: String): String =
        Locale.forLanguageTag(tag).let { it.getDisplayName(it).replaceFirstChar { c -> c.titlecase(it) } }

    fun wrap(base: Context): Context {
        val tag = Prefs(base).language
        if (tag.isBlank()) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val cfg = Configuration(base.resources.configuration)
        cfg.setLocale(locale)
        return base.createConfigurationContext(cfg)
    }
}
