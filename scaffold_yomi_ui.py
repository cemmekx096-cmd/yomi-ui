#!/usr/bin/env python3
"""
scaffold_yomi_ui.py  --  Tahap T0 proyek yomi-ui

Membuat seluruh folder dan berkas T0 (proyek Gradle, workflow GitHub Actions,
layar info build, satu unit test). Hanya memakai pustaka standar Python.

Pemakaian (jalankan dari folder repo yomi-ui yang masih kosong):
    python scaffold_yomi_ui.py
    python scaffold_yomi_ui.py --dry-run          # hanya tampilkan rencana
    python scaffold_yomi_ui.py --out ../yomi-ui   # tulis ke folder lain
    python scaffold_yomi_ui.py --force            # TIMPA berkas yang sudah ada

Bawaan: berkas yang sudah ada DILEWATI (aman diulang). --force menimpa.
"""

import argparse
import pathlib
import sys

STAGE = "T0"
FILES = {}


def add(path, content):
    FILES[path] = content.lstrip("\n")


# --------------------------------------------------------------------------
# Gradle: root
# --------------------------------------------------------------------------
add("settings.gradle.kts", r'''
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "yomi-ui"
include(":app")
''')

add("build.gradle.kts", r'''
// Versi plugin dicek dari dokumentasi resmi Android (AGP 8.13.2, Gradle 8.13, Kotlin 2.2.21).
plugins {
    id("com.android.application") version "8.13.2" apply false
    id("org.jetbrains.kotlin.android") version "2.2.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21" apply false
}
''')

add("gradle.properties", r'''
org.gradle.jvmargs=-Xmx3g -Dfile.encoding=UTF-8
org.gradle.parallel=true
org.gradle.caching=true
android.useAndroidX=true
android.nonTransitiveRClass=true
kotlin.code.style=official
''')

add(".gitignore", r'''
# Gradle dan build
.gradle/
build/
local.properties

# IDE
.idea/
*.iml

# Rahasia dan hasil unduhan workflow (jangan di-commit)
app/debug.keystore
app/src/main/assets/testassets/

# OS
.DS_Store
''')

# --------------------------------------------------------------------------
# Gradle: modul app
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

        buildConfigField("String", "STAGE", "\"T0\"")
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

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
''')

# --------------------------------------------------------------------------
# Manifest dan resource
# --------------------------------------------------------------------------
add("app/src/main/AndroidManifest.xml", r'''
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <application
        android:allowBackup="false"
        android:icon="@drawable/ic_launcher"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.YomiUi">

        <activity
            android:name=".ui.UiActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

    </application>

</manifest>
''')

add("app/src/main/res/values/strings.xml", r'''
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Yomi UI</string>

    <!-- Layar info build (T0) -->
    <string name="build_info_title">Info build</string>
    <string name="build_info_stage">Tahap</string>
    <string name="build_info_version">Versi</string>
    <string name="build_info_app_id">ID aplikasi</string>
    <string name="build_info_commit">Commit</string>
    <string name="build_info_time">Waktu build</string>
    <string name="build_info_local_build">build lokal</string>
    <string name="build_info_hint">Kalau layar ini muncul, jalur build sudah beres. Pastikan angka commit sama dengan yang di GitHub, lalu lanjut ke tahap berikutnya.</string>
</resources>
''')

add("app/src/main/res/values/themes.xml", r'''
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!-- Tema jendela saja. Warna layar diatur Compose (tema Material 3 dibuat di T2). -->
    <style name="Theme.YomiUi" parent="android:Theme.Material.NoActionBar" />
</resources>
''')

add("app/src/main/res/drawable/ic_launcher.xml", r'''
<?xml version="1.0" encoding="utf-8"?>
<!-- Ikon sementara: latar gradien biru ke ungu dengan segitiga putar. Diganti nanti. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:endX="108"
                android:endY="108"
                android:startX="0"
                android:startY="0"
                android:type="linear">
                <item
                    android:color="#FF3D6BFF"
                    android:offset="0" />
                <item
                    android:color="#FF8B4DFF"
                    android:offset="1" />
            </gradient>
        </aapt:attr>
    </path>
    <path
        android:fillColor="#FFFFFFFF"
        android:pathData="M42,32L78,54L42,76z" />
</vector>
''')

# --------------------------------------------------------------------------
# Kotlin
# --------------------------------------------------------------------------
add("app/src/main/java/id/yomi/app/ui/UiActivity.kt", r'''
package id.yomi.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import id.yomi.app.BuildConfig
import id.yomi.app.ui.debug.BuildInfoScreen
import id.yomi.app.ui.debug.BuildInfoUiState

/**
 * Pintu masuk APK UI. T0: hanya menampilkan layar info build.
 * Tema Material 3 yang sebenarnya (tujuh skema warna) dibuat di tahap T2.
 */
class UiActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = colors) {
                BuildInfoScreen(state = buildInfoFromBuildConfig())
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

add("app/src/main/java/id/yomi/app/ui/debug/BuildInfoUiState.kt", r'''
package id.yomi.app.ui.debug

/** Data untuk layar info build. Murni Kotlin supaya bisa dites tanpa perangkat. */
data class BuildInfoUiState(
    val stage: String,
    val versionName: String,
    val applicationId: String,
    val gitSha: String,
    val buildTime: String,
) {
    /** True bila APK dibuild di komputer sendiri, bukan lewat workflow. */
    val isLocalBuild: Boolean
        get() = gitSha == LOCAL

    /** Tujuh karakter pertama commit, sama seperti tampilan di GitHub. */
    val shortSha: String
        get() = if (gitSha.length > SHORT_SHA_LENGTH) gitSha.take(SHORT_SHA_LENGTH) else gitSha

    companion object {
        const val LOCAL = "lokal"
        private const val SHORT_SHA_LENGTH = 7
    }
}
''')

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.yomi.app.R

/** Layar info build. Stateless: semua data datang dari [state]. */
@Composable
fun BuildInfoScreen(
    state: BuildInfoUiState,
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
    stage = "T0",
    versionName = "0.1.0",
    applicationId = "id.yomi.app.ui",
    gitSha = "a1b2c3d4e5f6",
    buildTime = "2026-12-02T10:30Z",
)

@Preview(showBackground = true, name = "Terang")
@Composable
private fun BuildInfoScreenPreview() {
    MaterialTheme { BuildInfoScreen(state = previewState) }
}

@Preview(showBackground = true, name = "Build lokal")
@Composable
private fun BuildInfoScreenLocalPreview() {
    MaterialTheme {
        BuildInfoScreen(state = previewState.copy(gitSha = BuildInfoUiState.LOCAL, buildTime = "lokal"))
    }
}
''')

add("app/src/test/java/id/yomi/app/ui/debug/BuildInfoUiStateTest.kt", r'''
package id.yomi.app.ui.debug

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildInfoUiStateTest {

    private fun state(sha: String) = BuildInfoUiState(
        stage = "T0",
        versionName = "0.1.0",
        applicationId = "id.yomi.app.ui",
        gitSha = sha,
        buildTime = "2026-12-02T10:30Z",
    )

    @Test
    fun shortSha_memotongSampaiTujuhKarakter() {
        assertEquals("a1b2c3d", state("a1b2c3d4e5f6").shortSha)
    }

    @Test
    fun shortSha_tidakMemotongYangSudahPendek() {
        assertEquals("abc", state("abc").shortSha)
    }

    @Test
    fun isLocalBuild_benarUntukNilaiLokal() {
        assertTrue(state(BuildInfoUiState.LOCAL).isLocalBuild)
    }

    @Test
    fun isLocalBuild_salahUntukCommitNyata() {
        assertFalse(state("a1b2c3d").isLocalBuild)
    }
}
''')

# --------------------------------------------------------------------------
# Workflow GitHub Actions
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
    parser.add_argument("--out", default=".", help="Folder tujuan (bawaan: folder sekarang)")
    parser.add_argument("--force", action="store_true", help="Timpa berkas yang sudah ada")
    parser.add_argument("--dry-run", action="store_true", help="Hanya tampilkan rencana, tidak menulis")
    args = parser.parse_args()

    root = pathlib.Path(args.out).resolve()
    written, skipped = 0, 0

    print("Tujuan: %s" % root)
    for rel, content in sorted(FILES.items()):
        target = root / rel
        exists = target.exists()
        if exists and not args.force:
            print("  dilewati  %s (sudah ada)" % rel)
            skipped += 1
            continue
        label = "timpa    " if exists else "buat     "
        print("  %s %s" % (label, rel))
        if not args.dry_run:
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_text(content, encoding="utf-8", newline="\n")
        written += 1

    mode = " (dry-run, tidak ada yang ditulis)" if args.dry_run else ""
    print("\nSelesai%s: %d berkas ditulis, %d dilewati." % (mode, written, skipped))
    if written and not args.dry_run:
        print("\nLangkah berikutnya:")
        print("  1. git add . && git commit -m \"%s: proyek dasar\" && git push" % STAGE)
        print("  2. Pastikan secret DEBUG_KEYSTORE_B64 ada di Settings > Secrets > Actions.")
        print("  3. Buka tab Actions, tunggu workflow ui-build hijau, unduh APK dari Artifacts.")
    return 0


if __name__ == "__main__":
    sys.exit(main())