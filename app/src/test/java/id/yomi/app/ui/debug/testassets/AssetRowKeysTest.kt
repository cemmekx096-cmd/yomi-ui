package id.yomi.app.ui.debug.testassets

import org.junit.Assert.assertEquals
import org.junit.Test

class AssetRowKeysTest {

    @Test
    fun idSama_kunciTetapBerbedaAntarBagian() {
        val id = "love-runner"
        val keys = listOf(AssetRowKeys.series(id), AssetRowKeys.video(id), AssetRowKeys.poster(id))
        assertEquals(3, keys.toSet().size)
    }

    @Test
    fun idBerbeda_kunciBerbedaDiBagianYangSama() {
        assertEquals(2, listOf(AssetRowKeys.series("a"), AssetRowKeys.series("b")).toSet().size)
    }
}
