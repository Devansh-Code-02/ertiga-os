# Universal Aftermarket Head Unit Compatibility Matrix (v2.0.0)

ERtiga OS v2.0.0 targets **Android 7.0 (API 24) through Android 14/15 (API 34+)** with zero AndroidX/Compose bloat so it runs smoothly across budget and flagship aftermarket Android stereos.

## Supported Platforms (Auto-Detected by `HeadUnitDetector`)
| Platform / Vendor | Common Chips / Boards | OEM Radio / BT / EQ / Bridge Support |
|---|---|---|
| Topway (`TS7`, `TS9`, `TS10`, `TS18`) | Spreadtrum / Unisoc / UIS | `com.tw.*`, `com.ts.*`, ZLink / TLink |
| FYT / SYU | `UIS7862`, `UIS8581A`, `SC9863A` | `com.syu.*`, `com.fyt.*`, CarLink / SpeedPlay |
| MTK / XYAuto | `8227L`, `AC8257`, `YT9216` | `com.xyauto.*`, `com.autochips.*`, `com.android.fmradio` |
| Rockchip MTC / HCT | `PX3`, `PX5`, `PX6`, `RK3399` | `com.microntek.*`, `com.hct.*` |
| Allwinner | `T3`, `T5`, `K2001`, `K2501` | Generic FM/BT + All Apps launcher |
| Qualcomm Auto | `SD662`, `SD665`, `QCM6125` | `com.hzbhd.*`, ZLink 5 / AutoKit / HUR |
| Tablets / Phones | Any Android 7–14 device | Full dashboard, GPS, OBD-II, Media, Gallery |

## Supported Screen Resolutions & Aspect Ratios (`DisplayAdapter`)
- **1024 × 600** (7"–9" Compact)
- **1280 × 720** (Standard HD — TS7 / TS10 reference)
- **1280 × 480 / 1920 × 720** (Ultrawide BMW / Audi / Mercedes style)
- **2000 × 1200** (2K QLED flagship displays)
- **768 × 1024 / 1080 × 1920** (Tesla-Style vertical portrait — auto-switches dock to top bar!)

Use **Settings → Display → UI Scale** (`85% / 100% / 115% / 130%`) if your head unit firmware reports incorrect LCD DPI.

## CarPlay / Android Auto Bridges
Auto-detected and launched in one tap from **CarPlay / AA** tile or Dock Slot:
- ZLink / ZLink 5 (`com.zjinnova.zlink`, `com.zjinnova.zlink5`)
- TLink (`com.tlink.app`)
- SpeedPlay / CarLink 2.0 (`com.suding.speedplay`, `com.carlink.app`)
- AutoKit / Carlinkit (`cn.manstep.phonlink`, `cn.manstep.phonlink2`)
- Headunit Reloaded (`gb.xxy.hr`)
- EasyConnection (`com.easyconn`)

## Honest Hardware Notes
- **OBD-II:** Requires a real Bluetooth Classic ELM327 adapter (SPP UUID `00001101-0000-1000-8000-00805F9B34FB`). Readings are never fabricated.
- **Equalizer / DSP:** Applies real `android.media.audiofx.Equalizer` bands when allowed by the firmware; otherwise offers a one-tap launcher for the unit's vendor DSP app.
- **Bluetooth Stack:** On units using a proprietary MCU Bluetooth app, ERtiga OS displays real Android profile status and provides a one-tap launcher in **Head Unit Hub**.
