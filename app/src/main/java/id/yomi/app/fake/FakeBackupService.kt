package id.yomi.app.fake

import id.yomi.app.contract.BackupInfo
import id.yomi.app.contract.BackupService
import id.yomi.app.contract.RestoreMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/** Pencadangan palsu: tidak menulis berkas, hanya mengembalikan info yang masuk akal. */
class FakeBackupService(
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val latencyMs: Long = 600L,
) : BackupService {
    private var last: BackupInfo? = null

    private fun infoAt(millis: Long, encrypted: Boolean): BackupInfo {
        val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date(millis))
        val name = "yomi_backup_$stamp.zip"
        return BackupInfo(
            fileName = name,
            uri = "content://fake/Yomi/autobackup/$name",
            createdAtMillis = millis,
            sizeBytes = 184_320L,
            encrypted = encrypted,
            schemaVersion = 1,
        )
    }

    override suspend fun create(destinationUri: String?, password: CharArray?): Result<BackupInfo> {
        delay(latencyMs)
        val info = infoAt(clock(), encrypted = password != null)
        last = info
        return Result.success(info)
    }

    override suspend fun inspect(uri: String, password: CharArray?): Result<BackupInfo> {
        delay(latencyMs)
        val encrypted = uri.contains("enc", ignoreCase = true)
        if (encrypted && password == null) {
            return Result.failure(IllegalArgumentException("Cadangan ini butuh kata sandi."))
        }
        return Result.success(infoAt(clock() - 3_600_000L, encrypted))
    }

    override suspend fun restore(uri: String, mode: RestoreMode, password: CharArray?): Result<Unit> {
        delay(latencyMs)
        return Result.success(Unit)
    }

    override suspend fun lastAutoBackup(): BackupInfo? = last ?: infoAt(clock() - 12L * 3_600_000L, encrypted = false)

    override suspend fun exportFavorites(destinationUri: String): Result<Unit> {
        delay(latencyMs)
        return Result.success(Unit)
    }
}
