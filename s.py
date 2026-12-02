#!/usr/bin/env python3
"""
scaffold_yomi_ui_t1.py  --  Tahap T1 proyek yomi-ui (aset uji)

Dijalankan SETELAH T0 lolos, dari folder repo yomi-ui:
    python scaffold_yomi_ui_t1.py
    python scaffold_yomi_ui_t1.py --dry-run     # hanya tampilkan rencana
    python scaffold_yomi_ui_t1.py --out ../yomi-ui

Aturan penulisan:
  - testassets/assets.json  : DILEWATI bila sudah ada (itu berkas milikmu, tempat mengisi link).
                              Pakai --force-assets untuk menimpanya.
  - semua berkas lain       : selalu ditulis ulang (kode hasil generate, termasuk berkas T0
                              yang berubah: build.gradle.kts, UiActivity, BuildInfoScreen,
                              strings.xml, dan workflow).
"""

import argparse
import os
import pathlib
import sys

STAGE = "T1"
FILES = {}
KEEP_IF_EXISTS = {"testassets/assets.json"}
EXECUTABLE = {"scripts/fetch_test_assets.py"}


def add(path, content):
    FILES[path] = content.lstrip("\n")


# --------------------------------------------------------------------------
# DATA: testassets/assets.json  (berkas milikmu: isi link di sini)
# --------------------------------------------------------------------------
add("testassets/assets.json", r'''
{
  "_petunjuk": [
    "Berkas ini diisi pemilik proyek. Skrip scripts/fetch_test_assets.py membacanya.",
    "posters: id (huruf kecil, angka, - atau _), title, url, sha256 (opsional, kosongkan bila belum tahu), required (bawaan false).",
    "videos: mode 'bundle' = diunduh dan dimasukkan ke APK; mode 'stream' = tidak diunduh, hanya dicatat (diputar lewat URL di tahap player).",
    "videos: kind 'mp4' atau 'hls'. HLS (.m3u8) otomatis jadi 'stream' karena tidak bisa dijadikan satu berkas.",
    "required true = build GAGAL bila aset ini tidak bisa diunduh. required false = hanya peringatan.",
    "series: judul uji untuk grid dan halaman anime. Episode n memakai video ke ((n-1) mod jumlah video), jadi episode 1-7 = video 1-7, lalu berulang.",
    "series.demo: keadaan palsu untuk menguji lencana poster (disukai, ditonton, episode baru, terunduh)."
  ],

  "posters": [
    {
      "id": "remarried-empress",
      "title": "The Remarried Empress",
      "url": "https://media.themoviedb.org/t/p/w1000_and_h563_face/sDz8O6EoKYbO3XvVKFl3x28Sqxc.jpg",
      "sha256": "",
      "required": false
    },
    {
      "id": "perfect-crown",
      "title": "Perfect Crown",
      "url": "https://media.themoviedb.org/t/p/w1000_and_h563_face/l5F7zrjACILbCwYAozRs74q3W18.jpg",
      "sha256": "",
      "required": false
    },
    {
      "id": "true-beauty",
      "title": "True Beauty",
      "url": "https://media.themoviedb.org/t/p/w1000_and_h563_face/leayUtGLqhM82PmiquVubdS4ImL.jpg",
      "sha256": "",
      "required": false
    },
    {
      "id": "shrouding-the-heavens",
      "title": "Shrouding The Heavens",
      "url": "https://wsrv.nl/?url=vcover-hz-pic.wetvinfo.com/vcover_hz_pic/0/trgza49c2hkavdx1711519375627/0?imageMogr2/thumbnail/NaNx",
      "sha256": "",
      "required": false
    },
    {
      "id": "love-runner",
      "title": "Love Runner",
      "url": "https://media.themoviedb.org/t/p/w1000_and_h563_face/wxSKrIneOu2pQBnKxgZrve9yiIU.jpg",
      "sha256": "",
      "required": false
    },
    {
      "id": "hidden-love",
      "title": "Hidden Love",
      "url": "https://media.themoviedb.org/t/p/w1000_and_h563_face/rtmtyqzaS0uJvVY5MNjhWImqhsh.jpg",
      "sha256": "",
      "required": false
    }
  ],

  "videos": [
    {
      "id": "bbb-360-10s-30mb",
      "label": "Big Buck Bunny 360p 10s (30 MB)",
      "kind": "mp4",
      "mode": "stream",
      "url": "https://test-videos.co.uk/vids/bigbuckbunny/mp4/h264/360/Big_Buck_Bunny_360_10s_30MB.mp4",
      "sha256": "",
      "required": false
    },
    {
      "id": "w3schools-bbb",
      "label": "W3Schools Big Buck Bunny",
      "kind": "mp4",
      "mode": "bundle",
      "url": "https://www.w3schools.com/html/mov_bbb.mp4",
      "sha256": "",
      "required": false
    },
    {
      "id": "apple-bipbop-hls",
      "label": "Apple BipBop (HLS multi-kualitas)",
      "kind": "hls",
      "mode": "stream",
      "url": "https://devstreaming-cdn.apple.com/videos/streaming/examples/bipbop_4x3/bipbop_4x3_variant.m3u8",
      "sha256": "",
      "required": false
    },
    {
      "id": "bbb-360-10s-1mb",
      "label": "Big Buck Bunny 360p 10s (1 MB)",
      "kind": "mp4",
      "mode": "bundle",
      "url": "https://test-videos.co.uk/vids/bigbuckbunny/mp4/h264/360/Big_Buck_Bunny_360_10s_1MB.mp4",
      "sha256": "",
      "required": false
    },
    {
      "id": "samplefiles-sample",
      "label": "Samplefiles sample.mp4",
      "kind": "mp4",
      "mode": "bundle",
      "url": "https://www.samplefiles.online/files/sample.mp4",
      "sha256": "",
      "required": false
    },
    {
      "id": "vjs-oceans",
      "label": "Video.js oceans.mp4",
      "kind": "mp4",
      "mode": "bundle",
      "url": "http://vjs.zencdn.net/v/oceans.mp4",
      "sha256": "",
      "required": false
    },
    {
      "id": "w3c-sintel-trailer",
      "label": "Sintel trailer (W3C)",
      "kind": "mp4",
      "mode": "bundle",
      "url": "https://media.w3.org/2010/05/sintel/trailer.mp4",
      "sha256": "",
      "required": false
    }
  ],

  "series": [
    {
      "id": "remarried-empress",
      "title": "The Remarried Empress",
      "posterId": "remarried-empress",
      "description": "Seorang permaisuri yang tersisih dari istana diam-diam menyusun rencana untuk merebut kembali kehormatannya. Intrik kerajaan, kontrak rahasia, dan seorang pangeran yang sulit ditebak membuat setiap episode penuh kejutan. (Sinopsis palsu untuk uji tampilan.)",
      "genres": ["Drama", "Romantis", "Fantasi", "Intrik Istana"],
      "status": "ONGOING",
      "languageTag": "ko",
      "languageLabel": "Korea",
      "episodes": 12,
      "demo": { "favorite": true, "watched": 5, "newEpisodes": 2, "downloaded": 3 }
    },
    {
      "id": "perfect-crown",
      "title": "Perfect Crown",
      "posterId": "perfect-crown",
      "description": "Dua orang dari dunia yang berbeda dipertemukan oleh pernikahan yang diatur demi tahta. Di balik gaun megah dan upacara resmi, keduanya belajar bahwa mahkota paling sempurna pun ada harganya. (Sinopsis palsu untuk uji tampilan.)",
      "genres": ["Drama", "Romantis", "Kerajaan"],
      "status": "COMPLETED",
      "languageTag": "ko",
      "languageLabel": "Korea",
      "episodes": 16,
      "demo": { "favorite": true, "watched": 16, "newEpisodes": 0, "downloaded": 4 }
    },
    {
      "id": "true-beauty",
      "title": "True Beauty",
      "posterId": "true-beauty",
      "description": "Seorang siswi yang selalu menyembunyikan wajah aslinya pindah ke sekolah baru dan terjebak di antara dua teman sekelas yang sifatnya bertolak belakang. Komedi canggung, salah paham, dan rahasia yang hampir terbongkar. (Sinopsis palsu untuk uji tampilan.)",
      "genres": ["Romantis", "Komedi", "Sekolah"],
      "status": "COMPLETED",
      "languageTag": "ko",
      "languageLabel": "Korea",
      "episodes": 7,
      "demo": { "favorite": false, "watched": 0, "newEpisodes": 0, "downloaded": 2 }
    },
    {
      "id": "shrouding-the-heavens",
      "title": "Shrouding The Heavens",
      "posterId": "shrouding-the-heavens",
      "description": "Seorang pemuda dari desa terpencil menemukan peninggalan kuno yang mengubah takdirnya. Perjalanannya melintasi sekte, kerajaan, dan medan perang menuntutnya tumbuh jauh lebih kuat dari yang pernah ia bayangkan. (Sinopsis palsu untuk uji tampilan.)",
      "genres": ["Aksi", "Fantasi", "Petualangan", "Seni Bela Diri"],
      "status": "ONGOING",
      "languageTag": "zh",
      "languageLabel": "Mandarin",
      "episodes": 24,
      "demo": { "favorite": true, "watched": 12, "newEpisodes": 4, "downloaded": 0 }
    },
    {
      "id": "love-runner",
      "title": "Love Runner",
      "posterId": "love-runner",
      "description": "Seorang pelari muda yang cedera berjuang kembali ke lintasan sambil menjaga rahasia yang bisa mengubah hubungannya dengan sang pelatih. Setiap lomba menjadi ujian bagi tubuh dan hatinya. (Sinopsis palsu untuk uji tampilan.)",
      "genres": ["Romantis", "Olahraga", "Drama"],
      "status": "ON_HIATUS",
      "languageTag": "zh",
      "languageLabel": "Mandarin",
      "episodes": 10,
      "demo": { "favorite": false, "watched": 3, "newEpisodes": 0, "downloaded": 0 }
    },
    {
      "id": "hidden-love",
      "title": "Hidden Love",
      "posterId": "hidden-love",
      "description": "Dua sahabat masa sekolah bertemu lagi bertahun-tahun kemudian, masing-masing menyimpan perasaan yang tak pernah terucap. Kenangan lama dan kesempatan kedua perlahan menggeser jarak di antara mereka. (Sinopsis palsu untuk uji tampilan.)",
      "genres": ["Romantis", "Drama", "Sekolah"],
      "status": "COMPLETED",
      "languageTag": "zh",
      "languageLabel": "Mandarin",
      "episodes": 20,
      "demo": { "favorite": true, "watched": 7, "newEpisodes": 1, "downloaded": 5 }
    }
  ]
}
''')

# --------------------------------------------------------------------------
# SKRIP UNDUH
# --------------------------------------------------------------------------
add("scripts/fetch_test_assets.py", r'''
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
''')

# --------------------------------------------------------------------------
# GRADLE (diperbarui: STAGE T1, Coil, coroutines)
# --------------------------------------------------------------------------
add("app/build.gradle.kts", r'''
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Diisi workflow lewat -P. Tanpa -P, dipakai nilai bawaan untuk build lokal.
// Akhiran ".ui" membuat APK ini terpasang berdampingan dengan APK Yomi (id.yomi.app).
val appIdSuffix = providers.gradleProperty("appIdSuffix").orElse(".ui").get()
val gitSha = providers.gradleProperty("gitSha").orElse("lokal").get()
val buildTime = providers.gradleProperty("buildTime").orElse("lokal").get()

android {
    namespace = "id.yomi.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "id.yomi.app$appIdSuffix"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0"

        buildConfigField("String", "STAGE", "\"T1\"")
        buildConfigField("String", "GIT_SHA", "\"$gitSha\"")
        buildConfigField("String", "BUILD_TIME", "\"$buildTime\"")
    }

    // Keystore debug tetap (dari secret DEBUG_KEYSTORE_B64) agar APK baru bisa menimpa APK lama.
    // Bila berkasnya tidak ada, Gradle memakai keystore debug bawaan.
    val fixedKeystore = file("debug.keystore")
    signingConfigs {
        if (fixedKeystore.exists()) {
            create("fixedDebug") {
                storeFile = fixedKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        debug {
            if (fixedKeystore.exists()) {
                signingConfig = signingConfigs.getByName("fixedDebug")
            }
        }
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // Versi yang sama dengan yomi-download. UI tidak memakai Room, OkHttp, atau KSP.
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // T1: memuat poster dari assets lewat file:///android_asset/...
    implementation("io.coil-kt:coil-compose:2.7.0")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
''')

# --------------------------------------------------------------------------
# STRING
# --------------------------------------------------------------------------
add("app/src/main/res/values/strings.xml", r'''
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Yomi UI</string>

    <!-- Layar info build -->
    <string name="build_info_title">Info build</string>
    <string name="build_info_stage">Tahap</string>
    <string name="build_info_version">Versi</string>
    <string name="build_info_app_id">ID aplikasi</string>
    <string name="build_info_commit">Commit</string>
    <string name="build_info_time">Waktu build</string>
    <string name="build_info_local_build">build lokal</string>
    <string name="build_info_hint">Kalau layar ini muncul, jalur build sudah beres. Pastikan angka commit sama dengan yang di GitHub, lalu lanjut ke tahap berikutnya.</string>

    <!-- Layar aset uji (T1) -->
    <string name="assets_open">Buka aset uji</string>
    <string name="assets_title">Aset uji</string>
    <string name="assets_back">Kembali</string>
    <string name="assets_loading">Memuat indeks aset…</string>
    <string name="assets_not_downloaded">Aset uji belum diunduh. Isi testassets/assets.json, lalu jalankan scripts/fetch_test_assets.py (workflow GitHub melakukannya otomatis).</string>
    <string name="assets_unreadable">Indeks aset tidak bisa dibaca: %1$s</string>
    <string name="assets_summary_title">Ringkasan</string>
    <string name="assets_summary_posters">Poster: %1$d dari %2$d berhasil</string>
    <string name="assets_summary_videos">Video: %1$d di APK, %2$d stream, %3$d gagal</string>
    <string name="assets_summary_size">Ukuran aset di dalam APK: %1$s</string>
    <string name="assets_summary_episodes">Total episode uji: %1$d</string>
    <string name="assets_summary_generated">Indeks dibuat: %1$s</string>
    <string name="assets_series_title">Judul uji</string>
    <string name="assets_videos_title">Video</string>
    <string name="assets_posters_title">Poster</string>
    <string name="assets_series_meta">%1$d episode · %2$s · %3$s</string>
    <string name="assets_series_demo">%1$d ditonton · %2$d baru · %3$d terunduh</string>
    <string name="assets_favorite">Disukai</string>
    <string name="assets_kind_mp4">MP4</string>
    <string name="assets_kind_hls">HLS</string>
    <string name="assets_status_ok">OK</string>
    <string name="assets_status_failed">Gagal</string>
    <string name="assets_status_stream">Stream saja</string>
    <string name="assets_video_meta">%1$s · %2$s · %3$s</string>
    <string name="assets_poster_meta">%1$s · %2$s</string>
</resources>
''')

# --------------------------------------------------------------------------
# KOTLIN: model murni, loader, layar
# --------------------------------------------------------------------------
add("app/src/main/java/id/yomi/app/ui/debug/testassets/TestAssetsModels.kt", r'''
package id.yomi.app.ui.debug.testassets

import java.util.Locale

/** Status satu aset menurut index.json yang ditulis scripts/fetch_test_assets.py. */
enum class AssetStatus {
    OK,
    FAILED,
    STREAM_ONLY;

    companion object {
        fun fromIndex(value: String?): AssetStatus = when (value) {
            "ok" -> OK
            "stream" -> STREAM_ONLY
            else -> FAILED
        }
    }
}

enum class TestVideoKind {
    MP4,
    HLS;

    companion object {
        fun fromIndex(value: String?): TestVideoKind =
            if (value.equals("hls", ignoreCase = true)) HLS else MP4
    }
}

data class TestPoster(
    val id: String,
    val title: String,
    /** Path relatif terhadap folder testassets, null bila gagal diunduh. */
    val assetPath: String?,
    val sizeBytes: Long,
    val status: AssetStatus,
    val note: String? = null,
)

data class TestVideo(
    val id: String,
    val label: String,
    val kind: TestVideoKind,
    val url: String,
    /** Path relatif terhadap folder testassets. Null untuk stream atau yang gagal. */
    val assetPath: String?,
    val sizeBytes: Long,
    val status: AssetStatus,
    val note: String? = null,
) {
    /** True bila berkasnya ikut di dalam APK dan bisa diputar sebagai file lokal. */
    val isBundled: Boolean
        get() = status == AssetStatus.OK && assetPath != null
}

/** Judul palsu untuk menguji tampilan. Status memakai nama yang sama dengan SeriesStatus di kontrak. */
data class TestSeries(
    val id: String,
    val title: String,
    val posterId: String,
    val description: String,
    val genres: List<String>,
    val status: String,
    val languageTag: String?,
    val languageLabel: String?,
    val episodeCount: Int,
    val isFavorite: Boolean,
    val watchedEpisodes: Int,
    val newEpisodeCount: Int,
    val downloadedEpisodes: Int,
)

data class TestAssetIndex(
    val generatedAt: String,
    val posters: List<TestPoster>,
    val videos: List<TestVideo>,
    val series: List<TestSeries>,
) {
    val postersOk: Int
        get() = posters.count { it.status == AssetStatus.OK }

    val videosBundled: Int
        get() = videos.count { it.isBundled }

    val videosStream: Int
        get() = videos.count { it.status == AssetStatus.STREAM_ONLY }

    val videosFailed: Int
        get() = videos.count { it.status == AssetStatus.FAILED }

    /** Total byte aset yang benar-benar ikut di dalam APK. */
    val bundledBytes: Long
        get() = posters.filter { it.status == AssetStatus.OK }.sumOf { it.sizeBytes } +
            videos.filter { it.isBundled }.sumOf { it.sizeBytes }

    val totalEpisodes: Int
        get() = series.sumOf { it.episodeCount }

    fun posterOf(series: TestSeries): TestPoster? = posters.firstOrNull { it.id == series.posterId }

    /** Video untuk episode ke-[episodeNumber] (mulai dari 1). Null bila tidak ada video. */
    fun videoForEpisode(episodeNumber: Int): TestVideo? {
        val position = episodeVideoIndex(episodeNumber, videos.size)
        return if (position < 0) null else videos[position]
    }
}

/**
 * Aturan pemetaan episode ke video: episode 1 memakai video pertama, episode 2 video kedua, dan
 * seterusnya, lalu berulang dari awal. Mengembalikan -1 bila masukan tidak valid.
 */
fun episodeVideoIndex(episodeNumber: Int, videoCount: Int): Int =
    if (episodeNumber < 1 || videoCount < 1) -1 else (episodeNumber - 1) % videoCount

/** Format ukuran untuk tampilan debug, contoh "1.5 KB". Memakai Locale.US agar hasil tetap sama. */
fun formatBytes(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0)
    if (safe < 1024) return "$safe B"
    val kb = safe / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

sealed interface TestAssetsError {
    /** index.json belum ada: aset belum diunduh. */
    data object NotDownloaded : TestAssetsError

    data class Unreadable(val detail: String) : TestAssetsError
}

data class TestAssetsUiState(
    val index: TestAssetIndex? = null,
    val isLoading: Boolean = false,
    val error: TestAssetsError? = null,
)

interface TestAssetsActions {
    fun onBack()
}
''')

add("app/src/main/java/id/yomi/app/ui/debug/testassets/TestAssetsLoader.kt", r'''
package id.yomi.app.ui.debug.testassets

import android.content.Context
import java.io.FileNotFoundException
import java.io.IOException
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Membaca testassets/index.json dari assets APK. Khusus APK UI (data uji), bukan bagian kontrak.
 * Pakai org.json bawaan Android, jadi tidak ada dependensi tambahan.
 */
object TestAssetsLoader {
    const val ROOT = "testassets"
    const val INDEX_PATH = "$ROOT/index.json"

    /** Dipanggil di thread latar (Dispatchers.IO). */
    fun load(context: Context): TestAssetsUiState {
        val text = try {
            context.assets.open(INDEX_PATH).bufferedReader().use { it.readText() }
        } catch (e: FileNotFoundException) {
            return TestAssetsUiState(error = TestAssetsError.NotDownloaded)
        } catch (e: IOException) {
            return TestAssetsUiState(error = TestAssetsError.Unreadable(e.message ?: e.javaClass.simpleName))
        }
        return try {
            TestAssetsUiState(index = parse(text))
        } catch (e: JSONException) {
            TestAssetsUiState(error = TestAssetsError.Unreadable(e.message ?: "JSON tidak valid"))
        }
    }

    internal fun parse(text: String): TestAssetIndex {
        val root = JSONObject(text)
        return TestAssetIndex(
            generatedAt = root.optString("generatedAt", ""),
            posters = root.getJSONArray("posters").objects().map { it.toPoster() },
            videos = root.getJSONArray("videos").objects().map { it.toVideo() },
            series = root.getJSONArray("series").objects().map { it.toSeries() },
        )
    }

    private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

    private fun JSONArray.strings(): List<String> = List(length()) { getString(it) }

    private fun JSONObject.textOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    private fun JSONObject.toPoster() = TestPoster(
        id = getString("id"),
        title = optString("title", ""),
        assetPath = textOrNull("file"),
        sizeBytes = optLong("sizeBytes", 0L),
        status = AssetStatus.fromIndex(textOrNull("status")),
        note = textOrNull("note"),
    )

    private fun JSONObject.toVideo() = TestVideo(
        id = getString("id"),
        label = optString("label", ""),
        kind = TestVideoKind.fromIndex(textOrNull("kind")),
        url = optString("url", ""),
        assetPath = textOrNull("file"),
        sizeBytes = optLong("sizeBytes", 0L),
        status = AssetStatus.fromIndex(textOrNull("status")),
        note = textOrNull("note"),
    )

    private fun JSONObject.toSeries(): TestSeries {
        val demo = optJSONObject("demo")
        return TestSeries(
            id = getString("id"),
            title = optString("title", ""),
            posterId = optString("posterId", ""),
            description = optString("description", ""),
            genres = optJSONArray("genres")?.strings() ?: emptyList(),
            status = optString("status", "UNKNOWN"),
            languageTag = textOrNull("languageTag"),
            languageLabel = textOrNull("languageLabel"),
            episodeCount = optInt("episodes", 0),
            isFavorite = demo?.optBoolean("favorite", false) ?: false,
            watchedEpisodes = demo?.optInt("watched", 0) ?: 0,
            newEpisodeCount = demo?.optInt("newEpisodes", 0) ?: 0,
            downloadedEpisodes = demo?.optInt("downloaded", 0) ?: 0,
        )
    }
}
''')

add("app/src/main/java/id/yomi/app/ui/debug/testassets/TestAssetsScreen.kt", r'''
package id.yomi.app.ui.debug.testassets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import id.yomi.app.R

/** Layar debug: menampilkan hasil unduhan aset uji dan judul palsu. Stateless. */
@Composable
fun TestAssetsScreen(
    state: TestAssetsUiState,
    actions: TestAssetsActions,
    modifier: Modifier = Modifier,
) {
    val index = state.index
    val error = state.error
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = actions::onBack) {
                    Text(stringResource(R.string.assets_back))
                }
                Text(
                    text = stringResource(R.string.assets_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            when {
                state.isLoading -> Message(stringResource(R.string.assets_loading))
                error != null -> Message(errorText(error))
                index != null -> AssetsContent(index)
            }
        }
    }
}

@Composable
private fun errorText(error: TestAssetsError): String = when (error) {
    TestAssetsError.NotDownloaded -> stringResource(R.string.assets_not_downloaded)
    is TestAssetsError.Unreadable -> stringResource(R.string.assets_unreadable, error.detail)
}

@Composable
private fun Message(text: String) {
    Box(modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun AssetsContent(index: TestAssetIndex) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SummaryCard(index) }

        item { SectionTitle(stringResource(R.string.assets_series_title)) }
        items(index.series, key = { it.id }) { series ->
            SeriesRow(series = series, poster = index.posterOf(series))
        }

        item { SectionTitle(stringResource(R.string.assets_videos_title)) }
        items(index.videos, key = { it.id }) { video -> VideoRow(video) }

        item { SectionTitle(stringResource(R.string.assets_posters_title)) }
        items(index.posters, key = { it.id }) { poster -> PosterRow(poster) }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun SummaryCard(index: TestAssetIndex) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.assets_summary_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(stringResource(R.string.assets_summary_posters, index.postersOk, index.posters.size))
            Text(
                stringResource(
                    R.string.assets_summary_videos,
                    index.videosBundled,
                    index.videosStream,
                    index.videosFailed,
                ),
            )
            Text(stringResource(R.string.assets_summary_size, formatBytes(index.bundledBytes)))
            Text(stringResource(R.string.assets_summary_episodes, index.totalEpisodes))
            Text(
                text = stringResource(R.string.assets_summary_generated, index.generatedAt),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun SeriesRow(series: TestSeries, poster: TestPoster?) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PosterThumb(poster = poster, description = series.title)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = series.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = series.genres.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    R.string.assets_series_meta,
                    series.episodeCount,
                    series.status,
                    series.languageLabel ?: "-",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val favorite = if (series.isFavorite) stringResource(R.string.assets_favorite) else null
            val demo = stringResource(
                R.string.assets_series_demo,
                series.watchedEpisodes,
                series.newEpisodeCount,
                series.downloadedEpisodes,
            )
            Text(
                text = listOfNotNull(favorite, demo).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PosterThumb(poster: TestPoster?, description: String?) {
    val boxModifier = Modifier
        .size(width = 72.dp, height = 108.dp)
        .clip(RoundedCornerShape(8.dp))
    if (poster != null && poster.assetPath != null && poster.status == AssetStatus.OK) {
        AsyncImage(
            model = "file:///android_asset/${TestAssetsLoader.ROOT}/${poster.assetPath}",
            contentDescription = description,
            contentScale = ContentScale.Crop,
            modifier = boxModifier,
        )
    } else {
        Box(
            modifier = boxModifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "?", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun statusLabel(status: AssetStatus): String = when (status) {
    AssetStatus.OK -> stringResource(R.string.assets_status_ok)
    AssetStatus.FAILED -> stringResource(R.string.assets_status_failed)
    AssetStatus.STREAM_ONLY -> stringResource(R.string.assets_status_stream)
}

private fun sizeLabel(bytes: Long): String = if (bytes <= 0) "-" else formatBytes(bytes)

@Composable
private fun VideoRow(video: TestVideo) {
    val kind = when (video.kind) {
        TestVideoKind.MP4 -> stringResource(R.string.assets_kind_mp4)
        TestVideoKind.HLS -> stringResource(R.string.assets_kind_hls)
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = video.label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(
                R.string.assets_video_meta,
                kind,
                statusLabel(video.status),
                sizeLabel(video.sizeBytes),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (video.note != null) {
            Text(
                text = video.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun PosterRow(poster: TestPoster) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = poster.title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(
                R.string.assets_poster_meta,
                statusLabel(poster.status),
                sizeLabel(poster.sizeBytes),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (poster.note != null) {
            Text(
                text = poster.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

// ---- Preview ----

private val previewIndex = TestAssetIndex(
    generatedAt = "2026-12-02T10:30Z",
    posters = listOf(
        TestPoster("remarried-empress", "The Remarried Empress", "posters/remarried-empress.jpg", 180_000, AssetStatus.OK),
        TestPoster(
            "shrouding-the-heavens",
            "Shrouding The Heavens",
            null,
            0,
            AssetStatus.FAILED,
            "server membalas HTTP 400",
        ),
    ),
    videos = listOf(
        TestVideo("bbb-30mb", "Big Buck Bunny 360p (30 MB)", TestVideoKind.MP4, "https://example.com/a.mp4", null, 0, AssetStatus.STREAM_ONLY),
        TestVideo("w3schools-bbb", "W3Schools Big Buck Bunny", TestVideoKind.MP4, "https://example.com/b.mp4", "videos/w3schools-bbb.mp4", 788_000, AssetStatus.OK),
        TestVideo("apple-hls", "Apple BipBop (HLS)", TestVideoKind.HLS, "https://example.com/c.m3u8", null, 0, AssetStatus.STREAM_ONLY),
    ),
    series = listOf(
        TestSeries(
            id = "remarried-empress",
            title = "The Remarried Empress",
            posterId = "remarried-empress",
            description = "Sinopsis palsu.",
            genres = listOf("Drama", "Romantis", "Fantasi"),
            status = "ONGOING",
            languageTag = "ko",
            languageLabel = "Korea",
            episodeCount = 12,
            isFavorite = true,
            watchedEpisodes = 5,
            newEpisodeCount = 2,
            downloadedEpisodes = 3,
        ),
    ),
)

@Preview(showBackground = true, name = "Berisi")
@Composable
private fun TestAssetsScreenPreview() {
    MaterialTheme {
        TestAssetsScreen(
            state = TestAssetsUiState(index = previewIndex),
            actions = object : TestAssetsActions {
                override fun onBack() = Unit
            },
        )
    }
}

@Preview(showBackground = true, name = "Belum diunduh")
@Composable
private fun TestAssetsScreenEmptyPreview() {
    MaterialTheme {
        TestAssetsScreen(
            state = TestAssetsUiState(error = TestAssetsError.NotDownloaded),
            actions = object : TestAssetsActions {
                override fun onBack() = Unit
            },
        )
    }
}
''')

add("app/src/test/java/id/yomi/app/ui/debug/testassets/TestAssetsModelsTest.kt", r'''
package id.yomi.app.ui.debug.testassets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TestAssetsModelsTest {

    private fun video(
        id: String,
        status: AssetStatus = AssetStatus.OK,
        size: Long = 1000,
        path: String? = "videos/$id.mp4",
    ) = TestVideo(
        id = id,
        label = id,
        kind = TestVideoKind.MP4,
        url = "https://example.com/$id.mp4",
        assetPath = path,
        sizeBytes = size,
        status = status,
    )

    private fun poster(id: String, status: AssetStatus = AssetStatus.OK, size: Long = 500) = TestPoster(
        id = id,
        title = id,
        assetPath = if (status == AssetStatus.OK) "posters/$id.jpg" else null,
        sizeBytes = size,
        status = status,
    )

    private fun series(id: String, posterId: String, episodes: Int) = TestSeries(
        id = id,
        title = id,
        posterId = posterId,
        description = "",
        genres = emptyList(),
        status = "ONGOING",
        languageTag = null,
        languageLabel = null,
        episodeCount = episodes,
        isFavorite = false,
        watchedEpisodes = 0,
        newEpisodeCount = 0,
        downloadedEpisodes = 0,
    )

    private fun index(
        posters: List<TestPoster> = emptyList(),
        videos: List<TestVideo> = emptyList(),
        series: List<TestSeries> = emptyList(),
    ) = TestAssetIndex("2026-12-02T10:30Z", posters, videos, series)

    @Test
    fun episodeVideoIndex_episodeSatuSampaiTujuhMemetakanVideoSatuSampaiTujuh() {
        for (episode in 1..7) {
            assertEquals(episode - 1, episodeVideoIndex(episode, 7))
        }
    }

    @Test
    fun episodeVideoIndex_berulangSetelahVideoHabis() {
        assertEquals(0, episodeVideoIndex(8, 7))
        assertEquals(6, episodeVideoIndex(14, 7))
        assertEquals(2, episodeVideoIndex(24, 7))
    }

    @Test
    fun episodeVideoIndex_masukanTidakValidMengembalikanMinusSatu() {
        assertEquals(-1, episodeVideoIndex(0, 7))
        assertEquals(-1, episodeVideoIndex(-3, 7))
        assertEquals(-1, episodeVideoIndex(3, 0))
    }

    @Test
    fun videoForEpisode_memilihVideoSesuaiUrutan() {
        val data = index(videos = listOf(video("a"), video("b"), video("c")))
        assertEquals("a", data.videoForEpisode(1)?.id)
        assertEquals("c", data.videoForEpisode(3)?.id)
        assertEquals("a", data.videoForEpisode(4)?.id)
    }

    @Test
    fun videoForEpisode_nullBilaTidakAdaVideo() {
        assertNull(index().videoForEpisode(1))
    }

    @Test
    fun bundledBytes_hanyaMenghitungYangIkutDiApk() {
        val data = index(
            posters = listOf(poster("p1", size = 500), poster("p2", AssetStatus.FAILED, size = 999)),
            videos = listOf(
                video("v1", size = 1000),
                video("v2", AssetStatus.STREAM_ONLY, size = 0, path = null),
                video("v3", AssetStatus.FAILED, size = 777, path = null),
            ),
        )
        assertEquals(1500L, data.bundledBytes)
    }

    @Test
    fun hitungan_posterDanVideo() {
        val data = index(
            posters = listOf(poster("p1"), poster("p2", AssetStatus.FAILED)),
            videos = listOf(
                video("v1"),
                video("v2", AssetStatus.STREAM_ONLY, path = null),
                video("v3", AssetStatus.FAILED, path = null),
            ),
        )
        assertEquals(1, data.postersOk)
        assertEquals(1, data.videosBundled)
        assertEquals(1, data.videosStream)
        assertEquals(1, data.videosFailed)
    }

    @Test
    fun totalEpisodes_menjumlahSemuaJudul() {
        val data = index(series = listOf(series("s1", "p1", 12), series("s2", "p2", 7)))
        assertEquals(19, data.totalEpisodes)
    }

    @Test
    fun posterOf_mencocokkanPosterId() {
        val data = index(posters = listOf(poster("p1"), poster("p2")), series = listOf(series("s1", "p2", 3)))
        assertNotNull(data.posterOf(data.series.first()))
        assertEquals("p2", data.posterOf(data.series.first())?.id)
        assertNull(data.posterOf(series("x", "tidak-ada", 1)))
    }

    @Test
    fun isBundled_butuhStatusOkDanPath() {
        assertTrue(video("a").isBundled)
        assertFalse(video("a", AssetStatus.STREAM_ONLY, path = null).isBundled)
        assertFalse(video("a", AssetStatus.OK, path = null).isBundled)
    }

    @Test
    fun formatBytes_satuanDanPembulatan() {
        assertEquals("0 B", formatBytes(0))
        assertEquals("512 B", formatBytes(512))
        assertEquals("1.5 KB", formatBytes(1536))
        assertEquals("1.0 MB", formatBytes(1_048_576))
        assertEquals("30.0 MB", formatBytes(30L * 1_048_576))
        assertEquals("0 B", formatBytes(-5))
    }

    @Test
    fun assetStatus_fromIndex() {
        assertEquals(AssetStatus.OK, AssetStatus.fromIndex("ok"))
        assertEquals(AssetStatus.STREAM_ONLY, AssetStatus.fromIndex("stream"))
        assertEquals(AssetStatus.FAILED, AssetStatus.fromIndex("gagal"))
        assertEquals(AssetStatus.FAILED, AssetStatus.fromIndex(null))
    }
}
''')

# --------------------------------------------------------------------------
# KOTLIN T0 yang diperbarui: layar info build (tombol buka aset uji) dan UiActivity (navigasi)
# --------------------------------------------------------------------------
add("app/src/main/java/id/yomi/app/ui/debug/BuildInfoScreen.kt", r'''
package id.yomi.app.ui.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.yomi.app.R

/** Layar info build. Stateless: semua data datang dari [state], navigasi lewat [onOpenAssets]. */
@Composable
fun BuildInfoScreen(
    state: BuildInfoUiState,
    onOpenAssets: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.build_info_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            InfoRow(stringResource(R.string.build_info_stage), state.stage)
            InfoRow(stringResource(R.string.build_info_version), state.versionName)
            InfoRow(stringResource(R.string.build_info_app_id), state.applicationId)
            InfoRow(
                label = stringResource(R.string.build_info_commit),
                value = if (state.isLocalBuild) {
                    stringResource(R.string.build_info_local_build)
                } else {
                    state.shortSha
                },
            )
            InfoRow(stringResource(R.string.build_info_time), state.buildTime)

            Text(
                text = stringResource(R.string.build_info_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(onClick = onOpenAssets, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.assets_open))
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

private val previewState = BuildInfoUiState(
    stage = "T1",
    versionName = "0.1.0",
    applicationId = "id.yomi.app.ui",
    gitSha = "a1b2c3d4e5f6",
    buildTime = "2026-12-02T10:30Z",
)

@Preview(showBackground = true, name = "Terang")
@Composable
private fun BuildInfoScreenPreview() {
    MaterialTheme { BuildInfoScreen(state = previewState, onOpenAssets = {}) }
}

@Preview(showBackground = true, name = "Build lokal")
@Composable
private fun BuildInfoScreenLocalPreview() {
    MaterialTheme {
        BuildInfoScreen(
            state = previewState.copy(gitSha = BuildInfoUiState.LOCAL, buildTime = "lokal"),
            onOpenAssets = {},
        )
    }
}
''')

add("app/src/main/java/id/yomi/app/ui/UiActivity.kt", r'''
package id.yomi.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import id.yomi.app.BuildConfig
import id.yomi.app.ui.debug.BuildInfoScreen
import id.yomi.app.ui.debug.BuildInfoUiState
import id.yomi.app.ui.debug.testassets.TestAssetsActions
import id.yomi.app.ui.debug.testassets.TestAssetsLoader
import id.yomi.app.ui.debug.testassets.TestAssetsScreen
import id.yomi.app.ui.debug.testassets.TestAssetsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class DebugPage { BUILD_INFO, TEST_ASSETS }

/**
 * Pintu masuk APK UI. T0 dan T1: layar debug (info build dan aset uji).
 * Tema Material 3 yang sebenarnya (tujuh skema warna) dibuat di tahap T2.
 */
class UiActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = colors) {
                var page by rememberSaveable { mutableStateOf(DebugPage.BUILD_INFO) }
                val context = LocalContext.current

                BackHandler(enabled = page == DebugPage.TEST_ASSETS) {
                    page = DebugPage.BUILD_INFO
                }

                when (page) {
                    DebugPage.BUILD_INFO -> BuildInfoScreen(
                        state = buildInfoFromBuildConfig(),
                        onOpenAssets = { page = DebugPage.TEST_ASSETS },
                    )

                    DebugPage.TEST_ASSETS -> {
                        val assetsState by produceState(
                            initialValue = TestAssetsUiState(isLoading = true),
                            context,
                        ) {
                            value = withContext(Dispatchers.IO) { TestAssetsLoader.load(context) }
                        }
                        val actions = remember {
                            object : TestAssetsActions {
                                override fun onBack() {
                                    page = DebugPage.BUILD_INFO
                                }
                            }
                        }
                        TestAssetsScreen(state = assetsState, actions = actions)
                    }
                }
            }
        }
    }

    private fun buildInfoFromBuildConfig() = BuildInfoUiState(
        stage = BuildConfig.STAGE,
        versionName = BuildConfig.VERSION_NAME,
        applicationId = BuildConfig.APPLICATION_ID,
        gitSha = BuildConfig.GIT_SHA,
        buildTime = BuildConfig.BUILD_TIME,
    )
}
''')

# --------------------------------------------------------------------------
# WORKFLOW (diperbarui: cache dan unduh aset uji sebelum build)
# --------------------------------------------------------------------------
add(".github/workflows/ui-build.yml", r'''
name: ui-build

# Workflow hanya berjalan untuk branch utama (main atau master), sesuai pelajaran di serah terima.
on:
  push:
    branches: [main, master]
  pull_request:
  workflow_dispatch:

concurrency:
  group: ui-build-${{ github.ref }}
  cancel-in-progress: true

jobs:
  build:
    runs-on: ubuntu-latest
    timeout-minutes: 30

    steps:
      - name: Ambil kode
        uses: actions/checkout@v4

      - name: Pasang JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "17"

      - name: Pasang Gradle 8.13
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: "8.13"

      - name: Siapkan keystore debug tetap
        env:
          DEBUG_KEYSTORE_B64: ${{ secrets.DEBUG_KEYSTORE_B64 }}
        run: |
          if [ -n "$DEBUG_KEYSTORE_B64" ]; then
            echo "$DEBUG_KEYSTORE_B64" | base64 -d > app/debug.keystore
            echo "Keystore debug tetap dipakai."
          else
            echo "::warning::Secret DEBUG_KEYSTORE_B64 kosong. APK memakai keystore acak dan TIDAK bisa menimpa APK lama."
          fi

      - name: Cache aset uji
        uses: actions/cache@v4
        with:
          path: app/src/main/assets/testassets
          key: testassets-${{ hashFiles('testassets/assets.json', 'scripts/fetch_test_assets.py') }}

      - name: Unduh dan periksa aset uji
        shell: bash
        run: python3 scripts/fetch_test_assets.py

      - name: Unit test dan build APK debug
        shell: bash
        run: |
          gradle :app:testDebugUnitTest :app:assembleDebug \
            -PappIdSuffix=.ui \
            -PgitSha="${GITHUB_SHA::7}" \
            -PbuildTime="$(date -u +%Y-%m-%dT%H:%MZ)" \
            --stacktrace 2>&1 | tee build-log.txt

      - name: Ringkasan hasil
        if: success()
        run: |
          APK=$(ls app/build/outputs/apk/debug/*.apk | head -n 1)
          {
            echo "## Build berhasil"
            echo "- Berkas: \`$(basename "$APK")\`"
            echo "- Ukuran: $(du -h "$APK" | cut -f1)"
            echo "- Commit: \`${GITHUB_SHA::7}\`"
            echo "- Unduh APK di bagian Artifacts di bawah halaman ini."
          } >> "$GITHUB_STEP_SUMMARY"

      - name: Ringkasan galat
        if: failure()
        run: |
          {
            echo "## Build gagal"
            if [ -f build-log.txt ]; then
              echo "Salin bagian ini ke chat:"
              echo
              echo '```'
              grep -nE "^e: |error:|FAILED|What went wrong|Execution failed|Could not |Unresolved reference" build-log.txt | head -n 40 || true
              echo '```'
              echo
              echo "Cuplikan akhir log:"
              echo '```'
              tail -n 40 build-log.txt
              echo '```'
            else
              echo "Gagal sebelum Gradle berjalan. Lihat langkah 'Unduh dan periksa aset uji' di atas."
            fi
          } >> "$GITHUB_STEP_SUMMARY"

      - name: Unggah APK
        if: success()
        uses: actions/upload-artifact@v4
        with:
          name: yomi-ui-debug-${{ github.run_number }}
          path: app/build/outputs/apk/debug/*.apk
          if-no-files-found: error

      - name: Unggah laporan saat gagal
        if: failure()
        uses: actions/upload-artifact@v4
        with:
          name: laporan-gagal-${{ github.run_number }}
          path: |
            build-log.txt
            app/build/reports/
            app/build/test-results/
          if-no-files-found: ignore
''')


# --------------------------------------------------------------------------
# Pelaksana
# --------------------------------------------------------------------------
def main():
    parser = argparse.ArgumentParser(description="Scaffold %s proyek yomi-ui" % STAGE)
    parser.add_argument("--out", default=".", help="Folder repo yomi-ui (bawaan: folder sekarang)")
    parser.add_argument("--dry-run", action="store_true", help="Hanya tampilkan rencana, tidak menulis")
    parser.add_argument("--force-assets", action="store_true", help="Timpa juga testassets/assets.json")
    args = parser.parse_args()

    root = pathlib.Path(args.out).resolve()
    print("Tujuan: %s" % root)
    if not (root / "app" / "build.gradle.kts").exists():
        print("PERINGATAN: app/build.gradle.kts belum ada. Jalankan scaffold T0 dulu dan pastikan lolos.")

    created, updated, skipped = 0, 0, 0
    for rel, content in sorted(FILES.items()):
        target = root / rel
        exists = target.exists()
        if rel in KEEP_IF_EXISTS and exists and not args.force_assets:
            print("  dilewati  %s (milikmu, sudah ada)" % rel)
            skipped += 1
            continue
        print("  %s %s" % ("perbarui " if exists else "buat     ", rel))
        if not args.dry_run:
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_text(content, encoding="utf-8", newline="\n")
            if rel in EXECUTABLE:
                os.chmod(str(target), 0o755)
        if exists:
            updated += 1
        else:
            created += 1

    mode = " (dry-run, tidak ada yang ditulis)" if args.dry_run else ""
    print("\nSelesai%s: %d dibuat, %d diperbarui, %d dilewati." % (mode, created, updated, skipped))
    if not args.dry_run:
        print("\nLangkah berikutnya:")
        print("  1. (opsional) python scripts/fetch_test_assets.py --validate   # cek isi assets.json")
        print("  2. git add . && git commit -m \"%s: aset uji\" && git push" % STAGE)
        print("  3. Tab Actions: tunggu ui-build hijau. Ringkasan job memuat tabel hasil unduhan aset.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
