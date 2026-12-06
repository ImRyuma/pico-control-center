<p align="center">
  <img src="docs/logo.svg" width="128" height="128" alt="Pico Control Center logo">
</p>

<h1 align="center">Pico Control Center</h1>

<p align="center">
  A lightweight, modern control center for <b>PICO 4 / PICO 4 Pro</b> headsets.<br>
  Built with Kotlin, Jetpack Compose and Material 3. Release APK is about 1.8 MB.
</p>

<p align="center">
  <img src="docs/screenshot-dashboard.png" width="820" alt="Dashboard">
</p>

One place to watch your headset and change the settings PICO OS hides or scatters: live system status,
display and refresh rate, sleep behavior, in-VR overlays, hidden PICO menus, cooling, and a saved profile
that is restored at every boot. Root (Magisk) is optional: it unlocks the full feature set.

## Screenshots

Rendered from the app's Compose UI with sample values, at the size of the PICO app window
(`./gradlew updateDebugScreenshotTest`, see `app/src/screenshotTest`).

| Display & power | Tools |
| --- | --- |
| ![Display and power settings](docs/screenshot-display.png) | ![Tools and shortcuts](docs/screenshot-tools.png) |
| **Settings** | **Fan** |
| ![Settings with the startup profile](docs/screenshot-settings.png) | ![Fan curve](docs/screenshot-fan.png) |

## Features

- **Dashboard**: live CPU and GPU temperature, battery level and temperature, brightness, IPD, refresh rate,
  cooling status and MCU firmware.
- **Display**: backlight brightness, refresh rate 72 / 90 Hz.
- **Power and sleep**: sleep delay after taking the headset off, sleep when motionless, stay awake while charging.
- **Overlays**: in-VR FPS counter and system status (CPU, GPU, memory).
- **Hidden menus and tools**: Android settings, PICO developer settings, PICO factory menu (region / country code),
  factory hardware tests, log capture, reboot.
- **Cooling**: keep the stock behavior, or pick a fixed fan speed or a temperature curve (Silent / Balanced / Cool)
  with a thermal failsafe.
- **Startup profile**: every value you change is saved and restored at boot. Settings lists each saved value
  with a Forget button.
- **Languages**: English, French, Spanish, German, Portuguese, Russian, Japanese, Simplified Chinese and Korean,
  with an in-app picker.

## Root and non-root modes

Pico Control Center works on any PICO 4 / 4 Pro. Root (Magisk) unlocks more. Root access is detected at launch; nothing is
requested if `su` is missing.

| Feature | Without root | With root |
| --- | --- | --- |
| Temperatures, battery, refresh rate | Yes | Yes |
| Fan control, fan RPM, IPD, MCU firmware | No: SELinux blocks third-party apps from the MCU service. Use the PICO factory test menu (speed holds only while that screen is open) | Yes |
| Brightness | Yes, after allowing "Modify system settings" | Yes, through the MCU |
| Stay awake while charging | After a one-time `adb shell pm grant com.imryuma.picocontrolcenter android.permission.WRITE_SECURE_SETTINGS` | Yes |
| Refresh rate, sleep, overlays, reboot | No | Yes |
| Shortcuts: Android settings, developer settings, factory menu and tests, log capture | Yes | Yes |
| Restore settings at startup | No: PICO OS blocks apps from starting at boot | Yes, via a Magisk boot script |

Requires the Android 10 (API 29) firmware shipped on these headsets.

## Build

```sh
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

Release builds are signed with the key configured in `~/.gradle/gradle.properties` (`PCC_STORE_FILE`,
`PCC_STORE_PASSWORD`, `PCC_KEY_ALIAS`, `PCC_KEY_PASSWORD`). Without it, they fall back to your debug key.
Prebuilt APKs are on the [Releases](https://github.com/ImRyuma/pico-control-center/releases) page.

## Notes

- PICO OS blocks `BOOT_COMPLETED` for third-party apps (`ProcessIntercept`: "It is forbidden to start a 3rd process by broadcast").
  Pico Control Center therefore installs a small Magisk `service.d` script that starts its service in boot mode. Turning off
  "Apply my settings at startup" removes the script.

- Hardware values come from the system thermal zones, `BatteryManager`, system properties and the display MCU
  client shipped with the firmware (`gd32ipdclient_test`).
- Cooling uses the MCU "fan test mode". The stock `pxrfanservice` drops it every 10 s, so it is paused
  (`sys.pxrfanservice.state=0`) while a fixed speed or a curve is active, and the speed stays constant.
  Choosing Auto, stopping the service or a crash of the app (through a small root watchdog) resumes it.
- Fixed speeds range from 20 % (the MCU minimum) to 100 %. Curves follow a smoothed CPU temperature, and the failsafe
  forces 100 % above 82 °C until the headset cools to 74 °C. Choosing Auto hands the fan back to the stock service.
- Fan RPM comes from the MCU tachometer (about 4,000 RPM at 20 % to 15,200 RPM at 100 % on a PICO 4 Pro).
- Refresh rate changes only take effect after a reboot.

## Disclaimer

This is an independent community project. It is not affiliated with, endorsed by or sponsored by PICO or ByteDance.

## License

MIT, see [LICENSE](LICENSE).
