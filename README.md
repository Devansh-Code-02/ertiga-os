# ERtiga OS v2.1.0 Deluxe Universal — CarPlay-Inspired Android Head Unit Interface

**ERtiga OS** is a native Kotlin Android launcher & dashboard built for the **Maruti Suzuki Ertiga**, engineered to run smoothly on **virtually every aftermarket Android car display** — now bundled offline with **10 HD `1920×1080` CarPlay & Ertiga Paint Wallpapers**, **8 Stereo Automotive WAV Chimes & Cabin Rain Loop**, and a **90-City Offline India Database**!

### Direct Download (v2.1.0 Deluxe Universal — ~20.5 MB)
- **[Download ErtigaOS-v2.1.0-deluxe-universal.apk](https://raw.githubusercontent.com/Devansh-Code-02/ertiga-os/main/dist/ErtigaOS-v2.1.0-deluxe-universal.apk)** *(21,438,402 bytes, Android 7.0 – Android 14/15, API 24–34, signed v2/v3)*

---

## Supported Aftermarket Head Units & Screens
- **Platforms:** Topway (`TS7` / `TS9` / `TS10` / `TS18`), FYT/SYU (`UIS7862` / `UIS8581A`), MTK / XYAuto (`8227L` / `AC8257` / `YT9216`), Rockchip MTC (`PX3` / `PX5` / `PX6`), Allwinner (`T3` / `T5` / `K2001` / `K2501`), Qualcomm (`SD662` / `QCM6125`), and standard Android tablets/phones.
- **Resolutions & Orientations:**
  - Compact 7"–9" (`1024 × 600`)
  - Standard HD (`1280 × 720`)
  - Ultrawide BMW/Audi/Merc bar (`1280 × 480`, `1920 × 720`)
  - 2K QLED (`2000 × 1200`)
  - **Tesla-Style Vertical Portrait** (`768 × 1024`, `1080 × 1920`)
- **UI Scale Override:** `85%`, `100%`, `115%`, `130%` for head units with inaccurate factory LCD DPI.
- **Android Versions:** **Android 7.0 (API 24)** through **Android 14/15 (API 34+)**.

---

## Complete Feature Suite (v2.0.0 Universal)
- **Apple CarPlay-Exact Dashboard & Dock**
  - Frosted-glass dock (Left / Right for India RHD, or Top Horizontal in Tesla Portrait mode)
  - **3 Customizable Pinned App Slots** + **Voice Assistant Mic button** + Grid/Dashboard toggle
  - 3 Home Layouts (*CarPlay Classic*, *50/50 Balanced*, *Media Focus*) + **6 instant hot-swappable themes** (*CarPlay Dark*, *CarPlay Light*, *Premium Black*, *Blue Luxury*, *Silver Theme*, *Sunset Night*)
  - **Auto Solar Day / Night Mode** (real GPS sunrise/sunset calculation) + **Anti-Glare Night Dimmer Overlay**
- **Real Maruti Suzuki Ertiga Gallery (24 Verified Wikimedia Commons CC/PD Photos)**
  - Factually accurate 4-generation matrix (`Gen 1 2012–15`, `Gen 1 FL 2015–18`, `Gen 2 2018–22`, `Gen 2 FL 2022–26`) with exact per-generation variants & official India colours
  - Auto-downloads & caches real photos on Wi-Fi (or bundle offline with `python3 scripts/fetch_ertiga_photos.py && bash scripts/build_apk.sh`)
- **Real Hardware Integrations**
  - **ELM327 Bluetooth OBD-II Live Diagnostics** — real RFCOMM SPP ECU telemetry (RPM, Speed, Coolant, Throttle, Load, Voltage, Intake Air, Fuel Level; never fakes data!)
  - **Universal Head Unit Hub** — auto-detects installed OEM **Radio**, **Bluetooth**, **DSP/EQ**, **CAN Bus**, **DVR**, **Steering Wheel Keys**, and **CarPlay / Android Auto Bridges** (`ZLink`, `ZLink 5`, `TLink`, `SpeedPlay`, `CarLink 2.0`, `AutoKit`, `Headunit Reloaded`, `EasyConnection`)
  - **GPS Navigation & Overspeed Chime** — real `LocationManager` fixes, accuracy-gated speed, `Off / 80 / 100 / 120 km/h` highway alert, Google Maps / Waze / Mappls / HERE launchers
  - **Music, Volume & Real Equalizer** — `MediaStore` local player + album art + seek bar + BT AVRCP/Spotify/YT Music metadata sync + multi-stream volume sliders, Mute & 7 EQ presets
  - **Hardware Steering Wheel Controls (SWC)** — handles `PLAY_PAUSE`, `NEXT`, `PREV`, `VOICE_ASSIST` keys cleanly
  - **Parking Locator, Trip History & Ertiga Service Tracker** — save parked GPS pin + walking directions, archive up to 30 trips, track Odometer, Oil Service, Insurance, PUC & CNG Hydro-Test dates
  - **Live Weather** (Open-Meteo, no API key, offline cache)
  - **Crash Recovery Logger** — writes `last_crash.txt` cleanly to protect HOME launcher stability
  - **12-Section Settings & Optional Boot Auto-Start** (supports `BOOT_COMPLETED`, `LOCKED_BOOT_COMPLETED`, `QUICKBOOT_POWERON`, and `HOME` launcher role)
