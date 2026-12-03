#!/usr/bin/env python3
"""
buat_struktur_t3.py -- hanya membuat folder dan berkas KOSONG untuk tahap T3.
Kamu yang mengisi kodenya (salin dari berkas yang kukirim). Berkas yang sudah ada tidak diubah.

    python buat_struktur_t3.py              # di folder repo yomi-ui
    python buat_struktur_t3.py --out ../yomi-ui
"""
import argparse
import pathlib

BARU = [
    "app/src/main/java/id/yomi/app/contract/BackupService.kt",
    "app/src/main/java/id/yomi/app/contract/CommonModels.kt",
    "app/src/main/java/id/yomi/app/contract/DownloadManager.kt",
    "app/src/main/java/id/yomi/app/contract/EpisodeModels.kt",
    "app/src/main/java/id/yomi/app/contract/LibraryRepository.kt",
    "app/src/main/java/id/yomi/app/contract/PlayerController.kt",
    "app/src/main/java/id/yomi/app/contract/SeriesModels.kt",
    "app/src/main/java/id/yomi/app/contract/SettingsRepository.kt",
    "app/src/main/java/id/yomi/app/contract/SourceContract.kt",
    "app/src/main/java/id/yomi/app/contract/StatsRepository.kt",
    "app/src/main/java/id/yomi/app/contract/StorageService.kt",
    "app/src/main/java/id/yomi/app/contract/YomiServices.kt",
    "app/src/main/java/id/yomi/app/ui/component/PosterBadgeLogic.kt",
    "app/src/main/java/id/yomi/app/ui/component/PosterCard.kt",
    "app/src/main/java/id/yomi/app/ui/component/PosterGrid.kt",
    "app/src/main/java/id/yomi/app/ui/component/SettingsItem.kt",
    "app/src/main/java/id/yomi/app/ui/component/StateViews.kt",
    "app/src/main/java/id/yomi/app/ui/debug/postergrid/PosterGridDemoModels.kt",
    "app/src/main/java/id/yomi/app/ui/debug/postergrid/PosterGridDemoScreen.kt",
    "app/src/main/java/id/yomi/app/ui/debug/testassets/AssetRowKeys.kt",
    "app/src/main/java/id/yomi/app/ui/debug/testassets/TestSeriesMapper.kt",
    "app/src/test/java/id/yomi/app/ui/component/PosterBadgeLogicTest.kt",
    "app/src/test/java/id/yomi/app/ui/debug/testassets/AssetRowKeysTest.kt",
    "app/src/test/java/id/yomi/app/ui/debug/testassets/TestSeriesMapperTest.kt",
]

DIUBAH = [
    "app/build.gradle.kts",
    "app/src/main/AndroidManifest.xml",
    "app/src/main/java/id/yomi/app/ui/YomiUiRoot.kt",
    "app/src/main/java/id/yomi/app/ui/debug/testassets/TestAssetsScreen.kt",
    "app/src/main/java/id/yomi/app/ui/debug/themelab/ThemeLabModels.kt",
    "app/src/main/java/id/yomi/app/ui/debug/themelab/ThemeLabScreen.kt",
    "app/src/main/java/id/yomi/app/ui/shell/MainShell.kt",
    "app/src/main/java/id/yomi/app/ui/shell/ShellModels.kt",
    "app/src/main/res/values/strings.xml",
    "app/src/test/java/id/yomi/app/ui/shell/ShellModelsTest.kt",
]  # sudah ada: buka lalu ganti seluruh isinya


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
    print("\nBerkas lama yang isinya HARUS DIGANTI:")
    for rel in DIUBAH:
        print("  ", rel, "" if (root / rel).exists() else "(BELUM ADA! cek tahap sebelumnya)")


if __name__ == "__main__":
    main()