# ERtiga OS — Apple CarPlay-Inspired Android Head Unit Interface

**ERtiga OS** is a native Kotlin Android application built specifically for the **Maruti Suzuki Ertiga** running on a **TS7 aftermarket Android 10 head unit (3GB RAM, 1280 × 720 landscape)**.

It recreates the iconic Apple CarPlay split dashboard, frosted-glass vertical dock, squircle app launcher, and smooth touch targets — using pure Android Framework APIs + `kotlin-stdlib` with **zero heavy UI frameworks** for fast startup, low RAM consumption, and reliable offline operation.

---

## Key Features

- **Apple CarPlay-Inspired 1280×720 Layout**
  - Left-side vertical frosted-glass dock (instant toggle to **Right side** for India RHD drivers!)
  - Live clock, Wi-Fi / Bluetooth / GPS signal stack, 3 pinned squircle icons (Navigation, Music, Phone), and CarPlay Grid/Dashboard switcher
  - **3 Dashboard Layouts**: *CarPlay Classic*, *50/50 Balanced Split*, and *Media Focus*
  - Slim bottom navigation strip (`Home · Apps · Nav · Music · Phone · Ertiga · Gallery · Settings`) + Date + Sun/Moon theme quick switch
- **Real Maruti Suzuki Ertiga Vehicle Catalog & Gallery**
  - Factually accurate **4-step configurator**: Generation → Model Year → Variant → Official Exterior Colour
    - **1st Gen Pre-Facelift (2012–2015)**: Superior White, Silky Silver, Granite Grey, Serene Blue, Fire Brick Red, Dusky Brown, Ecru Beige
    - **1st Gen Facelift SHVS (2015–2018)**: Superior White, Silky Silver, Granite Grey, Serene Blue, Pearl Blue Blaze, Radiant Beige
    - **2nd Gen HEARTECT (2018–2022)**: Pearl Arctic White, Metallic Silky Silver, Metallic Magma Grey, Pearl Metallic Auburn Red, Pearl Metallic Oxford Blue
    - **2nd Gen Facelift DualJet (2022–2026)**: Pearl Arctic White, Splendid Silver, Metallic Magma Grey, Pearl Metallic Auburn Red, Prime Oxford Blue, Pearl Metallic Dignity Brown, Pearl Midnight Black / Bluish Black
  - **24 verified real CC-licensed / Public Domain Wikimedia Commons photographs** (zero AI-generated cars, zero XL6/Swift substitutions) across Front, Rear, Side, 3/4 View, and Interior angles
  - Full author & license attribution inside the gallery
  - Memory-safe loader: Bundled APK assets → local disk cache → live Wikimedia Commons fetch on Wi-Fi (`RGB_565` + `inSampleSize` + capped 18 MB RAM LRU cache)
- **Real Hardware & Android 10 Integrations**
  - **GPS & Navigation**: Real `LocationManager` fixes, accuracy-gated speed in km/h or mph, heading, altitude, live trip odometer, Google Maps / Waze / Mappls / HERE shortcuts
  - **Bluetooth**: Real `BluetoothAdapter` + A2DP/HFP profile inspection + Android Bluetooth settings launcher (never fakes connection status)
  - **Wi-Fi**: Android 10 `ConnectivityManager.NetworkCallback`, RSSI bars, SSID (with location permission), internet validation
  - **Music**: Local `MediaStore` audio library playback (`MediaPlayer`) + embedded album art + Bluetooth AVRCP / Spotify / YT Music hardware media keys + optional `NotificationListenerService` live metadata sync
  - **Phone**: Real Dialer, Contacts, Call Log launchers + live Bluetooth hands-free status
  - **Radio**: OEM FM Radio launcher (`com.syu.radio` / All Apps) + web radio fallback
  - **Vehicle Dashboard**: Real GPS speedometer gauge, trip distance/time/avg/max speed with Reset, head unit battery/supply readout when reported, and honest OBD-II note
  - **Weather**: Live Open-Meteo API (no API key!) with GPS coordinates + offline JSON caching
- **Themes & Customisation (Instant Hot-Swap — No Restart)**
  - `CarPlay Dark`, `CarPlay Light`, `Premium Black`, `Blue Luxury`, `Silver Theme`
  - Optional **Ertiga Paint Accent Sync**
  - 4 Clock Styles, 3 Icon Sizes, Custom Wallpaper Picker, Instant Brightness Slider
- **Complete 11-Section Settings & Optional Boot Auto-Start**
  - Includes `HOME` launcher category + `BootReceiver` (respects user toggle)

---

## Bundling Real Offline Ertiga Photos (~18–24 MB APK)

Because this app contains **only real CC/PD photographs** (never AI-generated fakes), the sandbox-compiled APK ships without the remote image binaries pre-downloaded.

To embed all **24 real Maruti Suzuki Ertiga photos** offline (making a ~18–24 MB standalone APK):

```bash
python3 scripts/fetch_ertiga_photos.py
bash scripts/build_apk.sh
```

Even without bundling them, the app automatically downloads and caches the real Wikimedia Commons photographs on-device the first time the TS7 head unit connects to Wi-Fi!

---

## Project Structure

- `app/` — Complete Android Studio Gradle module (`compileSdk 34`, `minSdk 26`, `targetSdk 29`)
- `scripts/build_apk.sh` — Standalone offline builder (`aapt2` + `kotlinc 1.9.22` + `d8` + `zipalign` + `apksigner`)
- `scripts/fetch_ertiga_photos.py` — Downloads all 24 verified real Wikimedia Commons Ertiga photographs
- `docs/INSTALLATION.md` — Step-by-step installation on TS7 Android 10 head unit
- `docs/PERMISSIONS.md` — Every permission explained honestly
- `docs/COMPATIBILITY.md` — TS7 hardware notes & limitations
- `dist/ErtigaOS-v1.0.0-android10.apk` — Ready-to-install signed APK
