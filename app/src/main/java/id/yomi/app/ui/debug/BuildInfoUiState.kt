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
