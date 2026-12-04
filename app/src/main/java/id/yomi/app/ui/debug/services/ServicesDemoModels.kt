package id.yomi.app.ui.debug.services

import id.yomi.app.contract.AppStats
import id.yomi.app.contract.TaskState

/** Data layar uji layanan palsu (sementara): ringkasan isi FakeServices. */
data class ServicesDemoUiState(
    val sourceCount: Int = 0,
    val favorites: Int = 0,
    val downloadedSeries: Int = 0,
    val localSeries: Int = 0,
    val updateGroups: Int = 0,
    val historyGroups: Int = 0,
    val queue: List<TaskState> = emptyList(),
    val stats: AppStats? = null,
    val incognito: Boolean = false,
)

interface ServicesDemoActions {
    fun onBack()
    fun onToggleFavorite()
    fun onEnqueueSample()
    fun onPauseAll()
    fun onResumeAll()
    fun onMarkWatched()
    fun onToggleIncognito()
}
