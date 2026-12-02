#!/usr/bin/env python3
"""
scaffold_yomi_ui_t2.py  --  Tahap T2 proyek yomi-ui (tema, cangkang lima tab, lab tema)

Dijalankan SETELAH T1 lolos, dari folder repo yomi-ui:
    python scaffold_yomi_ui_t2.py
    python scaffold_yomi_ui_t2.py --dry-run     # hanya tampilkan rencana
    python scaffold_yomi_ui_t2.py --out ../yomi-ui

Semua berkas yang ditulis adalah hasil generate (tidak ada yang perlu kamu edit), jadi selalu
ditimpa. Berkas milikmu (testassets/assets.json) TIDAK disentuh.

Isi T2:
  - Kontrak (salinan persis dari proyek, hanya package diganti ke id.yomi.app.contract):
    Ids, MediaModels, DownloadModels, PlayerModels, SettingsModels.
  - Tema Material 3: tujuh skema warna, mode Sistem/Terang/Gelap, gelap hitam pekat.
  - Cangkang: navigasi bawah lima tab, lencana angka, banner Mode penyamaran.
  - Lab tema (sementara) di tab Home untuk menguji semuanya.
  - Pembaruan: skrip unduh aset mendapat opsi --skip-videos, dan workflow memakainya
    (video tidak ikut ke APK sampai player dibuat).
"""

import argparse
import os
import pathlib
import sys

STAGE = "T2"
FILES = {}
EXECUTABLE = {"scripts/fetch_test_assets.py"}


def add(path, content):
    FILES[path] = content.lstrip("\n")

add('.github/workflows/ui-build.yml', r'''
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
        # Video belum dibutuhkan (player baru ada di tahap T8): --skip-videos menjaga APK tetap kecil.
        # Hapus flag itu saat player siap, supaya video bermode bundle ikut masuk APK.
        run: python3 scripts/fetch_test_assets.py --skip-videos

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

add('app/build.gradle.kts', r'''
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

        buildConfigField("String", "STAGE", "\"T2\"")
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
    // T2: ikon navigasi (Explore, NewReleases, Download, History) ada di set extended.
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // T1: memuat poster dari assets lewat file:///android_asset/...
    implementation("io.coil-kt:coil-compose:2.7.0")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
''')

add('app/src/main/java/id/yomi/app/contract/DownloadModels.kt', r'''
package id.yomi.app.contract

/** Status task unduhan. Task yang dibatalkan dihapus dari daftar, jadi tidak ada status CANCELED. */
enum class DownloadStatus { QUEUED, RUNNING, PAUSED, MERGING, COMPLETED, FAILED }

enum class DownloadKind { HTTP_RANGE, HTTP_SINGLE, HLS }

enum class FileFormat { AUTO, MP4, MKV }

enum class PartStateKind { PENDING, RUNNING, DONE, FAILED }

/** Permintaan unduh dari dialog Unduh atau dari ikon unduh per episode. */
data class DownloadRequest(
    val episodeId: EpisodeId,
    /** Null = otomatis atau tertinggi. */
    val videoVariantId: String? = null,
    val audioIds: List<String> = emptyList(),
    val subtitleIds: List<String> = emptyList(),
    val format: FileFormat = FileFormat.AUTO,
    /** Null = pakai Lokasi penyimpanan di Pengaturan. */
    val destinationUri: String? = null,
    val startImmediately: Boolean = true,
)

/** Pilihan yang ditampilkan di dialog Unduh. */
data class DownloadOptions(
    val qualities: List<VideoVariant>,
    val audios: List<AudioVariant>,
    val subtitles: List<SubtitleVariant>,
    val formats: List<FileFormat>,
    val isAdaptive: Boolean,
)

/** Satu baris di tab Antrean. */
data class TaskState(
    val id: TaskId,
    val episodeId: EpisodeId,
    val seriesId: SeriesId,
    val seriesTitle: String,
    val episodeLabel: String,
    val status: DownloadStatus,
    /** 0..100 */
    val percent: Int,
    val bytesDone: Long,
    val bytesTotal: Long?,
    val speedBytesPerSec: Long,
    val etaSeconds: Long?,
    /** Nomor urut antrean, mulai dari 1. */
    val queuePosition: Int,
    /** Pesan singkat bila FAILED. */
    val error: String? = null,
)

/** Satu baris di tab Selesai. */
data class CompletedDownload(
    val taskId: TaskId,
    val episodeId: EpisodeId,
    val seriesId: SeriesId,
    val seriesTitle: String,
    val episodeLabel: String,
    val sizeBytes: Long,
    /** Contoh "mp4", "mkv", "ts". */
    val format: String,
    val sourceName: String?,
    val completedAtMillis: Long,
    /** False bila file hilang di luar app. */
    val fileExists: Boolean,
    val fileUri: String?,
)

/** Progres satu koneksi (khusus unduhan non-HLS). */
data class ConnectionInfo(
    val index: Int,
    val state: PartStateKind,
    val bytesDone: Long,
    val bytesTotal: Long,
)

/** Ringkasan segmen (khusus HLS). map berisi status tiap segmen untuk peta kotak-kotak kecil. */
data class SegmentSummary(
    val total: Int,
    val done: Int,
    val running: Int,
    val failed: Int,
    val map: List<PartStateKind>,
)

/** Isi lembar Info satu unduhan. */
data class TaskDetail(
    val task: TaskState,
    val fileName: String,
    val kind: DownloadKind,
    /** Apakah server mendukung resume (dan koneksi ganda). */
    val supportsResume: Boolean,
    /** Terisi untuk non-HLS. */
    val connections: List<ConnectionInfo>,
    /** Terisi untuk HLS. */
    val segments: SegmentSummary?,
)
''')

add('app/src/main/java/id/yomi/app/contract/Ids.kt', r'''
package id.yomi.app.contract

/**
 * Id stabil berbentuk string.
 * Contoh SeriesId: "<sourceId>:<idDiSumber>" untuk anime dari sumber, atau "local:<namaFolder>" untuk anime lokal.
 */
@JvmInline
value class SourceId(val value: String)

@JvmInline
value class SeriesId(val value: String)

@JvmInline
value class EpisodeId(val value: String)

@JvmInline
value class TaskId(val value: String)
''')

add('app/src/main/java/id/yomi/app/contract/MediaModels.kt', r'''
package id.yomi.app.contract

enum class StreamKind { HLS, PROGRESSIVE }

/** Satu pilihan kualitas video. */
data class VideoVariant(
    val id: String,
    /** Contoh "1080p". */
    val label: String,
    val height: Int?,
    val bitrateBps: Long?,
    val url: String,
    val kind: StreamKind,
)

data class AudioVariant(
    val id: String,
    val label: String,
    val languageTag: String?,
    /** Null bila audio sudah menyatu di dalam video. */
    val url: String?,
)

data class SubtitleVariant(
    val id: String,
    val label: String,
    val languageTag: String?,
    val url: String,
    val mimeType: String?,
)

/**
 * Hasil memetakan satu episode ke link yang bisa diputar atau diunduh.
 * Dipakai sisi engine (Player dan Downloader), bukan langsung oleh UI.
 */
data class MediaResolution(
    val episodeId: EpisodeId,
    val variants: List<VideoVariant>,
    /** True bila ada opsi "Otomatis" (master HLS adaptif). */
    val isAdaptive: Boolean,
    val audios: List<AudioVariant>,
    val subtitles: List<SubtitleVariant>,
    /** Header yang wajib dikirim (Referer, User-Agent, token). */
    val headers: Map<String, String>,
    /** Kapan link kedaluwarsa (null bila tidak diketahui). */
    val expiresAtMillis: Long?,
)
''')

add('app/src/main/java/id/yomi/app/contract/PlayerModels.kt', r'''
package id.yomi.app.contract

enum class AspectMode { FIT, CROP, STRETCH }

enum class PlayerPhase { IDLE, LOADING, READY, ENDED, ERROR }

enum class SubtitleFont { SANS_SERIF, SERIF, MONOSPACE }

/** Satu jenis tepi per pilihan. Kombinasi garis tepi + bayangan tidak tersedia. */
enum class SubtitleEdge { NONE, OUTLINE, DROP_SHADOW, RAISED, DEPRESSED }

/** Satu opsi di lembar Suara, Subtitel, atau Kualitas. */
data class TrackOption(
    val id: String,
    val label: String,
    val languageTag: String? = null,
    /** True untuk track yang ditambahkan pengguna (file atau link). */
    val isExternal: Boolean = false,
)

/** Daftar dan pilihan track. selected null berarti Otomatis (video) atau Matikan (audio dan subtitle). */
data class TrackLists(
    val video: List<TrackOption> = emptyList(),
    val audio: List<TrackOption> = emptyList(),
    val subtitles: List<TrackOption> = emptyList(),
    val selectedVideoId: String? = null,
    val selectedAudioId: String? = null,
    val selectedSubtitleId: String? = null,
    /** True bila opsi "Otomatis" tersedia di lembar Kualitas. */
    val isAdaptive: Boolean = false,
)

data class PlayerError(
    val message: String,
    val canRetry: Boolean,
)

/** Keadaan player yang diamati UI. */
data class PlayerState(
    val phase: PlayerPhase = PlayerPhase.IDLE,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val bufferedMs: Long = 0,
    val speed: Float = 1.0f,
    val title: String = "",
    val episodeLabel: String = "",
    val tracks: TrackLists = TrackLists(),
    val aspect: AspectMode = AspectMode.FIT,
    /** True bila memutar file lokal (ikon kualitas dan kecepatan internet disembunyikan). */
    val isLocalFile: Boolean = false,
    /** Perkiraan kecepatan internet. Null bila tidak streaming. */
    val bandwidthBps: Long? = null,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val subtitleDelayMs: Long = 0,
    val audioDelayMs: Long = 0,
    val error: PlayerError? = null,
)

/** Isi lembar Info pemutaran. */
data class PlaybackStats(
    val videoInfo: String? = null,
    val audioInfo: String? = null,
    val subtitleInfo: String? = null,
    val decoderName: String? = null,
    val bandwidthBps: Long? = null,
    val bufferAheadMs: Long = 0,
    val droppedFrames: Int = 0,
)

data class PlaybackRequest(
    val episodeId: EpisodeId,
    /** Null = lanjut dari posisi tersimpan. */
    val startPositionMs: Long? = null,
)

sealed interface ExternalTrackSource {
    /** Berkas dari pemilih berkas (URI). */
    data class File(val uri: String) : ExternalTrackSource
    /** Link langsung. */
    data class Link(val url: String) : ExternalTrackSource
}

/** Gaya subtitle global (disimpan di pengaturan). Warna dalam format ARGB. */
data class SubtitleStyle(
    val textSizeFraction: Float = 0.0533f,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val font: SubtitleFont = SubtitleFont.SANS_SERIF,
    val textColorArgb: Long = 0xFFFFFFFF,
    val backgroundColorArgb: Long = 0x00000000,
    val edge: SubtitleEdge = SubtitleEdge.OUTLINE,
    val edgeColorArgb: Long = 0xFF000000,
    /** Margin bawah sebagai pecahan tinggi layar. */
    val bottomPaddingFraction: Float = 0.08f,
)

/** Filter video per sesi putar. Nilai -100..100, 0 = normal. Gamma termasuk fitur sulit (boleh diabaikan). */
data class VideoFilters(
    val brightness: Int = 0,
    val contrast: Int = 0,
    val saturation: Int = 0,
    val hue: Int = 0,
    val gamma: Int = 0,
)
''')

add('app/src/main/java/id/yomi/app/contract/SettingsModels.kt', r'''
package id.yomi.app.contract

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Skema warna. DYNAMIC mengikuti wallpaper (Android 12 ke atas, cek ketersediaan). */
enum class ColorSchemeId { DYNAMIC, YOMI, GREEN, ORANGE, PINK, TEAL, MONOCHROME }

enum class StartTab { HOME, BROWSE, UPDATES, DOWNLOADS, HISTORY }

enum class QualityPreference { AUTO, HIGHEST, LOWEST, LAST_USED }

enum class PlayerOrientation { SENSOR_LANDSCAPE, LANDSCAPE, FOLLOW_SYSTEM }

enum class DoubleTapAction { SEEK, PLAY_PAUSE }

enum class NetSpeedPosition { OFF, TOP_RIGHT, TOP_LEFT }

data class DisplaySettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorScheme: ColorSchemeId = ColorSchemeId.YOMI,
    val pureBlackDark: Boolean = false,
    /** Null = ikut sistem. */
    val appLanguageTag: String? = null,
    val startTab: StartTab = StartTab.HOME,
    /** Null = format bawaan sistem. */
    val dateFormat: String? = null,
    /** Tampilkan "Hari ini" alih-alih tanggal. */
    val relativeTimestamps: Boolean = true,
)

data class HomeSettings(
    /** Null = pembaruan otomatis mati. Contoh 6, 12, 24. */
    val autoUpdateEveryHours: Int? = null,
    val showNewEpisodeBadge: Boolean = true,
    val refreshMetadataOnUpdate: Boolean = false,
)

data class DownloadSettings(
    val wifiOnly: Boolean = false,
    /** Null = tanpa batas. */
    val speedLimitKbps: Int? = null,
    val maxConcurrentTasks: Int = 2,
    val connectionsPerFile: Int = 4,
    val hlsParallelSegments: Int = 8,
    /** Jumlah episode pada opsi "per N episode". */
    val episodesPerBatch: Int = 5,
    val defaultFormat: FileFormat = FileFormat.AUTO,
    val defaultQuality: QualityPreference = QualityPreference.HIGHEST,
    val autoDeleteAfterWatched: Boolean = false,
    val downloadNextWhileWatching: Boolean = false,
)

data class PlayerSettings(
    // Pemutaran
    val markWatchedAtPercent: Int = 80,
    val saveWatchPosition: Boolean = true,
    val orientation: PlayerOrientation = PlayerOrientation.SENSOR_LANDSCAPE,
    val autoPlayNext: Boolean = true,
    val rememberBrightness: Boolean = false,
    val rememberVolume: Boolean = false,
    val preciseSeek: Boolean = false,
    val pitchCorrection: Boolean = true,
    // Tampilan kontrol
    val drawIntoCutout: Boolean = true,
    val hideControlsOnOpen: Boolean = false,
    val volumeAsPercent: Boolean = true,
    val statusBarWithControls: Boolean = false,
    val reduceAnimations: Boolean = false,
    val controlsHideDelayMs: Int = 4000,
    val panelOpacityPercent: Int = 60,
    val showLoadingSpinner: Boolean = true,
    val netSpeedPosition: NetSpeedPosition = NetSpeedPosition.TOP_RIGHT,
    // Lewati intro
    val skipSeconds: Int = 85,
    val netflixStyleSkip: Boolean = true,
    val skipButtonTimeoutSec: Int = 5,
    // PiP
    val pipEnabled: Boolean = true,
    val autoPipOnLeave: Boolean = false,
    // Gestur
    val gesturesEnabled: Boolean = true,
    val swapVolumeBrightnessSides: Boolean = false,
    val horizontalSeekGesture: Boolean = true,
    val showSeekBarWhileSeeking: Boolean = false,
    val doubleTapSeconds: Int = 10,
    val doubleTapLeft: DoubleTapAction = DoubleTapAction.SEEK,
    val doubleTapCenter: DoubleTapAction = DoubleTapAction.PLAY_PAUSE,
    val doubleTapRight: DoubleTapAction = DoubleTapAction.SEEK,
    // Bahasa pilihan, berurutan (contoh ["id", "en"])
    val preferredSubtitleLanguages: List<String> = listOf("id"),
    val preferredAudioLanguages: List<String> = listOf("ja"),
    val subtitleStyle: SubtitleStyle = SubtitleStyle(),
    /** Nama paket pemutar eksternal. Null = selalu pakai pemutar internal. */
    val externalPlayerPackage: String? = null,
)

data class StorageSettings(
    /** URI folder Yomi pilihan pengguna. Null = belum dipilih. */
    val rootUri: String? = null,
    /** Null = cadangan otomatis mati. */
    val autoBackupEveryHours: Int? = 12,
    val keepBackups: Int = 5,
)

data class AdvancedSettings(
    val verboseLogging: Boolean = false,
    val defaultUserAgent: String? = null,
    /** Null = DNS sistem. */
    val dohProvider: String? = null,
)

data class AppSettings(
    val display: DisplaySettings = DisplaySettings(),
    val home: HomeSettings = HomeSettings(),
    val downloads: DownloadSettings = DownloadSettings(),
    val player: PlayerSettings = PlayerSettings(),
    val storage: StorageSettings = StorageSettings(),
    val advanced: AdvancedSettings = AdvancedSettings(),
    /** Mode penyamaran: tidak mencatat Riwayat, posisi, tanda ditonton, dan catatan unduhan. */
    val incognito: Boolean = false,
)
''')

add('app/src/main/java/id/yomi/app/ui/UiActivity.kt', r'''

package id.yomi.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

/** Pintu masuk APK UI. Semua isi ada di [YomiUiRoot]. */
class UiActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { YomiUiRoot() }
    }
}
''')

add('app/src/main/java/id/yomi/app/ui/YomiUiRoot.kt', r'''

package id.yomi.app.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import id.yomi.app.BuildConfig
import id.yomi.app.R
import id.yomi.app.contract.ColorSchemeId
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.ThemeMode
import id.yomi.app.ui.debug.BuildInfoScreen
import id.yomi.app.ui.debug.BuildInfoUiState
import id.yomi.app.ui.debug.testassets.TestAssetsActions
import id.yomi.app.ui.debug.testassets.TestAssetsLoader
import id.yomi.app.ui.debug.testassets.TestAssetsScreen
import id.yomi.app.ui.debug.testassets.TestAssetsUiState
import id.yomi.app.ui.debug.themelab.ThemeLabActions
import id.yomi.app.ui.debug.themelab.ThemeLabScreen
import id.yomi.app.ui.debug.themelab.ThemeLabUiState
import id.yomi.app.ui.shell.MainShell
import id.yomi.app.ui.shell.MainTab
import id.yomi.app.ui.shell.ShellActions
import id.yomi.app.ui.shell.ShellUiState
import id.yomi.app.ui.shell.TabPlaceholder
import id.yomi.app.ui.theme.YomiTheme
import id.yomi.app.ui.theme.isDynamicColorAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class DebugPage { SHELL, BUILD_INFO, TEST_ASSETS }

/**
 * Akar UI. T2: menyimpan keadaan sementara (tema, tab, lencana, Mode penyamaran) di sini.
 * TODO(core): nanti DisplaySettings dan incognito datang dari SettingsRepository.settings,
 * dan jumlah lencana dari DownloadManager dan LibraryRepository (lewat ViewModel).
 */
@Composable
fun YomiUiRoot() {
    var page by rememberSaveable { mutableStateOf(DebugPage.SHELL) }
    var tab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var themeMode by rememberSaveable { mutableStateOf(ThemeMode.SYSTEM) }
    var colorScheme by rememberSaveable { mutableStateOf(ColorSchemeId.YOMI) }
    var pureBlack by rememberSaveable { mutableStateOf(false) }
    var incognito by rememberSaveable { mutableStateOf(false) }
    var queueCount by rememberSaveable { mutableStateOf(2) }
    var newEpisodeCount by rememberSaveable { mutableStateOf(3) }

    val display = DisplaySettings(
        themeMode = themeMode,
        colorScheme = colorScheme,
        pureBlackDark = pureBlack,
    )
    val context = LocalContext.current

    YomiTheme(display = display) {
        BackHandler(enabled = page != DebugPage.SHELL) {
            page = DebugPage.SHELL
        }

        when (page) {
            DebugPage.SHELL -> MainShell(
                state = ShellUiState(
                    tab = tab,
                    queueCount = queueCount,
                    newEpisodeCount = newEpisodeCount,
                    incognito = incognito,
                ),
                actions = ShellActions { selected -> tab = selected },
            ) { padding ->
                when (tab) {
                    MainTab.HOME -> ThemeLabScreen(
                        state = ThemeLabUiState(
                            display = display,
                            incognito = incognito,
                            queueCount = queueCount,
                            newEpisodeCount = newEpisodeCount,
                            dynamicAvailable = isDynamicColorAvailable(Build.VERSION.SDK_INT),
                        ),
                        actions = object : ThemeLabActions {
                            override fun onThemeMode(mode: ThemeMode) {
                                themeMode = mode
                            }

                            override fun onColorScheme(scheme: ColorSchemeId) {
                                colorScheme = scheme
                            }

                            override fun onPureBlack(enabled: Boolean) {
                                pureBlack = enabled
                            }

                            override fun onIncognito(enabled: Boolean) {
                                incognito = enabled
                            }

                            override fun onQueueCount(count: Int) {
                                queueCount = count
                            }

                            override fun onNewEpisodeCount(count: Int) {
                                newEpisodeCount = count
                            }

                            override fun onOpenBuildInfo() {
                                page = DebugPage.BUILD_INFO
                            }

                            override fun onOpenAssets() {
                                page = DebugPage.TEST_ASSETS
                            }
                        },
                        modifier = Modifier.padding(padding),
                    )

                    MainTab.BROWSE -> TabPlaceholder(
                        title = stringResource(R.string.tab_browse),
                        stageLabel = "T5",
                        modifier = Modifier.padding(padding),
                    )

                    MainTab.UPDATES -> TabPlaceholder(
                        title = stringResource(R.string.tab_updates),
                        stageLabel = "T4",
                        modifier = Modifier.padding(padding),
                    )

                    MainTab.DOWNLOADS -> TabPlaceholder(
                        title = stringResource(R.string.tab_downloads),
                        stageLabel = "T7",
                        modifier = Modifier.padding(padding),
                    )

                    MainTab.HISTORY -> TabPlaceholder(
                        title = stringResource(R.string.tab_history),
                        stageLabel = "T4",
                        modifier = Modifier.padding(padding),
                    )
                }
            }

            DebugPage.BUILD_INFO -> BuildInfoScreen(
                state = BuildInfoUiState(
                    stage = BuildConfig.STAGE,
                    versionName = BuildConfig.VERSION_NAME,
                    applicationId = BuildConfig.APPLICATION_ID,
                    gitSha = BuildConfig.GIT_SHA,
                    buildTime = BuildConfig.BUILD_TIME,
                ),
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
                            page = DebugPage.SHELL
                        }
                    }
                }
                TestAssetsScreen(state = assetsState, actions = actions)
            }
        }
    }
}
''')

add('app/src/main/java/id/yomi/app/ui/debug/testassets/TestAssetsScreen.kt', r'''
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
        if (video.status == AssetStatus.FAILED && video.note != null) {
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

add('app/src/main/java/id/yomi/app/ui/debug/themelab/ThemeLabModels.kt', r'''

package id.yomi.app.ui.debug.themelab

import id.yomi.app.contract.ColorSchemeId
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.ThemeMode

/** Data layar Lab tema (sementara, dipakai menguji tema dan cangkang sebelum layar Pengaturan ada). */
data class ThemeLabUiState(
    val display: DisplaySettings,
    val incognito: Boolean,
    val queueCount: Int,
    val newEpisodeCount: Int,
    /** False di bawah Android 12: pilihan Dinamis dimatikan. */
    val dynamicAvailable: Boolean,
)

interface ThemeLabActions {
    fun onThemeMode(mode: ThemeMode)
    fun onColorScheme(scheme: ColorSchemeId)
    fun onPureBlack(enabled: Boolean)
    fun onIncognito(enabled: Boolean)
    fun onQueueCount(count: Int)
    fun onNewEpisodeCount(count: Int)
    fun onOpenBuildInfo()
    fun onOpenAssets()
}
''')

add('app/src/main/java/id/yomi/app/ui/debug/themelab/ThemeLabScreen.kt', r'''

package id.yomi.app.ui.debug.themelab

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.yomi.app.R
import id.yomi.app.contract.ColorSchemeId
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.ThemeMode
import id.yomi.app.ui.theme.LocalYomiExtras
import id.yomi.app.ui.theme.YomiTheme

/**
 * Layar sementara untuk menguji tema dan cangkang: pilih mode dan skema warna, atur lencana,
 * nyalakan Mode penyamaran, dan lihat contoh komponen. Akan diganti layar Home di tahap T4.
 */
@Composable
fun ThemeLabScreen(
    state: ThemeLabUiState,
    actions: ThemeLabActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.lab_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        ThemeSection(state = state, actions = actions)
        ShellSection(state = state, actions = actions)
        PreviewSection()
        ScreensSection(actions = actions)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

@StringRes
private fun modeLabel(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.theme_mode_system
    ThemeMode.LIGHT -> R.string.theme_mode_light
    ThemeMode.DARK -> R.string.theme_mode_dark
}

@StringRes
private fun schemeLabel(scheme: ColorSchemeId): Int = when (scheme) {
    ColorSchemeId.DYNAMIC -> R.string.scheme_dynamic
    ColorSchemeId.YOMI -> R.string.scheme_yomi
    ColorSchemeId.GREEN -> R.string.scheme_green
    ColorSchemeId.ORANGE -> R.string.scheme_orange
    ColorSchemeId.PINK -> R.string.scheme_pink
    ColorSchemeId.TEAL -> R.string.scheme_teal
    ColorSchemeId.MONOCHROME -> R.string.scheme_monochrome
}

@Composable
private fun ThemeSection(state: ThemeLabUiState, actions: ThemeLabActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(stringResource(R.string.lab_theme_title))

        Text(
            text = stringResource(R.string.lab_mode_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.display.themeMode == mode,
                    onClick = { actions.onThemeMode(mode) },
                    label = { Text(stringResource(modeLabel(mode))) },
                )
            }
        }

        Text(
            text = stringResource(R.string.lab_scheme_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ColorSchemeId.entries.forEach { scheme ->
                FilterChip(
                    selected = state.display.colorScheme == scheme,
                    onClick = { actions.onColorScheme(scheme) },
                    enabled = scheme != ColorSchemeId.DYNAMIC || state.dynamicAvailable,
                    label = { Text(stringResource(schemeLabel(scheme))) },
                )
            }
        }
        if (!state.dynamicAvailable) {
            Text(
                text = stringResource(R.string.lab_dynamic_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SwitchRow(
            label = stringResource(R.string.lab_pure_black),
            checked = state.display.pureBlackDark,
            onChange = actions::onPureBlack,
        )
    }
}

@Composable
private fun ShellSection(state: ThemeLabUiState, actions: ThemeLabActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(stringResource(R.string.lab_shell_title))
        SwitchRow(
            label = stringResource(R.string.lab_incognito),
            checked = state.incognito,
            onChange = actions::onIncognito,
        )
        CounterRow(
            label = stringResource(R.string.lab_queue_count),
            value = state.queueCount,
            onChange = actions::onQueueCount,
        )
        CounterRow(
            label = stringResource(R.string.lab_new_count),
            value = state.newEpisodeCount,
            onChange = actions::onNewEpisodeCount,
        )
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun CounterRow(label: String, value: Int, onChange: (Int) -> Unit) {
    val decrease = stringResource(R.string.lab_decrease)
    val increase = stringResource(R.string.lab_increase)
    val buttonSize = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(
            onClick = { onChange((value - 1).coerceAtLeast(0)) },
            modifier = buttonSize.semantics { contentDescription = decrease },
            contentPadding = PaddingValues(0.dp),
        ) {
            Text("-")
        }
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        OutlinedButton(
            onClick = { onChange(value + 1) },
            modifier = buttonSize.semantics { contentDescription = increase },
            contentPadding = PaddingValues(0.dp),
        ) {
            Text("+")
        }
    }
}

@Composable
private fun PreviewSection() {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel(stringResource(R.string.lab_preview_title))

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Swatch(stringResource(R.string.lab_swatch_primary), colors.primary, colors.onPrimary)
            Swatch(stringResource(R.string.lab_swatch_container), colors.primaryContainer, colors.onPrimaryContainer)
            Swatch(stringResource(R.string.lab_swatch_secondary), colors.secondaryContainer, colors.onSecondaryContainer)
            Swatch(stringResource(R.string.lab_swatch_tertiary), colors.tertiaryContainer, colors.onTertiaryContainer)
            Swatch(stringResource(R.string.lab_swatch_surface), colors.surfaceContainerHigh, colors.onSurface)
            Swatch(stringResource(R.string.lab_swatch_error), colors.errorContainer, colors.onErrorContainer)
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(onClick = {}) { Text(stringResource(R.string.lab_button_primary)) }
            FilledTonalButton(onClick = {}) { Text(stringResource(R.string.lab_button_tonal)) }
            OutlinedButton(onClick = {}) { Text(stringResource(R.string.lab_button_outlined)) }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.lab_card_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.lab_card_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        val extras = LocalYomiExtras.current
        StatusBar(
            label = stringResource(R.string.lab_bar_downloading),
            fraction = 0.6f,
            brush = Brush.horizontalGradient(listOf(extras.gradientStart, extras.gradientEnd)),
        )
        StatusBar(stringResource(R.string.lab_bar_done), 1f, SolidColor(extras.success))
        StatusBar(stringResource(R.string.lab_bar_paused), 0.4f, SolidColor(extras.warning))
        StatusBar(stringResource(R.string.lab_bar_queued), 0.2f, SolidColor(extras.queued))
        StatusBar(stringResource(R.string.lab_bar_failed), 0.3f, SolidColor(colors.error))
    }
}

@Composable
private fun Swatch(label: String, container: Color, content: Color) {
    Surface(
        color = container,
        contentColor = content,
        shape = MaterialTheme.shapes.medium,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun StatusBar(label: String, fraction: Float, brush: Brush) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(brush),
            )
        }
    }
}

@Composable
private fun ScreensSection(actions: ThemeLabActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(stringResource(R.string.lab_screens_title))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = actions::onOpenBuildInfo) {
                Text(stringResource(R.string.lab_open_build_info))
            }
            OutlinedButton(onClick = actions::onOpenAssets) {
                Text(stringResource(R.string.lab_open_assets))
            }
        }
    }
}

private val previewActions = object : ThemeLabActions {
    override fun onThemeMode(mode: ThemeMode) = Unit
    override fun onColorScheme(scheme: ColorSchemeId) = Unit
    override fun onPureBlack(enabled: Boolean) = Unit
    override fun onIncognito(enabled: Boolean) = Unit
    override fun onQueueCount(count: Int) = Unit
    override fun onNewEpisodeCount(count: Int) = Unit
    override fun onOpenBuildInfo() = Unit
    override fun onOpenAssets() = Unit
}

private fun previewState(display: DisplaySettings) = ThemeLabUiState(
    display = display,
    incognito = false,
    queueCount = 2,
    newEpisodeCount = 3,
    dynamicAvailable = true,
)

@Preview(showBackground = true, name = "Terang")
@Composable
private fun ThemeLabLightPreview() {
    val display = DisplaySettings(themeMode = ThemeMode.LIGHT)
    YomiTheme(display = display) {
        ThemeLabScreen(state = previewState(display), actions = previewActions)
    }
}

@Preview(showBackground = true, name = "Gelap hitam pekat")
@Composable
private fun ThemeLabPureBlackPreview() {
    val display = DisplaySettings(themeMode = ThemeMode.DARK, pureBlackDark = true)
    YomiTheme(display = display) {
        ThemeLabScreen(state = previewState(display), actions = previewActions)
    }
}
''')

add('app/src/main/java/id/yomi/app/ui/shell/MainShell.kt', r'''

package id.yomi.app.ui.shell

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.yomi.app.R
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.ThemeMode
import id.yomi.app.ui.theme.YomiTheme

/**
 * Cangkang aplikasi: banner Mode penyamaran (bila aktif), isi tab, dan navigasi bawah lima tab.
 * Isi tab diberikan lewat [content]; padding dari Scaffold harus dipasang oleh isi itu.
 */
@Composable
fun MainShell(
    state: ShellUiState,
    actions: ShellActions,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = { if (state.incognito) IncognitoBanner() },
        bottomBar = { MainNavigationBar(state = state, actions = actions) },
        content = content,
    )
}

@Composable
private fun IncognitoBanner() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
    ) {
        Text(
            text = stringResource(R.string.shell_incognito_banner),
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun MainNavigationBar(state: ShellUiState, actions: ShellActions) {
    NavigationBar {
        MainTab.entries.forEach { tab ->
            val selected = tab == state.tab
            val badge = when (tab) {
                MainTab.UPDATES -> state.newEpisodeCount
                MainTab.DOWNLOADS -> state.queueCount
                else -> 0
            }
            NavigationBarItem(
                selected = selected,
                onClick = { actions.onTab(tab) },
                icon = { TabIcon(tab = tab, selected = selected, badgeCount = badge) },
                label = { Text(stringResource(tab.labelRes())) },
                alwaysShowLabel = true,
            )
        }
    }
}

@Composable
private fun TabIcon(tab: MainTab, selected: Boolean, badgeCount: Int) {
    BadgedBox(
        badge = {
            if (badgeCount > 0) {
                Badge { Text(badgeText(badgeCount)) }
            }
        },
    ) {
        // Ikon dekoratif: label teks tab sudah dibaca oleh pembaca layar.
        Icon(imageVector = tab.icon(selected), contentDescription = null)
    }
}

@StringRes
private fun MainTab.labelRes(): Int = when (this) {
    MainTab.HOME -> R.string.tab_home
    MainTab.BROWSE -> R.string.tab_browse
    MainTab.UPDATES -> R.string.tab_updates
    MainTab.DOWNLOADS -> R.string.tab_downloads
    MainTab.HISTORY -> R.string.tab_history
}

private fun MainTab.icon(selected: Boolean): ImageVector = when (this) {
    MainTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    MainTab.BROWSE -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
    MainTab.UPDATES -> if (selected) Icons.Filled.NewReleases else Icons.Outlined.NewReleases
    MainTab.DOWNLOADS -> if (selected) Icons.Filled.Download else Icons.Outlined.Download
    MainTab.HISTORY -> if (selected) Icons.Filled.History else Icons.Outlined.History
}

@Preview(showBackground = true, name = "Terang")
@Composable
private fun MainShellPreview() {
    YomiTheme(display = DisplaySettings()) {
        MainShell(
            state = ShellUiState(tab = MainTab.HOME, queueCount = 2, newEpisodeCount = 120, incognito = true),
            actions = ShellActions {},
        ) { padding ->
            TabPlaceholder(title = "Home", stageLabel = "T4", modifier = Modifier.padding(padding))
        }
    }
}

@Preview(showBackground = true, name = "Gelap")
@Composable
private fun MainShellDarkPreview() {
    YomiTheme(display = DisplaySettings(themeMode = ThemeMode.DARK)) {
        MainShell(
            state = ShellUiState(tab = MainTab.DOWNLOADS, queueCount = 5, newEpisodeCount = 0, incognito = false),
            actions = ShellActions {},
        ) { padding ->
            TabPlaceholder(title = "Unduhan", stageLabel = "T7", modifier = Modifier.padding(padding))
        }
    }
}
''')

add('app/src/main/java/id/yomi/app/ui/shell/ShellModels.kt', r'''

package id.yomi.app.ui.shell

/** Lima tab navigasi bawah, urutan sama dengan dokumen serah terima. */
enum class MainTab { HOME, BROWSE, UPDATES, DOWNLOADS, HISTORY }

data class ShellUiState(
    val tab: MainTab,
    /** Jumlah antrean unduhan, ditampilkan sebagai lencana di tab Unduhan. 0 = sembunyikan. */
    val queueCount: Int,
    /** Jumlah episode baru, ditampilkan sebagai lencana di tab Diperbarui. 0 = sembunyikan. */
    val newEpisodeCount: Int,
    /** True bila Mode penyamaran aktif: banner tipis tampil di atas. */
    val incognito: Boolean,
)

fun interface ShellActions {
    fun onTab(tab: MainTab)
}

/** Teks lencana: angka biasa, "99+" bila lebih dari 99. */
fun badgeText(count: Int): String = if (count > 99) "99+" else count.toString()
''')

add('app/src/main/java/id/yomi/app/ui/shell/TabPlaceholder.kt', r'''

package id.yomi.app.ui.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.yomi.app.R

/** Isi sementara sebuah tab sampai layarnya dibuat di tahap yang bersangkutan. */
@Composable
fun TabPlaceholder(
    title: String,
    stageLabel: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.shell_placeholder_hint, stageLabel),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
''')

add('app/src/main/java/id/yomi/app/ui/theme/ColorMath.kt', r'''

package id.yomi.app.ui.theme

import kotlin.math.abs
import kotlin.math.pow

/**
 * Matematika warna murni (tanpa Compose) agar bisa dites di JVM.
 * Warna berupa ARGB Int, sama dengan konstruktor Color(Int).
 */
object ColorMath {
    /** 0xFF000000 sebagai Int. */
    private const val OPAQUE_ALPHA = -0x1000000

    /** HSL ke ARGB. [hue] 0..360, [saturation] dan [lightness] 0..1. */
    fun hslToArgb(hue: Float, saturation: Float, lightness: Float): Int {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val l = lightness.coerceIn(0f, 1f)
        val chroma = (1f - abs(2f * l - 1f)) * s
        val x = chroma * (1f - abs((h / 60f) % 2f - 1f))
        val m = l - chroma / 2f
        val (r, g, b) = when {
            h < 60f -> Triple(chroma, x, 0f)
            h < 120f -> Triple(x, chroma, 0f)
            h < 180f -> Triple(0f, chroma, x)
            h < 240f -> Triple(0f, x, chroma)
            h < 300f -> Triple(x, 0f, chroma)
            else -> Triple(chroma, 0f, x)
        }
        return OPAQUE_ALPHA or
            (channel(r + m) shl 16) or
            (channel(g + m) shl 8) or
            channel(b + m)
    }

    private fun channel(value: Float): Int = (value * 255f + 0.5f).toInt().coerceIn(0, 255)

    /** Luminans relatif menurut WCAG 2.x (0 = hitam, 1 = putih). */
    fun relativeLuminance(argb: Int): Double {
        val r = linear((argb shr 16) and 0xFF)
        val g = linear((argb shr 8) and 0xFF)
        val b = linear(argb and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun linear(channel: Int): Double {
        val v = channel / 255.0
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }

    /** Rasio kontras WCAG antara dua warna, 1.0 sampai 21.0. */
    fun contrastRatio(first: Int, second: Int): Double {
        val a = relativeLuminance(first)
        val b = relativeLuminance(second)
        val lighter = maxOf(a, b)
        val darker = minOf(a, b)
        return (lighter + 0.05) / (darker + 0.05)
    }
}
''')

add('app/src/main/java/id/yomi/app/ui/theme/ThemeLogic.kt', r'''

package id.yomi.app.ui.theme

import id.yomi.app.contract.ColorSchemeId
import id.yomi.app.contract.ThemeMode

/** Logika tema yang murni, dipisah dari Compose agar bisa dites. */

/** Apakah tampilan harus gelap, mengingat pilihan pengguna dan keadaan sistem. */
fun ThemeMode.resolveDark(systemDark: Boolean): Boolean = when (this) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/** Warna dinamis hanya ada di Android 12 (API 31) ke atas. */
fun isDynamicColorAvailable(sdkInt: Int): Boolean = sdkInt >= 31

/** Skema yang benar-benar dipakai: bila Dinamis dipilih tetapi tidak tersedia, jatuh ke Yomi. */
fun effectiveColorScheme(requested: ColorSchemeId, dynamicAvailable: Boolean): ColorSchemeId =
    if (requested == ColorSchemeId.DYNAMIC && !dynamicAvailable) ColorSchemeId.YOMI else requested
''')

add('app/src/main/java/id/yomi/app/ui/theme/YomiExtras.kt', r'''

package id.yomi.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import id.yomi.app.contract.ColorSchemeId

/**
 * Warna tambahan di luar Material 3, dipakai bar progres unduhan:
 * gradasi (mengunduh), hijau (selesai), kuning (dijeda), abu-abu (antre). Merah (gagal) memakai warna galat.
 */
@Immutable
data class YomiExtraColors(
    val gradientStart: Color,
    val gradientEnd: Color,
    val success: Color,
    val warning: Color,
    val queued: Color,
)

val LocalYomiExtras = staticCompositionLocalOf {
    YomiExtraColors(
        gradientStart = Color(0xFF3D6BFF),
        gradientEnd = Color(0xFF8B4DFF),
        success = Color(0xFF2E9B57),
        warning = Color(0xFFE0A800),
        queued = Color(0xFF8A8F98),
    )
}

/** Skema Yomi memakai gradasi biru ke ungu tetap, skema lain memakai warna utama ke warna tersier. */
fun yomiExtrasFor(scheme: ColorSchemeId, dark: Boolean, colors: ColorScheme): YomiExtraColors {
    val start = if (scheme == ColorSchemeId.YOMI) Color(0xFF3D6BFF) else colors.primary
    val end = if (scheme == ColorSchemeId.YOMI) Color(0xFF8B4DFF) else colors.tertiary
    return YomiExtraColors(
        gradientStart = start,
        gradientEnd = end,
        success = Color(ColorMath.hslToArgb(140f, 0.55f, if (dark) 0.62f else 0.32f)),
        warning = Color(ColorMath.hslToArgb(45f, 0.95f, if (dark) 0.60f else 0.42f)),
        queued = colors.outline,
    )
}
''')

add('app/src/main/java/id/yomi/app/ui/theme/YomiPalettes.kt', r'''

package id.yomi.app.ui.theme

import id.yomi.app.contract.ColorSchemeId

/** Bahan satu skema warna: warna utama, sekunder, tersier, dan saturasi permukaan. */
data class PaletteSpec(
    val hue: Float,
    val saturation: Float,
    val secondaryHue: Float,
    val secondarySaturation: Float,
    val tertiaryHue: Float,
    val tertiarySaturation: Float,
    /** Saturasi latar dan kartu. 0 = abu murni. */
    val surfaceSaturation: Float,
)

/** Hasil olah palet: semua warna ARGB Int, belum terikat Compose. */
data class ToneSet(
    val primary: Int,
    val onPrimary: Int,
    val primaryContainer: Int,
    val onPrimaryContainer: Int,
    val secondary: Int,
    val onSecondary: Int,
    val secondaryContainer: Int,
    val onSecondaryContainer: Int,
    val tertiary: Int,
    val onTertiary: Int,
    val tertiaryContainer: Int,
    val onTertiaryContainer: Int,
    val background: Int,
    val onBackground: Int,
    val surface: Int,
    val onSurface: Int,
    val surfaceVariant: Int,
    val onSurfaceVariant: Int,
    val outline: Int,
    val outlineVariant: Int,
    val surfaceContainerLowest: Int,
    val surfaceContainerLow: Int,
    val surfaceContainer: Int,
    val surfaceContainerHigh: Int,
    val surfaceContainerHighest: Int,
    val inverseSurface: Int,
    val inverseOnSurface: Int,
    val inversePrimary: Int,
)

/**
 * Membuat palet dari satu warna dasar dengan rumus HSL sederhana, lalu menyetel kecerahan
 * otomatis sampai kontras teks terhadap latarnya aman (minimal 4,5 untuk pasangan utama).
 * Ini preset awal: boleh diganti pemilik proyek tanpa menyentuh layar mana pun.
 */
object YomiPalettes {
    private const val WHITE = -0x1
    private const val BLACK = -0x1000000

    private val YOMI = PaletteSpec(228f, 0.75f, 232f, 0.25f, 272f, 0.60f, 0.14f)
    private val GREEN = PaletteSpec(140f, 0.55f, 150f, 0.20f, 180f, 0.40f, 0.12f)
    private val ORANGE = PaletteSpec(22f, 0.85f, 28f, 0.25f, 45f, 0.60f, 0.14f)
    private val PINK = PaletteSpec(330f, 0.65f, 335f, 0.25f, 290f, 0.45f, 0.14f)
    private val TEAL = PaletteSpec(180f, 0.70f, 185f, 0.25f, 215f, 0.45f, 0.12f)
    private val MONOCHROME = PaletteSpec(0f, 0f, 0f, 0f, 0f, 0f, 0f)

    /** DYNAMIC tidak punya bahan sendiri (warnanya dari wallpaper), jatuh ke Yomi sebagai cadangan. */
    fun specFor(id: ColorSchemeId): PaletteSpec = when (id) {
        ColorSchemeId.DYNAMIC, ColorSchemeId.YOMI -> YOMI
        ColorSchemeId.GREEN -> GREEN
        ColorSchemeId.ORANGE -> ORANGE
        ColorSchemeId.PINK -> PINK
        ColorSchemeId.TEAL -> TEAL
        ColorSchemeId.MONOCHROME -> MONOCHROME
    }

    fun tonesFor(id: ColorSchemeId, dark: Boolean, pureBlack: Boolean = false): ToneSet =
        tones(specFor(id), dark, pureBlack)

    fun tones(spec: PaletteSpec, dark: Boolean, pureBlack: Boolean = false): ToneSet {
        val set = if (dark) darkTones(spec) else lightTones(spec)
        return if (dark && pureBlack) blackened(set) else set
    }

    private class Accent(val main: Int, val onMain: Int, val container: Int, val onContainer: Int)

    private fun hsl(h: Float, s: Float, l: Float): Int = ColorMath.hslToArgb(h, s, l)

    /** Menggeser kecerahan [startLightness] selangkah demi selangkah sampai kontras terhadap [foreground] cukup. */
    private fun adjustedTone(
        hue: Float,
        saturation: Float,
        startLightness: Float,
        step: Float,
        foreground: Int,
        minRatio: Double,
        limit: Float,
    ): Int {
        var lightness = startLightness
        while (ColorMath.contrastRatio(foreground, hsl(hue, saturation, lightness)) < minRatio) {
            val next = lightness + step
            val beyond = if (step < 0f) next < limit else next > limit
            if (beyond) break
            lightness = next
        }
        return hsl(hue, saturation, lightness)
    }

    private fun accent(hue: Float, saturation: Float, dark: Boolean): Accent =
        if (!dark) {
            val main = adjustedTone(hue, saturation, 0.40f, -0.01f, WHITE, 4.8, 0.20f)
            Accent(main, WHITE, hsl(hue, saturation, 0.90f), hsl(hue, saturation, 0.14f))
        } else {
            val onMain = hsl(hue, saturation, 0.15f)
            val main = adjustedTone(hue, saturation, 0.80f, 0.01f, onMain, 4.8, 0.95f)
            val onContainer = hsl(hue, saturation, 0.90f)
            val container = adjustedTone(hue, saturation, 0.30f, -0.01f, onContainer, 5.0, 0.12f)
            Accent(main, onMain, container, onContainer)
        }

    private fun lightTones(spec: PaletteSpec): ToneSet {
        val h = spec.hue
        val ss = spec.surfaceSaturation
        val p = accent(spec.hue, spec.saturation, false)
        val s = accent(spec.secondaryHue, spec.secondarySaturation, false)
        val t = accent(spec.tertiaryHue, spec.tertiarySaturation, false)
        val background = hsl(h, ss, 0.98f)
        val onBackground = hsl(h, ss * 0.7f, 0.10f)
        return ToneSet(
            primary = p.main,
            onPrimary = p.onMain,
            primaryContainer = p.container,
            onPrimaryContainer = p.onContainer,
            secondary = s.main,
            onSecondary = s.onMain,
            secondaryContainer = s.container,
            onSecondaryContainer = s.onContainer,
            tertiary = t.main,
            onTertiary = t.onMain,
            tertiaryContainer = t.container,
            onTertiaryContainer = t.onContainer,
            background = background,
            onBackground = onBackground,
            surface = background,
            onSurface = onBackground,
            surfaceVariant = hsl(h, ss, 0.90f),
            onSurfaceVariant = hsl(h, ss * 0.6f, 0.30f),
            outline = hsl(h, ss * 0.4f, 0.48f),
            outlineVariant = hsl(h, ss * 0.5f, 0.80f),
            surfaceContainerLowest = hsl(h, ss, 1.00f),
            surfaceContainerLow = hsl(h, ss, 0.96f),
            surfaceContainer = hsl(h, ss, 0.94f),
            surfaceContainerHigh = hsl(h, ss, 0.92f),
            surfaceContainerHighest = hsl(h, ss, 0.90f),
            inverseSurface = hsl(h, ss * 0.7f, 0.20f),
            inverseOnSurface = hsl(h, ss * 0.3f, 0.95f),
            inversePrimary = hsl(spec.hue, spec.saturation, 0.80f),
        )
    }

    private fun darkTones(spec: PaletteSpec): ToneSet {
        val h = spec.hue
        val ss = spec.surfaceSaturation
        val p = accent(spec.hue, spec.saturation, true)
        val s = accent(spec.secondaryHue, spec.secondarySaturation, true)
        val t = accent(spec.tertiaryHue, spec.tertiarySaturation, true)
        val background = hsl(h, ss * 0.8f, 0.08f)
        val onBackground = hsl(h, ss * 0.3f, 0.90f)
        return ToneSet(
            primary = p.main,
            onPrimary = p.onMain,
            primaryContainer = p.container,
            onPrimaryContainer = p.onContainer,
            secondary = s.main,
            onSecondary = s.onMain,
            secondaryContainer = s.container,
            onSecondaryContainer = s.onContainer,
            tertiary = t.main,
            onTertiary = t.onMain,
            tertiaryContainer = t.container,
            onTertiaryContainer = t.onContainer,
            background = background,
            onBackground = onBackground,
            surface = background,
            onSurface = onBackground,
            surfaceVariant = hsl(h, ss * 0.7f, 0.25f),
            onSurfaceVariant = hsl(h, ss * 0.3f, 0.78f),
            outline = hsl(h, ss * 0.4f, 0.60f),
            outlineVariant = hsl(h, ss * 0.7f, 0.30f),
            surfaceContainerLowest = hsl(h, ss * 0.8f, 0.06f),
            surfaceContainerLow = hsl(h, ss * 0.8f, 0.10f),
            surfaceContainer = hsl(h, ss * 0.8f, 0.12f),
            surfaceContainerHigh = hsl(h, ss * 0.8f, 0.17f),
            surfaceContainerHighest = hsl(h, ss * 0.8f, 0.22f),
            inverseSurface = hsl(h, ss * 0.3f, 0.90f),
            inverseOnSurface = hsl(h, ss * 0.5f, 0.15f),
            inversePrimary = hsl(spec.hue, spec.saturation, 0.40f),
        )
    }

    /** Mode gelap hitam pekat: latar hitam murni, kartu sedikit lebih terang agar tetap terbaca. */
    private fun blackened(set: ToneSet): ToneSet = set.copy(
        background = BLACK,
        surface = BLACK,
        surfaceContainerLowest = BLACK,
        surfaceContainerLow = hsl(0f, 0f, 0.05f),
        surfaceContainer = hsl(0f, 0f, 0.08f),
        surfaceContainerHigh = hsl(0f, 0f, 0.11f),
        surfaceContainerHighest = hsl(0f, 0f, 0.14f),
    )
}
''')

add('app/src/main/java/id/yomi/app/ui/theme/YomiTheme.kt', r'''

package id.yomi.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import id.yomi.app.contract.ColorSchemeId
import id.yomi.app.contract.DisplaySettings

/** Sudut membulat sesuai arah visual (kartu dan lembar lebih bulat dari bawaan). */
val YomiShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Tema aplikasi. Membaca [DisplaySettings] dari kontrak: mode (Sistem, Terang, Gelap),
 * skema warna, dan sakelar gelap hitam pekat.
 */
@Composable
fun YomiTheme(
    display: DisplaySettings,
    content: @Composable () -> Unit,
) {
    val dark = display.themeMode.resolveDark(isSystemInDarkTheme())
    val context = LocalContext.current
    val scheme = effectiveColorScheme(display.colorScheme, isDynamicColorAvailable(Build.VERSION.SDK_INT))
    val pureBlack = dark && display.pureBlackDark

    val colors: ColorScheme = if (scheme == ColorSchemeId.DYNAMIC) {
        val base = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (pureBlack) base.copy(background = Color.Black, surface = Color.Black) else base
    } else {
        YomiPalettes.tonesFor(scheme, dark, pureBlack).toColorScheme(dark)
    }
    val extras = yomiExtrasFor(scheme, dark, colors)

    // Ikon bilah status dan navigasi mengikuti tema aplikasi, bukan tema sistem.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }

    CompositionLocalProvider(LocalYomiExtras provides extras) {
        MaterialTheme(
            colorScheme = colors,
            shapes = YomiShapes,
            content = content,
        )
    }
}

private fun ToneSet.toColorScheme(dark: Boolean): ColorScheme =
    if (dark) {
        darkColorScheme(
            primary = Color(primary),
            onPrimary = Color(onPrimary),
            primaryContainer = Color(primaryContainer),
            onPrimaryContainer = Color(onPrimaryContainer),
            inversePrimary = Color(inversePrimary),
            secondary = Color(secondary),
            onSecondary = Color(onSecondary),
            secondaryContainer = Color(secondaryContainer),
            onSecondaryContainer = Color(onSecondaryContainer),
            tertiary = Color(tertiary),
            onTertiary = Color(onTertiary),
            tertiaryContainer = Color(tertiaryContainer),
            onTertiaryContainer = Color(onTertiaryContainer),
            background = Color(background),
            onBackground = Color(onBackground),
            surface = Color(surface),
            onSurface = Color(onSurface),
            surfaceVariant = Color(surfaceVariant),
            onSurfaceVariant = Color(onSurfaceVariant),
            inverseSurface = Color(inverseSurface),
            inverseOnSurface = Color(inverseOnSurface),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),
            outline = Color(outline),
            outlineVariant = Color(outlineVariant),
            surfaceDim = Color(background),
            surfaceBright = Color(surfaceContainerHighest),
            surfaceContainerLowest = Color(surfaceContainerLowest),
            surfaceContainerLow = Color(surfaceContainerLow),
            surfaceContainer = Color(surfaceContainer),
            surfaceContainerHigh = Color(surfaceContainerHigh),
            surfaceContainerHighest = Color(surfaceContainerHighest),
        )
    } else {
        lightColorScheme(
            primary = Color(primary),
            onPrimary = Color(onPrimary),
            primaryContainer = Color(primaryContainer),
            onPrimaryContainer = Color(onPrimaryContainer),
            inversePrimary = Color(inversePrimary),
            secondary = Color(secondary),
            onSecondary = Color(onSecondary),
            secondaryContainer = Color(secondaryContainer),
            onSecondaryContainer = Color(onSecondaryContainer),
            tertiary = Color(tertiary),
            onTertiary = Color(onTertiary),
            tertiaryContainer = Color(tertiaryContainer),
            onTertiaryContainer = Color(onTertiaryContainer),
            background = Color(background),
            onBackground = Color(onBackground),
            surface = Color(surface),
            onSurface = Color(onSurface),
            surfaceVariant = Color(surfaceVariant),
            onSurfaceVariant = Color(onSurfaceVariant),
            inverseSurface = Color(inverseSurface),
            inverseOnSurface = Color(inverseOnSurface),
            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),
            outline = Color(outline),
            outlineVariant = Color(outlineVariant),
            surfaceDim = Color(surfaceContainerHighest),
            surfaceBright = Color(background),
            surfaceContainerLowest = Color(surfaceContainerLowest),
            surfaceContainerLow = Color(surfaceContainerLow),
            surfaceContainer = Color(surfaceContainer),
            surfaceContainerHigh = Color(surfaceContainerHigh),
            surfaceContainerHighest = Color(surfaceContainerHighest),
        )
    }
''')

add('app/src/main/res/values/strings.xml', r'''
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
    <!-- Cangkang dan tab (T2) -->
    <string name="tab_home">Home</string>
    <string name="tab_browse">Jelajahi</string>
    <string name="tab_updates">Diperbarui</string>
    <string name="tab_downloads">Unduhan</string>
    <string name="tab_history">Riwayat</string>
    <string name="shell_incognito_banner">Mode penyamaran aktif</string>
    <string name="shell_placeholder_hint">Layar ini diisi di tahap %1$s.</string>

    <!-- Tema (T2) -->
    <string name="theme_mode_system">Sistem</string>
    <string name="theme_mode_light">Terang</string>
    <string name="theme_mode_dark">Gelap</string>
    <string name="scheme_dynamic">Dinamis</string>
    <string name="scheme_yomi">Yomi</string>
    <string name="scheme_green">Hijau</string>
    <string name="scheme_orange">Oranye</string>
    <string name="scheme_pink">Merah muda</string>
    <string name="scheme_teal">Biru laut</string>
    <string name="scheme_monochrome">Monokrom</string>

    <!-- Lab tema (T2, sementara) -->
    <string name="lab_title">Lab tema (sementara)</string>
    <string name="lab_theme_title">Tema</string>
    <string name="lab_mode_title">Mode</string>
    <string name="lab_scheme_title">Skema warna</string>
    <string name="lab_dynamic_unavailable">Warna dinamis butuh Android 12 ke atas.</string>
    <string name="lab_pure_black">Gelap hitam pekat</string>
    <string name="lab_shell_title">Cangkang</string>
    <string name="lab_incognito">Mode penyamaran</string>
    <string name="lab_queue_count">Antrean unduhan (lencana Unduhan)</string>
    <string name="lab_new_count">Episode baru (lencana Diperbarui)</string>
    <string name="lab_decrease">Kurangi</string>
    <string name="lab_increase">Tambah</string>
    <string name="lab_preview_title">Pratinjau warna</string>
    <string name="lab_swatch_primary">Utama</string>
    <string name="lab_swatch_container">Wadah utama</string>
    <string name="lab_swatch_secondary">Sekunder</string>
    <string name="lab_swatch_tertiary">Tersier</string>
    <string name="lab_swatch_surface">Permukaan</string>
    <string name="lab_swatch_error">Galat</string>
    <string name="lab_button_primary">Tombol utama</string>
    <string name="lab_button_tonal">Tonal</string>
    <string name="lab_button_outlined">Garis tepi</string>
    <string name="lab_card_title">Contoh kartu</string>
    <string name="lab_card_body">Teks isi kartu untuk memeriksa keterbacaan di tiap skema warna.</string>
    <string name="lab_bar_downloading">Mengunduh (gradasi)</string>
    <string name="lab_bar_done">Selesai</string>
    <string name="lab_bar_paused">Dijeda</string>
    <string name="lab_bar_queued">Antre</string>
    <string name="lab_bar_failed">Gagal</string>
    <string name="lab_screens_title">Layar debug</string>
    <string name="lab_open_build_info">Info build</string>
    <string name="lab_open_assets">Aset uji</string>
</resources>
''')

add('app/src/test/java/id/yomi/app/ui/shell/ShellModelsTest.kt', r'''

package id.yomi.app.ui.shell

import org.junit.Assert.assertEquals
import org.junit.Test

class ShellModelsTest {

    @Test
    fun badgeText_angkaBiasa() {
        assertEquals("1", badgeText(1))
        assertEquals("99", badgeText(99))
    }

    @Test
    fun badgeText_lebihDariSembilanPuluhSembilan() {
        assertEquals("99+", badgeText(100))
        assertEquals("99+", badgeText(1234))
    }

    @Test
    fun mainTab_limaTabDenganUrutanSesuaiSerahTerima() {
        assertEquals(
            listOf(MainTab.HOME, MainTab.BROWSE, MainTab.UPDATES, MainTab.DOWNLOADS, MainTab.HISTORY),
            MainTab.entries.toList(),
        )
    }
}
''')

add('app/src/test/java/id/yomi/app/ui/theme/ColorMathTest.kt', r'''

package id.yomi.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorMathTest {

    @Test
    fun hslToArgb_warnaPokok() {
        assertEquals(0xFFFF0000.toInt(), ColorMath.hslToArgb(0f, 1f, 0.5f))
        assertEquals(0xFF00FF00.toInt(), ColorMath.hslToArgb(120f, 1f, 0.5f))
        assertEquals(0xFF0000FF.toInt(), ColorMath.hslToArgb(240f, 1f, 0.5f))
    }

    @Test
    fun hslToArgb_hitamPutihDanAbu() {
        assertEquals(0xFF000000.toInt(), ColorMath.hslToArgb(0f, 0f, 0f))
        assertEquals(0xFFFFFFFF.toInt(), ColorMath.hslToArgb(0f, 0f, 1f))
        assertEquals(0xFF808080.toInt(), ColorMath.hslToArgb(200f, 0f, 0.5f))
    }

    @Test
    fun hslToArgb_hueDinormalkan() {
        assertEquals(ColorMath.hslToArgb(30f, 0.8f, 0.4f), ColorMath.hslToArgb(390f, 0.8f, 0.4f))
        assertEquals(ColorMath.hslToArgb(330f, 0.8f, 0.4f), ColorMath.hslToArgb(-30f, 0.8f, 0.4f))
    }

    @Test
    fun contrastRatio_hitamTerhadapPutihDua21() {
        val ratio = ColorMath.contrastRatio(0xFF000000.toInt(), 0xFFFFFFFF.toInt())
        assertEquals(21.0, ratio, 0.01)
    }

    @Test
    fun contrastRatio_simetrisDanSatuUntukWarnaSama() {
        val a = 0xFF3D6BFF.toInt()
        val b = 0xFFF0F0F0.toInt()
        assertEquals(ColorMath.contrastRatio(a, b), ColorMath.contrastRatio(b, a), 1e-9)
        assertEquals(1.0, ColorMath.contrastRatio(a, a), 1e-9)
        assertTrue(ColorMath.contrastRatio(a, b) > 1.0)
    }
}
''')

add('app/src/test/java/id/yomi/app/ui/theme/ThemeLogicTest.kt', r'''

package id.yomi.app.ui.theme

import id.yomi.app.contract.ColorSchemeId
import id.yomi.app.contract.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeLogicTest {

    @Test
    fun resolveDark_modeSistemMengikutiSistem() {
        assertTrue(ThemeMode.SYSTEM.resolveDark(systemDark = true))
        assertFalse(ThemeMode.SYSTEM.resolveDark(systemDark = false))
    }

    @Test
    fun resolveDark_modeTerangDanGelapMengabaikanSistem() {
        assertFalse(ThemeMode.LIGHT.resolveDark(systemDark = true))
        assertTrue(ThemeMode.DARK.resolveDark(systemDark = false))
    }

    @Test
    fun isDynamicColorAvailable_mulaiAndroid12() {
        assertFalse(isDynamicColorAvailable(30))
        assertTrue(isDynamicColorAvailable(31))
        assertTrue(isDynamicColorAvailable(34))
    }

    @Test
    fun effectiveColorScheme_dinamisJatuhKeYomiBilaTidakTersedia() {
        assertEquals(ColorSchemeId.YOMI, effectiveColorScheme(ColorSchemeId.DYNAMIC, dynamicAvailable = false))
        assertEquals(ColorSchemeId.DYNAMIC, effectiveColorScheme(ColorSchemeId.DYNAMIC, dynamicAvailable = true))
    }

    @Test
    fun effectiveColorScheme_skemaLainTidakBerubah() {
        for (scheme in ColorSchemeId.entries.filter { it != ColorSchemeId.DYNAMIC }) {
            assertEquals(scheme, effectiveColorScheme(scheme, dynamicAvailable = false))
        }
    }
}
''')

add('app/src/test/java/id/yomi/app/ui/theme/YomiPalettesTest.kt', r'''

package id.yomi.app.ui.theme

import id.yomi.app.contract.ColorSchemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YomiPalettesTest {

    private val schemes = ColorSchemeId.entries.filter { it != ColorSchemeId.DYNAMIC }

    private fun assertContrast(name: String, foreground: Int, background: Int, minimum: Double) {
        val ratio = ColorMath.contrastRatio(foreground, background)
        assertTrue("$name: kontras $ratio di bawah $minimum", ratio >= minimum)
    }

    @Test
    fun semuaSkema_pasanganTeksMemenuhiKontras() {
        for (scheme in schemes) {
            for (dark in listOf(false, true)) {
                val t = YomiPalettes.tonesFor(scheme, dark)
                val tag = "$scheme dark=$dark"
                assertContrast("$tag onPrimary", t.onPrimary, t.primary, 4.5)
                assertContrast("$tag onPrimaryContainer", t.onPrimaryContainer, t.primaryContainer, 4.5)
                assertContrast("$tag onSecondary", t.onSecondary, t.secondary, 4.5)
                assertContrast("$tag onSecondaryContainer", t.onSecondaryContainer, t.secondaryContainer, 4.5)
                assertContrast("$tag onTertiary", t.onTertiary, t.tertiary, 4.5)
                assertContrast("$tag onTertiaryContainer", t.onTertiaryContainer, t.tertiaryContainer, 4.5)
                assertContrast("$tag onBackground", t.onBackground, t.background, 4.5)
                assertContrast("$tag onSurface", t.onSurface, t.surface, 4.5)
                assertContrast("$tag onSurfaceVariant", t.onSurfaceVariant, t.surfaceVariant, 4.5)
                assertContrast("$tag inverse", t.inverseOnSurface, t.inverseSurface, 4.5)
                assertContrast("$tag onSurface di kartu", t.onSurface, t.surfaceContainerHighest, 4.5)
                assertContrast("$tag outline", t.outline, t.background, 3.0)
            }
        }
    }

    @Test
    fun gelapHitamPekat_latarHitamDanKartuTetapTerbaca() {
        for (scheme in schemes) {
            val t = YomiPalettes.tonesFor(scheme, dark = true, pureBlack = true)
            assertEquals(0xFF000000.toInt(), t.background)
            assertEquals(0xFF000000.toInt(), t.surface)
            assertNotEquals(t.background, t.surfaceContainerHigh)
            assertContrast("$scheme onSurface hitam pekat", t.onSurface, t.surfaceContainerHighest, 4.5)
        }
    }

    @Test
    fun hitamPekat_tidakBerlakuDiModeTerang() {
        val normal = YomiPalettes.tonesFor(ColorSchemeId.YOMI, dark = false)
        val flagged = YomiPalettes.tonesFor(ColorSchemeId.YOMI, dark = false, pureBlack = true)
        assertEquals(normal, flagged)
    }

    @Test
    fun monokrom_semuaWarnaAbuAbu() {
        for (dark in listOf(false, true)) {
            val t = YomiPalettes.tonesFor(ColorSchemeId.MONOCHROME, dark)
            for (color in listOf(t.primary, t.secondary, t.tertiary, t.background, t.surfaceVariant)) {
                val r = (color shr 16) and 0xFF
                val g = (color shr 8) and 0xFF
                val b = color and 0xFF
                assertTrue("monokrom harus abu-abu: $r,$g,$b", r == g && g == b)
            }
        }
    }

    @Test
    fun skemaBerbedaMenghasilkanWarnaUtamaBerbeda() {
        val primaries = schemes.map { YomiPalettes.tonesFor(it, dark = false).primary }.toSet()
        assertEquals(schemes.size, primaries.size)
    }

    @Test
    fun dynamicMemakaiBahanYomiSebagaiCadangan() {
        assertEquals(
            YomiPalettes.tonesFor(ColorSchemeId.YOMI, dark = true),
            YomiPalettes.tonesFor(ColorSchemeId.DYNAMIC, dark = true),
        )
    }
}
''')

add('scripts/fetch_test_assets.py', r'''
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
''')



def main():
    parser = argparse.ArgumentParser(description="Scaffold %s proyek yomi-ui" % STAGE)
    parser.add_argument("--out", default=".", help="Folder repo yomi-ui (bawaan: folder sekarang)")
    parser.add_argument("--dry-run", action="store_true", help="Hanya tampilkan rencana, tidak menulis")
    args = parser.parse_args()

    root = pathlib.Path(args.out).resolve()
    print("Tujuan: %s" % root)
    if not (root / "app" / "build.gradle.kts").exists():
        print("PERINGATAN: app/build.gradle.kts belum ada. Jalankan scaffold T0 dan T1 dulu dan pastikan lolos.")
    if not (root / "scripts" / "fetch_test_assets.py").exists():
        print("PERINGATAN: scripts/fetch_test_assets.py belum ada. Jalankan scaffold T1 dulu.")

    created, updated = 0, 0
    for rel, content in sorted(FILES.items()):
        target = root / rel
        exists = target.exists()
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
    print("\nSelesai%s: %d dibuat, %d diperbarui." % (mode, created, updated))
    if not args.dry_run:
        print("\nLangkah berikutnya:")
        print("  1. git add . && git commit -m \"%s: tema dan cangkang\" && git push" % STAGE)
        print("  2. Tab Actions: tunggu ui-build hijau. Tabel aset di ringkasan job harus menunjukkan video = stream.")
        print("  3. Pasang APK dan jalankan daftar cek T2.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
