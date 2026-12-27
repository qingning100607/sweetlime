package com.qingning.sweetlime.data

import com.qingning.sweetlime.ui.screen.*
import kotlin.test.*

class FavoriteSliceTest {
    @Test
    fun boundariesKeepAllRowsInOrder() {
        for (size in listOf(0, 1, 39, 40, 41, 47, 48, 49, 10000, 10001)) {
            val keys = List(size) { it.toString() }.reversed()
            val slices = List(favoriteSliceCount(size)) { favoriteSlice(keys, it) }
            assertEquals(keys, slices.flatten())
            if (size <= 40) assertEquals(1, slices.size) else assertTrue(slices.all { it.size in 1..8 })
        }
    }
    @Test
    fun firstSliceAvoidsReadingTheRest() {
        var reads = 0
        val data = object : AbstractList<String>() {
            override val size = 10000
            override fun get(index: Int): String { reads++; return index.toString() }
        }
        assertEquals(1250, favoriteSliceCount(data.size))
        assertEquals(List(8) { it.toString() }, favoriteSlice(data, 0).toList())
        assertEquals(8, reads)
    }
}
