#!/usr/bin/env python3
"""
Downloads all 24 verified real CC-licensed / Public Domain Maruti Suzuki & Suzuki Ertiga
photographs from Wikimedia Commons into app/src/main/assets/ertiga_photos/.

After running this script on an internet-connected machine, rebuild the APK with:
    bash scripts/build_apk.sh
or Android Studio to get a fully offline APK (~18-24 MB) with real Ertiga photos embedded.
"""

import json
import os
import sys
import urllib.parse
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(ROOT, "app", "src", "main", "assets", "ertiga_photos")
os.makedirs(OUT_DIR, exist_ok=True)

PHOTOS = [
    ("g1_2012_gl_01", "2012 Suzuki Ertiga GL 1.4 ZE81S (20200321) 01.jpg", "CC BY-SA 4.0"),
    ("g1_2013_front", "2013 Suzuki Ertiga GL (front), Candikuning.jpg", "CC BY-SA 4.0"),
    ("g1_2013_side", "2013 Suzuki Ertiga GL (side), Candikuning.jpg", "CC BY-SA 4.0"),
    ("g1_2013_rear", "2013 Suzuki Ertiga GL (rear), Candikuning.jpg", "CC BY-SA 4.0"),
    ("g1_2015_front_beach", "2015 Suzuki Ertiga GX (front), Pandawa Beach.jpg", "CC BY-SA 4.0"),
    ("g1_2015_rear_beach", "2015 Suzuki Ertiga GX (rear), Pandawa Beach.jpg", "CC BY-SA 4.0"),
    ("g1fl_2016_gl_01", "2016 Suzuki Ertiga GL 1.4 ZE81S (20191020) 01.jpg", "CC BY-SA 4.0"),
    ("g1fl_2016_dreza", "2016 Suzuki Ertiga Dreza GS 1.4 ZE81S (20200225).jpg", "CC BY-SA 4.0"),
    ("g1fl_2017_zdi_01", "2017 Suzuki Ertiga Diesel Hybrid ZDi 1.3 ZEK1S (20211001) 01.jpg", "CC BY-SA 4.0"),
    ("g1fl_2017_zdi_02", "2017 Suzuki Ertiga Diesel Hybrid ZDi 1.3 ZEK1S (20211001) 02.jpg", "CC BY-SA 4.0"),
    ("g1fl_mpv_front", "Suzuki Ertiga, MPV front view.jpg", "CC BY-SA 4.0"),
    ("g1fl_mpv_rear", "Suzuki Ertiga, MPV rear view.jpg", "CC BY-SA 4.0"),
    ("g2_2018_grey_fl", "2018 Suzuki Ertiga 1.5 GL in Graphite Gray Pearl Metallic, front left.jpg", "CC BY-SA 4.0"),
    ("g2_2018_rear_batu", "2018 Suzuki Ertiga GX (rear), Batu City.jpg", "CC BY-SA 4.0"),
    ("g2_2019_gl_front", "2019 Suzuki Ertiga GL (front), Central Surabaya (cropped).jpg", "CC BY-SA 4.0"),
    ("g2_2020_interior", "2020 Suzuki Ertiga 1.5 Auto with Kenstyle bodykit interior view in Brunei.jpg", "CC BY-SA 4.0"),
    ("g2_2020_rear", "2020 Suzuki Ertiga 1.5 Auto with Kenstyle bodykit rear view in Brunei.jpg", "CC BY-SA 4.0"),
    ("g2_2021_glx", "Suzuki Ertiga 1.5 GLX 2021.jpg", "CC BY-SA 4.0"),
    ("g2_2021_interior", "2021 Suzuki Ertiga 1.5 manual white interior view in Brunei.jpg", "CC BY-SA 4.0"),
    ("g2fl_2022_maruti_lxi", "2022 Maruti Suzuki Ertiga LXi.jpg", "Public Domain"),
    ("g2fl_2022_gl", "Suzuki Ertiga 1.5 GL 2022.jpg", "CC BY-SA 2.0"),
    ("g2fl_2023_hybrid_front", "2023 Suzuki Ertiga Hybrid GX (front), South Surabaya (cropped).jpg", "CC BY-SA 4.0"),
    ("g2fl_2024_glx_right", "2024 Suzuki Ertiga 1.5 GLX Hybrid in Brave Khaki Pearl, front right.jpg", "CC BY-SA 4.0"),
    ("g2fl_2025_vxi_cng", "2025 Maruti Suzuki Ertiga VXi S-CNG.png", "CC BY 4.0"),
]

UA = "ErtigaOS-PhotoPack/1.0 (https://commons.wikimedia.org)"
WIDTH = int(os.environ.get("ERTIGA_PHOTO_WIDTH", "1600"))


def main():
    credits = []
    ok = 0
    for pid, filename, lic in PHOTOS:
        encoded = urllib.parse.quote(filename.replace(" ", "_"), safe="(),")
        url = f"https://commons.wikimedia.org/wiki/Special:FilePath/{encoded}?width={WIDTH}"
        out_path = os.path.join(OUT_DIR, f"{pid}.jpg")
        print(f"Fetching {pid} ({filename})...")
        try:
            req = urllib.request.Request(url, headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=30) as resp:
                data = resp.read()
            if len(data) < 5000:
                print(f"  WARN: tiny response ({len(data)} bytes), skipping")
                continue
            with open(out_path, "wb") as f:
                f.write(data)
            credits.append({"id": pid, "file": filename, "license": lic, "bytes": len(data)})
            ok += 1
            print(f"  OK ({len(data)//1024} KB)")
        except Exception as exc:
            print(f"  FAIL: {exc}")

    with open(os.path.join(OUT_DIR, "CREDITS.json"), "w", encoding="utf-8") as f:
        json.dump(credits, f, indent=2)

    total_mb = sum(c["bytes"] for c in credits) / (1024 * 1024)
    print(f"\nDownloaded {ok}/{len(PHOTOS)} real Ertiga photographs ({total_mb:.1f} MB).")
    print("Now run: bash scripts/build_apk.sh")
    sys.exit(0 if ok > 0 else 1)


if __name__ == "__main__":
    main()
