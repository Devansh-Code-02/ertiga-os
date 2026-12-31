# Device Compatibility & TS7 Head Unit Notes

## Target Hardware Profile
- **Unit**: TS7 Aftermarket Android Head Unit
- **OS**: Android 10 (API 29) — supported down to Android 8.0 (API 26)
- **RAM**: Optimized for **2GB–3GB RAM**
  - Zero AndroidX / Compose / Glide / OkHttp overhead
  - RAM image cache strictly capped (`min(maxMemory / 8, 18 MB)`)
  - All photos decoded in `RGB_565` with `inSampleSize` downsampling (~1.8 MB RAM per 1280×720 wallpaper)
  - All background timers stop cleanly in `onPause()`
- **Display**: Designed specifically for **1280 × 720 landscape** (`sensorLandscape` locked, immersive fullscreen)
- **Vehicle**: Maruti Suzuki Ertiga (Gen 1, Gen 1 FL, Gen 2, Gen 2 FL)

## Honest Aftermarket Head Unit Limitations
TS7 head units ship with diverse MCU firmware builds from different suppliers. Please note:

1. **Bluetooth Stack**: Some TS7 units route phone calls and A2DP audio through a proprietary OEM MCU Bluetooth service rather than standard Android `BluetoothA2dp`/`BluetoothHeadset` profiles. ERtiga OS reads standard Android APIs only and provides one-tap access to Android Bluetooth Settings and your OEM app via **Head Unit Apps**.
2. **FM Radio**: Android does not offer a public FM tuner API. The Radio screen launches the common `com.syu.radio` package when installed, or directs you to **Head Unit Apps** / online radio.
3. **CAN Bus & OBD-II**: ERtiga OS does **not** fabricate RPM, fuel level, coolant temperature, or tire pressure. Real ECU telemetry requires a compatible Bluetooth ELM327 OBD-II adapter and dedicated OBD integration.
4. **Steering Wheel Controls (SWC)**: Hardware media keys sent by your head unit's SWC mapper (`KEYCODE_MEDIA_PLAY_PAUSE`, `NEXT`, `PREVIOUS`) work natively through Android's `AudioManager`. ERtiga OS does not modify factory SWC firmware mappings.
5. **Native Apple CarPlay / Android Auto**: This application is an **original Apple CarPlay-inspired Android launcher/dashboard**, not a replacement for Apple's certified wireless CarPlay dongle/protocol.
6. **Auto-Start on Boot**: Android 10 restricts background activity launches on some firmware builds. Setting **ERtiga OS** as the **Default Home Launcher** is the most dependable way to start automatically at ignition.
7. **Brightness**: Global system brightness requires the `WRITE_SETTINGS` special permission; window-level brightness works immediately without extra permissions.

## Verified Test Matrix Checklist (Manual On-Device)
Before daily driving use, verify on your TS7 unit:
- [ ] Cold launch time (< 1.5s) and smooth touch response at 1280 × 720
- [ ] GPS lock outdoors (verify speed reads `--` indoors and live `km/h` when moving)
- [ ] Wi-Fi connect/disconnect (verify weather switches cleanly between Live and Cached)
- [ ] Bluetooth connect/disconnect with your phone (verify real device name updates)
- [ ] Music playback from local storage + Spotify/BT AVRCP controls
- [ ] Theme switch (`CarPlay Dark` / `CarPlay Light` / `Premium Black` / `Blue Luxury` / `Silver Theme`) without flicker
- [ ] Dock toggle (Left CarPlay ↔ Right India RHD)
- [ ] Offline boot & gallery fallback when Wi-Fi is off
