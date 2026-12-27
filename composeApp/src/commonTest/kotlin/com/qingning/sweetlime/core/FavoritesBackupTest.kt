package com.qingning.sweetlime.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FavoritesBackupTest {

    private fun sample(): FavoritesBackupData = FavoritesBackupData(
        keys = listOf(
            "latin_bold\u0001SweetLime",
            "tx_3\u0001𝐒𝐭𝐚𝐫𝐢𝐧𝐠\n多行文本",
            "hy_47\u00011",
        ),
        groups = listOf("名字", "不常用name", "歌词"),
        groupOrder = listOf("歌词", "名字", "不常用name"),
        groupOf = mapOf(
            "latin_bold\u0001SweetLime" to "名字",
            "tx_3\u0001𝐒𝐭𝐚𝐫𝐢𝐧𝐠\n多行文本" to "歌词",
        ),
        collapsed = listOf("名字", "\u0004"),
    )

    @Test
    fun roundTripKeepsEveryField() {
        val data = sample()
        val text = FavoritesBackup.encode(data)
        val decoded = FavoritesBackup.decode(text)
        assertNotNull(decoded)
        assertEquals(data.keys, decoded.keys)
        assertEquals(data.groups, decoded.groups)
        assertEquals(data.groupOrder, decoded.groupOrder)
        assertEquals(data.groupOf, decoded.groupOf)
        assertEquals(data.collapsed, decoded.collapsed)
    }

    @Test
    fun encodedTextStaysSingleLinePerEntry() {
        val text = FavoritesBackup.encode(sample())
        assertTrue(text.startsWith(FavoritesBackup.MAGIC))
        val lines = text.split('\n')
        assertTrue(lines.size > 5)
        assertTrue(lines.none { it.contains('\u0001') || it.contains('\u0002') })
    }

    @Test
    fun rejectsForeignContent() {
        assertNull(FavoritesBackup.decode(""))
        assertNull(FavoritesBackup.decode("hello world"))
        assertNull(FavoritesBackup.decode(FavoritesBackup.MAGIC + "\nv:99\nk:" + "QQ=="))
        assertNull(FavoritesBackup.decode(FavoritesBackup.MAGIC + "\nk:@@@"))
    }

    @Test
    fun acceptsEmptyFavoritesFile() {
        val text = FavoritesBackup.encode(
            FavoritesBackupData(emptyList(), emptyList(), emptyList(), emptyMap(), emptyList()),
        )
        val decoded = FavoritesBackup.decode(text)
        assertNotNull(decoded)
        assertTrue(decoded.keys.isEmpty())
        assertTrue(decoded.groups.isEmpty())
    }

    @Test
    fun rejectsBareMagicWithoutVersion() {
        assertNull(FavoritesBackup.decode(FavoritesBackup.MAGIC))
    }
    @Test
    fun rejectsDamagedBackup() {
        val text = FavoritesBackup.encode(sample())
        assertNull(FavoritesBackup.decode(text.dropLast(5)))
        assertNull(FavoritesBackup.decode(text.substringBefore("sum:")))
        assertNull(FavoritesBackup.decode(text.replaceFirst("g:", "k:")))
        assertNull(FavoritesBackup.forImport(text))
    }
    @Test
    fun validLegacyAndCurrentBackups() {
        val key = "latin_bold\u0001x"
        val data = FavoritesBackupData(listOf(key), listOf("A"), listOf("A"), mapOf(key to "A"), emptyList())
        val text = FavoritesBackup.encode(data)
        val legacy = text.substringBefore("sum:").replace("v:2", "v:1")
        assertEquals(data.keys, FavoritesBackup.forImport(text)?.keys)
        assertEquals(data.keys, FavoritesBackup.forImport(legacy)?.keys)
        assertNull(FavoritesBackup.forImport(legacy.substringBefore("k:")))
        assertEquals(data.keys, FavoritesBackup.forImport(legacy + legacy.substringAfterLast("|").substringAfter('\n'))?.keys)
    }
    @Test
    fun largeBackupPreservesKeysAndGroups() {
        val keys = List(10000) { "latin_bold\u0001sample-$it" }
        val groups = listOf("甲", "乙")
        val data = FavoritesBackupData(keys, groups, groups.reversed(), keys.associateWith { groups[it.last().digitToInt() % 2] }, listOf("乙"))
        val restored = assertNotNull(FavoritesBackup.forImport(FavoritesBackup.encode(data)))
        assertEquals(keys, restored.keys)
        assertEquals(data.groupOf, restored.groupOf)
        assertEquals(data.groupOrder, restored.groupOrder)
        assertEquals(data.collapsed, restored.collapsed)
    }
}
