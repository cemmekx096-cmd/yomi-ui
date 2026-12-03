package id.yomi.app.ui.debug.testassets

/**
 * Kunci baris LazyColumn layar aset uji. Tiap bagian diberi awalan sendiri karena id judul dan id
 * poster bisa sama (contoh "love-runner"), dan kunci kembar membuat Compose crash.
 */
object AssetRowKeys {
    fun series(id: String): String = "series:$id"

    fun video(id: String): String = "video:$id"

    fun poster(id: String): String = "poster:$id"
}
