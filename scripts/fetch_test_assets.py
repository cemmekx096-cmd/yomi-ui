#!/usr/bin/env python3
"""
fetch_test_assets.py -- unduh aset uji (poster dan video pendek) untuk APK UI.

Membaca testassets/assets.json, mengunduh ke app/src/main/assets/testassets/,
memeriksa isi file (bukan halaman galat HTML) dan checksum (bila diisi), lalu menulis
index.json yang dibaca layar "Aset uji" di app.

Hanya memakai pustaka standar Python. Aman dijalankan berulang: file yang sudah ada dilewati.

Pemakaian:
    python scripts/fetch_test_assets.py              # unduh semua
    python scripts/fetch_test_assets.py --validate   # cek assets.json saja, tanpa internet
    python scripts/fetch_test_assets.py --strict     # gagal bila ADA aset yang tidak terunduh
    python scripts/fetch_test_assets.py --skip-videos  # video tidak diunduh/dibundel (semua jadi stream)

Kode keluar: 0 = beres (mungkin ada peringatan), 1 = ada kegagalan fatal, 2 = assets.json salah.
Kegagalan fatal: aset dengan "required": true gagal, atau checksum yang diisi tidak cocok.
"""

import argparse
import datetime
import hashlib
import json
import os
import pathlib
import re
import shutil
import sys
import time
import urllib.error
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
CONFIG_PATH = ROOT / "testassets" / "assets.json"
OUT_DIR = ROOT / "app" / "src" / "main" / "assets" / "testassets"
USER_AGENT = (
    "Mozilla/5.0 (Linux; Android 14; yomi-ui-asset-fetcher) "
    "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36"
)
ID_RE = re.compile(r"^[a-z0-9][a-z0-9_-]*$")
SHA_RE = re.compile(r"^[0-9a-f]{64}$")
SERIES_STATUS = ("ONGOING", "COMPLETED", "ON_HIATUS", "UNKNOWN")
CHUNK = 64 * 1024


class ConfigError(Exception):
    pass


class FetchError(Exception):
    pass


class ChecksumError(FetchError):
    pass


def log(message):
    print(message, flush=True)


def warn(message):
    message = message.replace("\n", " ")
    if os.environ.get("GITHUB_ACTIONS"):
        print("::warning title=Aset uji::" + message, flush=True)
    else:
        print("PERINGATAN: " + message, flush=True)


# --------------------------------------------------------------------------
# Membaca dan memeriksa assets.json
# --------------------------------------------------------------------------
def load_config(path):
    try:
        with open(path, encoding="utf-8") as handle:
            data = json.load(handle)
    except FileNotFoundError:
        raise ConfigError("- Berkas tidak ditemukan: %s" % path)
    except json.JSONDecodeError as error:
        raise ConfigError(
            "- Bukan JSON yang valid (baris %d, kolom %d): %s" % (error.lineno, error.colno, error.msg)
        )
    problems = validate(data)
    if problems:
        raise ConfigError("\n".join("- " + p for p in problems))
    return data


def _check_url_sha(item, where, problems):
    url = item.get("url")
    if not isinstance(url, str) or not url.strip():
        problems.append("%s: url kosong." % where)
    elif not url.startswith(("http://", "https://", "file://")):
        problems.append("%s: url harus diawali http://, https://, atau file://." % where)
    sha = item.get("sha256") or ""
    if not isinstance(sha, str) or (sha and not SHA_RE.match(sha.lower())):
        problems.append("%s: sha256 harus 64 karakter heksadesimal, atau dikosongkan." % where)


def validate(data):
    if not isinstance(data, dict):
        return ["Isi berkas harus berupa objek JSON dengan kunci posters, videos, series."]
    problems = []
    for key in ("posters", "videos", "series"):
        value = data.get(key)
        if not isinstance(value, list) or not value:
            problems.append("'%s' harus berupa daftar yang tidak kosong." % key)
    if problems:
        return problems

    poster_ids = set()
    for group in ("posters", "videos", "series"):
        ids = set()
        for number, item in enumerate(data[group], 1):
            where = "%s #%d" % (group, number)
            if not isinstance(item, dict):
                problems.append("%s: harus berupa objek." % where)
                continue
            item_id = item.get("id")
            if not isinstance(item_id, str) or not ID_RE.match(item_id):
                problems.append("%s: id harus huruf kecil, angka, - atau _ (contoh: remarried-empress)." % where)
                continue
            where = "%s '%s'" % (group, item_id)
            if item_id in ids:
                problems.append("%s: id dobel." % where)
            ids.add(item_id)
            if not item.get("title") and group != "videos":
                problems.append("%s: title kosong." % where)
            if group in ("posters", "videos"):
                _check_url_sha(item, where, problems)
            if group == "posters":
                poster_ids.add(item_id)
            if group == "videos":
                if item.get("kind", "mp4") not in ("mp4", "hls"):
                    problems.append("%s: kind harus 'mp4' atau 'hls'." % where)
                if item.get("mode", "bundle") not in ("bundle", "stream"):
                    problems.append("%s: mode harus 'bundle' atau 'stream'." % where)

    for item in data["series"]:
        if not isinstance(item, dict) or not isinstance(item.get("id"), str):
            continue
        where = "series '%s'" % item["id"]
        if item.get("posterId") not in poster_ids:
            problems.append("%s: posterId '%s' tidak ada di daftar posters." % (where, item.get("posterId")))
        episodes = item.get("episodes")
        if not isinstance(episodes, int) or episodes < 1:
            problems.append("%s: episodes harus bilangan bulat >= 1." % where)
            continue
        if item.get("status") not in SERIES_STATUS:
            problems.append("%s: status harus salah satu dari %s." % (where, ", ".join(SERIES_STATUS)))
        genres = item.get("genres", [])
        if not isinstance(genres, list) or not all(isinstance(g, str) for g in genres):
            problems.append("%s: genres harus daftar teks." % where)
        demo = item.get("demo") or {}
        for key in ("watched", "newEpisodes", "downloaded"):
            value = demo.get(key, 0)
            if not isinstance(value, int) or value < 0:
                problems.append("%s: demo.%s harus bilangan bulat >= 0." % (where, key))
            elif key in ("watched", "downloaded") and value > episodes:
                problems.append("%s: demo.%s (%d) melebihi jumlah episode (%d)." % (where, key, value, episodes))
    return problems


# --------------------------------------------------------------------------
# Pemeriksaan isi file
# --------------------------------------------------------------------------
def sniff_image(head):
    if head[:3] == b"\xff\xd8\xff":
        return ".jpg"
    if head[:8] == b"\x89PNG\r\n\x1a\n":
        return ".png"
    if head[:4] == b"RIFF" and head[8:12] == b"WEBP":
        return ".webp"
    if head[:4] == b"GIF8":
        return ".gif"
    return None


def sniff_video(head):
    if head[4:8] in (b"ftyp", b"moov", b"mdat", b"free", b"wide", b"skip"):
        return ".mp4"
    if head[:4] == b"\x1a\x45\xdf\xa3":
        return ".webm"
    return None


def read_head(path, size=16):
    with open(path, "rb") as handle:
        return handle.read(size)


def sha256_of(path):
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(CHUNK), b""):
            digest.update(chunk)
    return digest.hexdigest()


# --------------------------------------------------------------------------
# Unduh
# --------------------------------------------------------------------------
def fetch_once(url, dest, args):
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT, "Accept": "*/*"})
    limit = args.max_file_mb * 1024 * 1024
    digest = hashlib.sha256()
    total = 0
    with urllib.request.urlopen(request, timeout=args.timeout) as response, open(dest, "wb") as out:
        while True:
            chunk = response.read(CHUNK)
            if not chunk:
                break
            total += len(chunk)
            if total > limit:
                raise FetchError("ukuran melebihi batas %d MB" % args.max_file_mb)
            digest.update(chunk)
            out.write(chunk)
    if total == 0:
        raise FetchError("file kosong")
    return total, digest.hexdigest()


def fetch(url, dest, args):
    last = "tidak diketahui"
    for attempt in range(1, args.retries + 1):
        try:
            return fetch_once(url, dest, args)
        except urllib.error.HTTPError as error:
            if error.code not in (408, 425, 429, 500, 502, 503, 504):
                raise FetchError("server membalas HTTP %d" % error.code)
            last = "HTTP %d" % error.code
        except (urllib.error.URLError, TimeoutError, ConnectionError, OSError) as error:
            last = str(getattr(error, "reason", error))
        if attempt < args.retries:
            time.sleep(2 ** attempt)
    raise FetchError("gagal setelah %d percobaan (%s)" % (args.retries, last))


def existing_file(folder, item_id):
    if not folder.is_dir():
        return None
    for path in sorted(folder.glob(item_id + ".*")):
        if not path.name.endswith(".part"):
            return path
    return None


def acquire(item, folder, out_dir, sniff, what, args):
    """Mengembalikan dict: ok, file, sizeBytes, sha256, note, fatal."""
    item_id = item["id"]
    expected = (item.get("sha256") or "").lower()
    folder.mkdir(parents=True, exist_ok=True)

    reused = existing_file(folder, item_id)
    if reused is not None:
        digest = sha256_of(reused)
        if sniff(read_head(reused)) is not None and (not expected or digest == expected):
            return {
                "ok": True,
                "file": reused.relative_to(out_dir).as_posix(),
                "sizeBytes": reused.stat().st_size,
                "sha256": digest,
                "note": "sudah ada, dilewati",
                "fatal": False,
            }
        reused.unlink()

    tmp = folder / (item_id + ".part")
    try:
        size, digest = fetch(item["url"], tmp, args)
        ext = sniff(read_head(tmp))
        if ext is None:
            raise FetchError("isi file bukan %s yang valid (kemungkinan halaman galat atau HTML)" % what)
        if expected and digest != expected:
            raise ChecksumError("checksum tidak cocok (ada %s, diharapkan %s)" % (digest, expected))
        final = folder / (item_id + ext)
        tmp.replace(final)
        return {
            "ok": True,
            "file": final.relative_to(out_dir).as_posix(),
            "sizeBytes": size,
            "sha256": digest,
            "note": "diunduh",
            "fatal": False,
        }
    except ChecksumError as error:
        _cleanup(tmp)
        return {"ok": False, "file": None, "sizeBytes": 0, "sha256": "", "note": str(error), "fatal": True}
    except FetchError as error:
        _cleanup(tmp)
        return {
            "ok": False,
            "file": None,
            "sizeBytes": 0,
            "sha256": "",
            "note": str(error),
            "fatal": bool(item.get("required", False)),
        }


def _cleanup(path):
    try:
        path.unlink()
    except FileNotFoundError:
        pass


def human(size):
    if size < 1024:
        return "%d B" % size
    if size < 1024 * 1024:
        return "%.1f KB" % (size / 1024.0)
    return "%.1f MB" % (size / (1024.0 * 1024.0))


# --------------------------------------------------------------------------
# Utama
# --------------------------------------------------------------------------
def parse_args(argv):
    parser = argparse.ArgumentParser(description="Unduh aset uji untuk APK UI")
    parser.add_argument("--config", default=str(CONFIG_PATH))
    parser.add_argument("--out", default=str(OUT_DIR))
    parser.add_argument("--timeout", type=int, default=60, help="detik, bawaan 60")
    parser.add_argument("--retries", type=int, default=3)
    parser.add_argument("--max-file-mb", type=int, default=100)
    parser.add_argument("--warn-bundle-mb", type=int, default=50)
    parser.add_argument("--validate", action="store_true", help="hanya periksa assets.json")
    parser.add_argument("--strict", action="store_true", help="gagal bila ada aset yang tidak terunduh")
    parser.add_argument(
        "--skip-videos",
        action="store_true",
        help="jangan unduh video ke APK: semua video dicatat sebagai stream dan folder videos lama dihapus",
    )
    return parser.parse_args(argv)


def write_step_summary(lines):
    path = os.environ.get("GITHUB_STEP_SUMMARY")
    if not path:
        return
    with open(path, "a", encoding="utf-8") as handle:
        handle.write("\n".join(lines) + "\n")


def main(argv=None):
    args = parse_args(argv)
    try:
        data = load_config(args.config)
    except ConfigError as error:
        log("assets.json SALAH:\n%s" % error)
        write_step_summary(["## Aset uji: assets.json salah", "", str(error)])
        return 2

    if args.validate:
        log(
            "assets.json valid: %d poster, %d video, %d judul."
            % (len(data["posters"]), len(data["videos"]), len(data["series"]))
        )
        return 0

    out_dir = pathlib.Path(args.out)
    out_dir.mkdir(parents=True, exist_ok=True)
    rows = []
    fatal = []
    failed = []
    bundled_bytes = 0

    posters = []
    for item in data["posters"]:
        log("poster %-24s %s" % (item["id"], item["url"]))
        result = acquire(item, out_dir / "posters", out_dir, sniff_image, "gambar", args)
        status = "ok" if result["ok"] else "gagal"
        if result["ok"]:
            bundled_bytes += result["sizeBytes"]
        else:
            failed.append("poster %s: %s" % (item["id"], result["note"]))
            warn("poster %s: %s" % (item["id"], result["note"]))
            if result["fatal"]:
                fatal.append("poster %s: %s" % (item["id"], result["note"]))
        log("  -> %s (%s)" % (status, result["note"]))
        rows.append(("poster", item["id"], status, human(result["sizeBytes"]), result["note"], result["sha256"]))
        posters.append(
            {
                "id": item["id"],
                "title": item["title"],
                "url": item["url"],
                "file": result["file"],
                "sizeBytes": result["sizeBytes"],
                "sha256": result["sha256"],
                "status": status,
                "note": None if result["ok"] else result["note"],
            }
        )

    videos_dir = out_dir / "videos"
    if args.skip_videos and videos_dir.is_dir():
        shutil.rmtree(videos_dir)
        log("Folder videos lama dihapus (--skip-videos).")

    videos = []
    for item in data["videos"]:
        kind = item.get("kind") or ("hls" if item["url"].split("?")[0].endswith(".m3u8") else "mp4")
        mode = item.get("mode") or "bundle"
        label = item.get("label") or item["id"]
        log("video  %-24s [%s/%s] %s" % (item["id"], kind, mode, item["url"]))
        record = {
            "id": item["id"],
            "label": label,
            "kind": kind,
            "mode": mode,
            "url": item["url"],
            "file": None,
            "sizeBytes": 0,
            "sha256": "",
            "status": "stream",
            "note": None,
        }
        if kind == "hls" and mode == "bundle":
            mode = record["mode"] = "stream"
            record["note"] = "HLS tidak bisa dibundel, dijadikan stream"
        if args.skip_videos and mode == "bundle":
            mode = record["mode"] = "stream"
            record["note"] = "tidak dibundel (--skip-videos), dipakai di tahap player"
        if mode == "stream":
            log("  -> stream saja, tidak diunduh")
            rows.append(("video", item["id"], "stream", "-", record["note"] or "diputar lewat URL", ""))
        else:
            result = acquire(item, out_dir / "videos", out_dir, sniff_video, "video", args)
            record["status"] = "ok" if result["ok"] else "gagal"
            record["file"] = result["file"]
            record["sizeBytes"] = result["sizeBytes"]
            record["sha256"] = result["sha256"]
            record["note"] = None if result["ok"] else result["note"]
            if result["ok"]:
                bundled_bytes += result["sizeBytes"]
            else:
                failed.append("video %s: %s" % (item["id"], result["note"]))
                warn("video %s: %s" % (item["id"], result["note"]))
                if result["fatal"]:
                    fatal.append("video %s: %s" % (item["id"], result["note"]))
            log("  -> %s (%s)" % (record["status"], result["note"]))
            rows.append(
                ("video", item["id"], record["status"], human(result["sizeBytes"]), result["note"], result["sha256"])
            )
        videos.append(record)

    series = []
    for item in data["series"]:
        demo = item.get("demo") or {}
        series.append(
            {
                "id": item["id"],
                "title": item["title"],
                "posterId": item["posterId"],
                "description": item.get("description", ""),
                "genres": item.get("genres", []),
                "status": item.get("status", "UNKNOWN"),
                "languageTag": item.get("languageTag"),
                "languageLabel": item.get("languageLabel"),
                "episodes": item["episodes"],
                "demo": {
                    "favorite": bool(demo.get("favorite", False)),
                    "watched": int(demo.get("watched", 0)),
                    "newEpisodes": int(demo.get("newEpisodes", 0)),
                    "downloaded": int(demo.get("downloaded", 0)),
                },
            }
        )

    index = {
        "generatedAt": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%MZ"),
        "posters": posters,
        "videos": videos,
        "series": series,
    }
    (out_dir / "index.json").write_text(json.dumps(index, ensure_ascii=False, indent=2), encoding="utf-8")

    mb = bundled_bytes / (1024.0 * 1024.0)
    log("")
    log("Selesai: %d poster, %d video, %d judul uji." % (len(posters), len(videos), len(series)))
    log("Ukuran aset yang masuk APK: %.1f MB" % mb)
    if mb > args.warn_bundle_mb:
        warn("Aset di APK %.1f MB (batas saran %d MB). Ubah video besar ke mode 'stream'." % (mb, args.warn_bundle_mb))
    if failed:
        log("Aset gagal (%d):" % len(failed))
        for line in failed:
            log("  - " + line)

    summary = ["## Aset uji", "", "Ukuran di APK: **%.1f MB**" % mb, ""]
    summary.append("| Jenis | ID | Status | Ukuran | Catatan | sha256 |")
    summary.append("| --- | --- | --- | --- | --- | --- |")
    for kind, item_id, status, size, note, sha in rows:
        summary.append("| %s | `%s` | %s | %s | %s | `%s` |" % (kind, item_id, status, size, note or "", sha[:12]))
    write_step_summary(summary)

    if fatal:
        log("")
        log("GAGAL FATAL:")
        for line in fatal:
            log("  - " + line)
        return 1
    if args.strict and failed:
        log("Mode --strict: ada aset yang gagal, build dihentikan.")
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
