package com.imryuma.picocontrolcenter.ui

import android.content.Intent
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Battery5Bar
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.imryuma.picocontrolcenter.BuildConfig
import com.imryuma.picocontrolcenter.MainViewModel
import com.imryuma.picocontrolcenter.R
import com.imryuma.picocontrolcenter.core.CurvePreset
import com.imryuma.picocontrolcenter.core.Device
import com.imryuma.picocontrolcenter.core.FAILSAFE_TRIGGER
import com.imryuma.picocontrolcenter.core.FanMode
import com.imryuma.picocontrolcenter.core.FanService
import com.imryuma.picocontrolcenter.core.Locales
import com.imryuma.picocontrolcenter.core.SavedItem
import com.imryuma.picocontrolcenter.core.SavedKey
import com.imryuma.picocontrolcenter.core.Status
import kotlin.math.roundToInt

private enum class Tab(@StringRes val label: Int, val icon: ImageVector) {
    DASHBOARD(R.string.nav_dashboard, Icons.Rounded.Dashboard),
    FAN(R.string.nav_fan, Icons.Rounded.Air),
    DISPLAY(R.string.nav_display, Icons.Rounded.LightMode),
    TOOLS(R.string.nav_tools, Icons.Rounded.Build),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings),
}

@Composable
fun AppRoot(vm: MainViewModel, onLanguageChanged: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.DASHBOARD) }
    val status by vm.status.collectAsStateWithLifecycle()

    // Surface sets LocalContentColor, so untinted text is light on the dark background.
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Row(Modifier.fillMaxSize()) {
        NavigationRail(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            header = {
                Box(
                    Modifier.padding(top = 16.dp, bottom = 12.dp).size(44.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_logo), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                }
            },
        ) {
            Tab.entries.forEach { t ->
                NavigationRailItem(
                    selected = tab == t,
                    onClick = { tab = t },
                    icon = { Icon(t.icon, null) },
                    label = { Text(stringResource(t.label), maxLines = 1) },
                )
            }
        }
        Column(
            Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp)
        ) {
            Text(
                stringResource(tab.label),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, bottom = 12.dp),
            )
            if (status.loaded && !status.root) RootBanner(onRetry = vm::retryRoot)
            Column(Modifier.widthIn(max = 980.dp)) {
                when (tab) {
                    Tab.DASHBOARD -> Dashboard(vm, status)
                    Tab.FAN -> FanScreen(vm, status)
                    Tab.DISPLAY -> DisplayScreen(vm, status)
                    Tab.TOOLS -> ToolsScreen(vm)
                    Tab.SETTINGS -> SettingsScreen(vm, onLanguageChanged)
                }
            }
        }
    }
}
}

@Composable
private fun RootBanner(onRetry: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            Spacer(Modifier.width(14.dp))
            Text(stringResource(R.string.root_missing), Modifier.weight(1f))
            Spacer(Modifier.width(14.dp))
            OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }
    }
}

private const val FACTORY_TESTS = "com.picovr.factorytest/.PicoFactoryTestManualActivity"

private fun fmtTemp(t: Float?) = t?.let { "${it.roundToInt()} °C" } ?: "—"

// ---------------------------------------------------------------- Dashboard

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Dashboard(vm: MainViewModel, s: Status) {
    val fan by FanService.state.collectAsStateWithLifecycle()
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        maxItemsInEachRow = 4,
    ) {
        val tileMod = Modifier.widthIn(min = 200.dp).weight(1f)
        StatTile(Icons.Rounded.Memory, stringResource(R.string.cpu), fmtTemp(s.cpuTemp), valueColor = tempColor(s.cpuTemp), modifier = tileMod)
        StatTile(Icons.Rounded.DeveloperBoard, stringResource(R.string.gpu), fmtTemp(s.gpuTemp), valueColor = tempColor(s.gpuTemp), modifier = tileMod)
        StatTile(
            Icons.Rounded.Air, stringResource(R.string.fan),
            s.fanDuty?.let { "$it %" } ?: "—",
            sub = (s.fanRpm?.let { stringResource(R.string.rpm_fmt, it) } ?: "—") + " · " + fanModeLabel(vm.fanMode, vm.fanCurve) +
                if (fan.failsafe) " ⚠" else "",
            modifier = tileMod,
        )
        StatTile(
            Icons.Rounded.Battery5Bar, stringResource(R.string.battery),
            s.batteryLevel?.let { "$it %" } ?: "—",
            sub = fmtTemp(s.batteryTemp) + " · " + stringResource(if (s.charging) R.string.charging else R.string.discharging),
            modifier = tileMod,
        )
        StatTile(Icons.Rounded.LightMode, stringResource(R.string.brightness), s.brightness?.let { "$it %" } ?: "—", modifier = tileMod)
        StatTile(Icons.Rounded.Visibility, stringResource(R.string.ipd), s.ipdMm?.let { "%.1f mm".format(it) } ?: "—", modifier = tileMod)
        StatTile(Icons.Rounded.Speed, stringResource(R.string.refresh_rate), s.refreshRate?.let { "$it Hz" } ?: "—", modifier = tileMod)
        StatTile(Icons.Rounded.Memory, stringResource(R.string.mcu_fw), Device.mcuVersion ?: "—", modifier = tileMod)
    }
}

@Composable
private fun fanModeLabel(mode: FanMode, curve: CurvePreset): String = when (mode) {
    FanMode.AUTO -> stringResource(R.string.fan_auto)
    FanMode.FIXED -> stringResource(R.string.fan_fixed)
    FanMode.CURVE -> stringResource(curveLabel(curve))
}

private fun curveLabel(c: CurvePreset) = when (c) {
    CurvePreset.SILENT -> R.string.curve_silent
    CurvePreset.BALANCED -> R.string.curve_balanced
    CurvePreset.COOL -> R.string.curve_cool
}

// ---------------------------------------------------------------- Fan

@Composable
private fun FanScreen(vm: MainViewModel, s: Status) {
    val fan by FanService.state.collectAsStateWithLifecycle()

    PanelCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(fmtTemp(s.cpuTemp), fontSize = 40.sp, fontWeight = FontWeight.Bold, color = tempColor(s.cpuTemp))
                Text(stringResource(R.string.cpu), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.weight(1f)) {
                Text(s.fanDuty?.let { "$it %" } ?: "—", fontSize = 40.sp, fontWeight = FontWeight.Bold)
                Text(s.fanRpm?.let { stringResource(R.string.rpm_fmt, it) } ?: stringResource(R.string.fan), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (fan.running && fan.target != null) {
                Column(Modifier.weight(1f)) {
                    Text("${fan.target} %", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = if (fan.failsafe) Hot else Accent)
                    Text(stringResource(R.string.current_target), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    SectionTitle(stringResource(R.string.fan_mode))
    PanelCard {
        if (s.loaded && !s.mcu) {
            WarningLine(stringResource(R.string.fan_no_root))
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { vm.launch(FACTORY_TESTS) }) { Text(stringResource(R.string.open_factory_tests)) }
            Spacer(Modifier.height(16.dp))
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            FanMode.entries.forEachIndexed { i, m ->
                SegmentedButton(
                    selected = vm.fanMode == m,
                    onClick = { vm.selectFanMode(m) },
                    enabled = s.mcu || m == FanMode.AUTO,
                    shape = SegmentedButtonDefaults.itemShape(i, FanMode.entries.size),
                ) {
                    Text(stringResource(when (m) {
                        FanMode.AUTO -> R.string.fan_auto
                        FanMode.FIXED -> R.string.fan_fixed
                        FanMode.CURVE -> R.string.fan_curve
                    }))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(when (vm.fanMode) {
                FanMode.AUTO -> R.string.fan_auto_desc
                FanMode.FIXED -> R.string.fan_fixed_desc
                FanMode.CURVE -> R.string.fan_curve_desc
            }),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        when (vm.fanMode) {
            FanMode.FIXED -> {
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.fan_speed), Modifier.width(120.dp), style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = vm.fanFixed.toFloat(),
                        onValueChange = { vm.setFixed(it.roundToInt(), commit = false) },
                        onValueChangeFinished = { vm.setFixed(vm.fanFixed, commit = true) },
                        valueRange = Device.FAN_MIN_DUTY.toFloat()..100f,
                        steps = 15,
                        modifier = Modifier.weight(1f),
                    )
                    Text("${vm.fanFixed} %", Modifier.width(72.dp).padding(start = 12.dp), fontWeight = FontWeight.SemiBold)
                }
                if (vm.fanFixed < 30) WarningLine(stringResource(R.string.fan_low_warning))
            }

            FanMode.CURVE -> {
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CurvePreset.entries.forEach { c ->
                        CurveCard(c, selected = vm.fanCurve == c, modifier = Modifier.weight(1f)) { vm.selectCurve(c) }
                    }
                }
                Spacer(Modifier.height(16.dp))
                CurveChart(vm.fanCurve, s.cpuTemp)
            }

            FanMode.AUTO -> {}
        }
        if (vm.fanMode != FanMode.AUTO) {
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.fan_failsafe, FAILSAFE_TRIGGER),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RootNote(s: Status) {
    if (s.loaded && !s.root) {
        Text(
            stringResource(R.string.requires_root),
            style = MaterialTheme.typography.labelMedium,
            color = Warm,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun WarningLine(text: String) {
    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Warning, null, tint = Warm, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = Warm, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CurveCard(c: CurvePreset, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val desc = when (c) {
        CurvePreset.SILENT -> R.string.curve_silent_desc
        CurvePreset.BALANCED -> R.string.curve_balanced_desc
        CurvePreset.COOL -> R.string.curve_cool_desc
    }
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
        ),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(curveLabel(c)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(stringResource(desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CurveChart(curve: CurvePreset, temp: Float?) {
    val grid = MaterialTheme.colorScheme.outlineVariant
    val line = MaterialTheme.colorScheme.primary
    val dot = tempColor(temp).takeIf { temp != null } ?: line
    val tMin = 35f
    val tMax = 85f
    Column {
        Canvas(Modifier.fillMaxWidth().height(160.dp)) {
            fun x(t: Float) = (t - tMin) / (tMax - tMin) * size.width
            fun y(d: Float) = size.height - d / 100f * size.height
            for (d in listOf(0f, 25f, 50f, 75f, 100f)) {
                drawLine(grid, Offset(0f, y(d)), Offset(size.width, y(d)), strokeWidth = 1f)
            }
            val path = Path()
            var t = tMin
            path.moveTo(x(t), y(curve.dutyAt(t).toFloat()))
            while (t <= tMax) {
                path.lineTo(x(t), y(curve.dutyAt(t).toFloat()))
                t += 0.5f
            }
            drawPath(path, line, style = Stroke(width = 5f, cap = StrokeCap.Round))
            if (temp != null) {
                val tc = temp.coerceIn(tMin, tMax)
                drawCircle(dot, radius = 10f, center = Offset(x(tc), y(curve.dutyAt(tc).toFloat())))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(35, 45, 55, 65, 75, 85).forEach {
                Text("$it°", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ---------------------------------------------------------------- Display & power

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DisplayScreen(vm: MainViewModel, s: Status) {
    val sys by vm.system.collectAsStateWithLifecycle()
    var bri by remember { mutableFloatStateOf(-1f) }
    LaunchedEffect(s.brightness) { if (bri < 0 && s.brightness != null) bri = s.brightness.toFloat() }
    var askReboot by remember { mutableStateOf(false) }
    var refreshChanged by rememberSaveable { mutableStateOf(false) }

    val ctx = LocalContext.current
    val canBrightness = s.mcu || Settings.System.canWrite(ctx)
    SectionTitle(stringResource(R.string.display))
    PanelCard {
        Label(stringResource(R.string.brightness), stringResource(R.string.brightness_desc))
        if (!canBrightness && s.loaded) {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.write_settings_needed), Modifier.weight(1f), color = Warm)
                OutlinedButton(onClick = {
                    ctx.startActivity(
                        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, "package:${ctx.packageName}".toUri())
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }) { Text(stringResource(R.string.allow)) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Slider(
                value = bri.coerceAtLeast(1f),
                onValueChange = { bri = it },
                onValueChangeFinished = { vm.setBrightness(bri.roundToInt()) },
                valueRange = 1f..100f,
                enabled = canBrightness && bri >= 0,
                modifier = Modifier.weight(1f),
            )
            Text(if (bri >= 0) "${bri.roundToInt()} %" else "—", Modifier.width(72.dp).padding(start = 12.dp), fontWeight = FontWeight.SemiBold)
        }
        HorizontalDivider(Modifier.padding(vertical = 14.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Label(stringResource(R.string.refresh_rate), stringResource(R.string.refresh_desc))
        RootNote(s)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            SingleChoiceSegmentedButtonRow(Modifier.width(260.dp)) {
                listOf(72, 90).forEachIndexed { i, hz ->
                    SegmentedButton(
                        selected = sys.refreshRate == hz,
                        onClick = {
                            if (sys.refreshRate != hz) {
                                vm.setRefreshRate(hz)
                                refreshChanged = true
                            }
                        },
                        enabled = s.root,
                        shape = SegmentedButtonDefaults.itemShape(i, 2),
                    ) { Text("$hz Hz") }
                }
            }
            if (refreshChanged) {
                Spacer(Modifier.width(16.dp))
                OutlinedButton(onClick = { askReboot = true }) {
                    Icon(Icons.Rounded.RestartAlt, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.reboot_now))
                }
            }
        }
    }

    SectionTitle(stringResource(R.string.power))
    PanelCard {
        Label(stringResource(R.string.sleep_delay), stringResource(R.string.sleep_delay_desc))
        RootNote(s)
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(15, 30, 60, 300, 600, 1800, -1).forEach { sec ->
                FilterChip(
                    selected = sys.sleepDelay == sec,
                    onClick = { vm.setSleepDelay(sec) },
                    enabled = s.root,
                    label = {
                        Text(when {
                            sec < 0 -> stringResource(R.string.never)
                            sec < 60 -> stringResource(R.string.seconds_fmt, sec)
                            else -> stringResource(R.string.minutes_fmt, sec / 60)
                        })
                    },
                )
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 14.dp), color = MaterialTheme.colorScheme.outlineVariant)
        SwitchRow(stringResource(R.string.sleep_static), stringResource(R.string.sleep_static_desc), sys.sleepStatic == true, s.root, vm::setSleepStatic)
        val canStay = s.root || Device.canWriteSecure(ctx)
        SwitchRow(
            stringResource(R.string.stay_awake),
            if (canStay || !s.loaded) stringResource(R.string.stay_awake_desc) else stringResource(R.string.stay_awake_adb),
            sys.stayAwake == true, canStay, vm::setStayAwake,
        )
    }

    if (askReboot) RebootDialog(onConfirm = { askReboot = false; vm.reboot() }, onDismiss = { askReboot = false })
}

@Composable
private fun RebootDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.RestartAlt, null) },
        title = { Text(stringResource(R.string.confirm_reboot)) },
        confirmButton = { Button(onClick = onConfirm) { Text(stringResource(R.string.confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// ---------------------------------------------------------------- Tools

@Composable
private fun ToolsScreen(vm: MainViewModel) {
    val sys by vm.system.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var askReboot by remember { mutableStateOf(false) }

    SectionTitle(stringResource(R.string.overlays))
    PanelCard {
        RootNote(status)
        SwitchRow(stringResource(R.string.fps_overlay), stringResource(R.string.fps_overlay_desc), sys.fpsOverlay == true, status.root, vm::setFpsOverlay)
        SwitchRow(stringResource(R.string.status_overlay), stringResource(R.string.status_overlay_desc), sys.statusOverlay == true, status.root, vm::setStatusOverlay)
    }

    SectionTitle(stringResource(R.string.shortcuts))
    PanelCard {
        ShortcutRow(Icons.Rounded.SettingsApplications, R.string.sc_android_settings, R.string.sc_android_settings_desc) {
            ctx.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        ShortcutRow(Icons.Rounded.DeveloperBoard, R.string.sc_dev_settings, R.string.sc_dev_settings_desc) {
            vm.launch("com.pvr.developmentsettings/.UserConfigSettingsActivity")
        }
        ShortcutRow(Icons.Rounded.Public, R.string.sc_hidden_settings, R.string.sc_hidden_settings_desc) {
            vm.launch("com.picovr.factorytest/.setting.PicoSettingMainActivity")
        }
        ShortcutRow(Icons.Rounded.Air, R.string.sc_factory_tests, R.string.sc_factory_tests_desc) {
            vm.launch(FACTORY_TESTS)
        }
        ShortcutRow(Icons.Rounded.ReceiptLong, R.string.sc_logcatch, R.string.sc_logcatch_desc) {
            vm.launch("com.picovr.logcatchsettings/.MainActivity")
        }
        if (status.root) {
            ShortcutRow(Icons.Rounded.RestartAlt, R.string.sc_reboot, R.string.sc_reboot_desc, last = true) {
                askReboot = true
            }
        }
    }
    if (askReboot) RebootDialog(onConfirm = { askReboot = false; vm.reboot() }, onDismiss = { askReboot = false })
}

@Composable
private fun ShortcutRow(icon: ImageVector, @StringRes title: Int, @StringRes desc: Int, last: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(desc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (!last) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

// ---------------------------------------------------------------- Settings

private fun savedLabel(k: SavedKey) = when (k) {
    SavedKey.FAN -> R.string.fan_mode
    SavedKey.BRIGHTNESS -> R.string.brightness
    SavedKey.REFRESH -> R.string.refresh_rate
    SavedKey.SLEEP_DELAY -> R.string.sleep_delay
    SavedKey.SLEEP_STATIC -> R.string.sleep_static
    SavedKey.STAY_AWAKE -> R.string.stay_awake
    SavedKey.FPS_OVERLAY -> R.string.fps_overlay
    SavedKey.STATUS_OVERLAY -> R.string.status_overlay
}

@Composable
private fun savedValue(item: SavedItem, vm: MainViewModel): String {
    val v = item.value
    return when (item.key) {
        SavedKey.FAN -> when (v as FanMode) {
            FanMode.FIXED -> stringResource(R.string.fan_fixed) + " · ${vm.fanFixed} %"
            FanMode.CURVE -> stringResource(R.string.fan_curve) + " · " + stringResource(curveLabel(vm.fanCurve))
            FanMode.AUTO -> stringResource(R.string.fan_auto)
        }
        SavedKey.BRIGHTNESS -> "$v %"
        SavedKey.REFRESH -> "$v Hz"
        SavedKey.SLEEP_DELAY -> (v as Int).let {
            when {
                it < 0 -> stringResource(R.string.never)
                it < 60 -> stringResource(R.string.seconds_fmt, it)
                else -> stringResource(R.string.minutes_fmt, it / 60)
            }
        }
        else -> stringResource(if (v == true) R.string.on else R.string.off)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsScreen(vm: MainViewModel, onLanguageChanged: () -> Unit) {
    SectionTitle(stringResource(R.string.startup))
    PanelCard {
        val st by vm.status.collectAsStateWithLifecycle()
        SwitchRow(
            stringResource(R.string.apply_on_boot),
            stringResource(if (st.root || !st.loaded) R.string.apply_on_boot_desc else R.string.boot_requires_root),
            vm.applyOnBoot && st.root, enabled = st.root, onChange = vm::updateApplyOnBoot,
        )
        HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Label(stringResource(R.string.saved_title), stringResource(R.string.saved_hint))
        Spacer(Modifier.height(8.dp))
        if (vm.saved.isEmpty()) {
            Text(stringResource(R.string.nothing_saved), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            vm.saved.forEach { item ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(savedLabel(item.key)), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    Text(
                        savedValue(item, vm),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    TextButton(onClick = { vm.forget(item.key) }) { Text(stringResource(R.string.forget)) }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = vm::clearSaved) { Text(stringResource(R.string.reset_saved)) }
        }
    }

    SectionTitle(stringResource(R.string.language))
    PanelCard {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Locales.supported.forEach { tag ->
                FilterChip(
                    selected = vm.language == tag,
                    onClick = {
                        if (vm.language != tag) {
                            vm.updateLanguage(tag)
                            onLanguageChanged()
                        }
                    },
                    label = { Text(if (tag.isEmpty()) stringResource(R.string.language_system) else Locales.displayName(tag)) },
                )
            }
        }
    }

    SectionTitle(stringResource(R.string.about))
    PanelCard {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.version_fmt, BuildConfig.VERSION_NAME), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.about_desc))
        Device.mcuVersion?.let {
            Spacer(Modifier.height(8.dp))
            Text("${stringResource(R.string.mcu_fw)}: $it", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
