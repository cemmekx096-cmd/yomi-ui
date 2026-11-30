#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Mengunduh aset uji sesuai testassets/assets.json ke <modul>/src/main/assets/testassets/.

Format assets.json:
{
  "version": 1,
  "assets": [
    {"name": "sample.mp4", "url": "https://...", "sha256": "...", "dest": "videos"}
  ]
}
- name  : nama berkas hasil (tanpa folder)
- url   : link unduhan (disarankan GitHub Releases repo sendiri)
- sha256: checksum. Boleh kosong saat pertama kali, nilai yang benar akan dicetak di log.
- dest  : subfolder di dalam testassets (opsional)

Aturan: build gagal bila unduhan gagal atau checksum tidak cocok.
"""
import hashlib
import json
import os
import shutil
import sys
import time
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MODULE = os.environ.get("YOMI_MODULE", "app")
MANIFEST = ROOT / "testassets" / "assets.json"
CACHE = ROOT / ".testassets-cache"
OUT = ROOT / MODULE / "src" / "main" / "assets" / "testassets"
UA = "Mozilla/5.0 (compatible; yomi-ui-ci)"


def sha256_of(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def download(url: str, dest: Path, retries: int = 3) -> None:
    last = None
    for attempt in range(retries):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=60) as resp, open(dest, "wb") as out:
                shutil.copyfileobj(resp, out)
            return
        except Exception as exc:  # noqa: BLE001
            last = exc
            time.sleep(2 * (attempt + 1))
    raise RuntimeError(f"gagal mengunduh {url}: {last}")


def safe_part(value: str) -> bool:
    p = Path(value)
    return not p.is_absolute() and ".." not in p.parts


def main() -> int:
    if not MANIFEST.exists():
        print(f"[aset uji] {MANIFEST} tidak ada, dilewati.")
        return 0

    data = json.loads(MANIFEST.read_text(encoding="utf-8"))
    assets = data.get("assets", [])
    if not assets:
        print("[aset uji] daftar kosong, tidak ada yang diunduh.")
        return 0

    CACHE.mkdir(exist_ok=True)
    OUT.mkdir(parents=True, exist_ok=True)
    failed = 0

    for item in assets:
        name = (item.get("name") or "").strip()
        url = (item.get("url") or "").strip()
        expected = (item.get("sha256") or "").strip().lower()
        sub = (item.get("dest") or "").strip()

        if not name or not url:
            print(f"[aset uji] lewati entri tanpa name atau url: {item}")
            continue
        if Path(name).name != name or not safe_part(sub):
            print(f"[aset uji] GAGAL: name atau dest tidak aman: {item}")
            failed += 1
            continue

        cached = CACHE / name
        try:
            if not (cached.exists() and (not expected or sha256_of(cached) == expected)):
                print(f"[aset uji] mengunduh {name}")
                download(url, cached)
            actual = sha256_of(cached)
            if expected and actual != expected:
                print(f"[aset uji] GAGAL checksum {name}: diharapkan {expected}, didapat {actual}")
                cached.unlink(missing_ok=True)
                failed += 1
                continue
            if not expected:
                print(f"[aset uji] {name} sha256={actual} (isi ke assets.json agar diverifikasi)")
            target_dir = OUT / sub if sub else OUT
            target_dir.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(cached, target_dir / name)
            print(f"[aset uji] OK {name} -> {target_dir / name}")
        except Exception as exc:  # noqa: BLE001
            print(f"[aset uji] GAGAL {name}: {exc}")
            failed += 1

    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
