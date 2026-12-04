#!/usr/bin/env python3
"""
buat_struktur_t3b.py -- hanya membuat folder dan berkas KOSONG untuk tahap T3b.
Kamu yang mengisi kodenya (salin dari berkas .kt yang kukirim). Berkas yang sudah ada tidak diubah.

    python buat_struktur_t3b.py              # di folder repo yomi-ui
    python buat_struktur_t3b.py --out ../yomi-ui
"""
import argparse
import pathlib

M = "app/src/main/java/id/yomi/app/"
T = "app/src/test/java/id/yomi/app/fake/"

BARU = (
    [M + "fake/" + n + ".kt" for n in [
        "FakeLogic", "FakeSeed", "FakeSettingsRepository", "FakeLibraryRepository", "FakeSourceRepository",
        "FakeDownloadLogic", "FakeDownloadManager", "FakeStorageService", "FakeStatsRepository",
        "FakeBackupService", "FakePlayerController", "FakeServices"]]
    + [M + "ui/YomiServicesProvider.kt"]
    + [M + "ui/debug/services/" + n + ".kt" for n in ["ServicesDemoModels", "ServicesDemoScreen", "ServicesDemoHost"]]
    + [T + n + ".kt" for n in [
        "FakeTestHelpers", "FakeLogicTest", "FakeSeedTest", "FakeDownloadLogicTest",
        "FakeLibraryRepositoryTest", "FakeDownloadManagerTest", "FakeSourceAndServicesTest"]]
)

DIGANTI = [
    M + "ui/YomiUiRoot.kt",
    M + "ui/debug/themelab/ThemeLabModels.kt",
    M + "ui/debug/themelab/ThemeLabScreen.kt",
]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--out", default=".")
    root = pathlib.Path(parser.parse_args().out).resolve()
    for rel in BARU:
        target = root / rel
        if target.exists():
            print("sudah ada  ", rel)
            continue
        target.parent.mkdir(parents=True, exist_ok=True)
        target.touch()
        print("dibuat     ", rel)
    print("\nBerkas lama yang isinya HARUS DIGANTI seluruhnya:")
    for rel in DIGANTI:
        print("  ", rel, "" if (root / rel).exists() else "(BELUM ADA! cek tahap T3)")
    print("\nDua perubahan kecil lain (lihat penjelasan):")
    print("   app/src/main/res/values/strings.xml  -> tempel isi strings_t3b_tempel.xml sebelum </resources>")
    print('   app/build.gradle.kts                 -> ubah "\\"T3\\"" menjadi "\\"T3b\\""')


if __name__ == "__main__":
    main()