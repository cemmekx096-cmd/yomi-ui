package id.yomi.app.fake

import id.yomi.app.contract.BackupService
import id.yomi.app.contract.DownloadManager
import id.yomi.app.contract.LibraryRepository
import id.yomi.app.contract.PlayerController
import id.yomi.app.contract.SettingsRepository
import id.yomi.app.contract.SourceRepository
import id.yomi.app.contract.StatsRepository
import id.yomi.app.contract.StorageService
import id.yomi.app.contract.YomiServices
import kotlinx.coroutines.CoroutineScope

/**
 * Titik penghubung palsu antara UI dan "engine". Semua interface kontrak diisi data palsu di memori.
 * Bila [scope] diberikan, kemajuan unduhan bergerak sendiri. Nanti diganti implementasi nyata
 * dari engine tanpa mengubah layar mana pun.
 */
class FakeServices(
    seed: FakeSeed,
    scope: CoroutineScope? = null,
) : YomiServices {
    override val settings: SettingsRepository = FakeSettingsRepository()

    private val libraryImpl = FakeLibraryRepository(seed, settings)
    private val downloadsImpl = FakeDownloadManager(seed, settings, scope)

    override val library: LibraryRepository = libraryImpl
    override val downloads: DownloadManager = downloadsImpl
    override val sources: SourceRepository = FakeSourceRepository(seed, libraryImpl)
    override val storage: StorageService = FakeStorageService(seed)
    override val stats: StatsRepository = FakeStatsRepository(libraryImpl, downloadsImpl)
    override val backup: BackupService = FakeBackupService()

    override fun createPlayer(): PlayerController = FakePlayerController()
}
