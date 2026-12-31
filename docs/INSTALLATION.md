# Installation Guide — TS7 Android 10 Head Unit

## Option A: Install the Prebuilt APK (Fastest)

1. Copy `dist/ErtigaOS-v1.0.0-android10.apk` onto a FAT32 USB flash drive (or send via Wi-Fi / Bluetooth).
2. Plug the USB drive into your TS7 head unit.
3. Open **File Manager** on the head unit → navigate to the USB drive → tap `ErtigaOS-v1.0.0-android10.apk`.
4. If prompted, allow **Install from unknown sources** for File Manager.
5. Tap **Install**, then **Open**.

### Optional: Set ERtiga OS as Default Car Launcher
1. Open **ERtiga OS** → **Settings** → **Startup** → **Set ERtiga OS as Default Home Launcher**.
2. Choose **ERtiga OS** → **Always**.
3. Pressing the head unit's physical/capacitive Home button will now return directly to ERtiga OS.

### Optional: Embed All 24 Real Ertiga Photos Offline (Recommended — ~18–24 MB APK)
Run on any laptop/PC with internet access (Python 3 + Android SDK):
```bash
cd ErtigaOS
python3 scripts/fetch_ertiga_photos.py
bash scripts/build_apk.sh
```
This downloads the verified Wikimedia Commons Maruti Suzuki Ertiga photos into `app/src/main/assets/ertiga_photos/` and produces an offline-ready signed APK in `dist/`.

## Option B: Open & Build in Android Studio

1. Open **Android Studio** (Hedgehog / Iguana / Jellyfish or newer).
2. Select **Open** → choose the `ErtigaOS/` folder.
3. Let Gradle sync (note: `android.useAndroidX=false`, only `kotlin-stdlib:1.9.22` is required).
4. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. Output APK appears in `app/build/outputs/apk/debug/app-debug.apk`.

## Optional: Enable Live Bluetooth / Spotify Track Titles
1. Inside ERtiga OS, go to **Music** → tap **Enable Live BT / Spotify Track Sync** (or **Settings → Music → Enable Now Playing Sync**).
2. Toggle **ERtiga OS Now Playing Sync** ON in Android Notification Access.
3. Play any song on Spotify, YouTube Music, or Bluetooth A2DP from your phone — ERtiga OS will display real title, artist, artwork, and play state.

## Optional: System Brightness Sync
1. Go to **Settings → Display → Allow System Brightness Write Access**.
2. Grant **Modify system settings**.
   - Without this permission, the brightness slider still works instantly inside ERtiga OS via window brightness.
