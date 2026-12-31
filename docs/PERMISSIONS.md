# Permissions Documentation — ERtiga OS

ERtiga OS targets **Android 10 (API 29)** and works gracefully even if you deny optional permissions. Core dashboard features (clock, themes, vehicle selector, app launcher, brightness overlay, cached photos) require **no dangerous permissions** and work fully offline.

| Permission | Type | Why It Is Used | If Denied |
|---|---|---|---|
| `INTERNET` | Normal | Fetches real weather from Open-Meteo and real Wikimedia Commons Ertiga photographs | Offline dashboard works; cached weather/photos used |
| `ACCESS_NETWORK_STATE` | Normal | Detects live internet availability before making requests | Falls back cleanly to offline state |
| `ACCESS_WIFI_STATE` / `CHANGE_WIFI_STATE` | Normal | Shows real Wi-Fi enabled state & signal bars | Wi-Fi pill shows unavailable |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | Runtime | Live GPS speed, coordinates, heading, altitude, trip odometer, local weather coordinates, and Android 10 requirement for reading Wi-Fi SSID | Shows `Permission needed` & `--` speed; never fakes GPS |
| `BLUETOOTH` / `BLUETOOTH_ADMIN` | Normal (API 29) | Shows real Bluetooth on/off state, paired devices, and connected A2DP/HFP device names | Shows `Unavailable` or `Off`; never fakes connection |
| `READ_EXTERNAL_STORAGE` | Runtime | Scans local MP3/M4A/FLAC/WAV music library on head unit storage/USB | Local library stays empty; BT/app streaming still works |
| `READ_CONTACTS` / `READ_CALL_LOG` / `READ_PHONE_STATE` | Runtime (Optional) | Supports Phone dashboard shortcuts and optional system integration | Shortcuts open system Dialer/Contacts/Recents directly |
| `WRITE_SETTINGS` | Special (Optional) | Syncs slider to global Android system brightness | Window-level brightness slider still works instantly |
| `RECEIVE_BOOT_COMPLETED` | Normal | Optional auto-launch after head unit boot (only when enabled in Settings) | App launches manually or via `HOME` launcher role |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Special (Optional) | Reads real active `MediaSession` track metadata from Spotify, YT Music, and Bluetooth audio | Media buttons still work via `AudioManager` media keys; metadata shows generic active state |
