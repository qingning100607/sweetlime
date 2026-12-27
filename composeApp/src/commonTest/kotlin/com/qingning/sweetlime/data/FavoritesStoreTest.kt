package com.qingning.sweetlime.data

import com.qingning.sweetlime.core.KeyValueStore
import com.qingning.sweetlime.core.TransformItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FavoritesStoreTest {

    private class FakeStore : KeyValueStore {
        var fail = false
        var writes = 0
        override fun replaceStrings(values: Map<String, String>): Boolean {
            if (fail) return false
            strings.putAll(values)
            return true
        }
        private val strings = mutableMapOf<String, String>()
        private val sets = mutableMapOf<String, Set<String>>()

        override fun getString(key: String, defaultValue: String): String =
            strings[key] ?: defaultValue

        override fun putString(key: String, value: String) {
            writes++
            strings[key] = value
        }

        override fun getStringSet(key: String): Set<String> = sets[key] ?: emptySet()

        override fun putStringSet(key: String, values: Set<String>) {
            sets[key] = values
        }

        override fun getBoolean(key: String, defaultValue: Boolean) = defaultValue
        override fun putBoolean(key: String, value: Boolean) = Unit
        override fun getInt(key: String, defaultValue: Int) = defaultValue
        override fun putInt(key: String, value: Int) = Unit
    }

    private fun favKey(styleId: String, input: String) = TransformItem(styleId, "", input, "").key

    @Test
    fun orderSurvivesReload() {
        val store = FakeStore()
        val favorites = FavoritesStore(store)
        favorites.toggle(favKey("latin_bold", "苹果"))
        favorites.toggle(favKey("latin_italic", "香蕉"))
        favorites.toggle(favKey("overlay_underline", "樱桃"))

        assertEquals(
            listOf(
                favKey("overlay_underline", "樱桃"),
                favKey("latin_italic", "香蕉"),
                favKey("latin_bold", "苹果"),
            ),
            favorites.keys.toList(),
        )

        val reopened = FavoritesStore(store)
        assertEquals(favorites.keys.toList(), reopened.keys.toList())
    }

    @Test
    fun togglingMovesExistingKeyToFront() {
        val store = FakeStore()
        val favorites = FavoritesStore(store)
        favorites.toggle(favKey("latin_bold", "苹果"))
        favorites.toggle(favKey("latin_italic", "香蕉"))

        favorites.toggle(favKey("latin_bold", "苹果"))
        favorites.toggle(favKey("latin_bold", "苹果"))

        assertEquals(
            listOf(favKey("latin_bold", "苹果"), favKey("latin_italic", "香蕉")),
            favorites.keys.toList(),
        )
    }

    @Test
    fun migratesLegacyStringSet() {
        val store = FakeStore()

        store.putStringSet(
            "favorites_legacy_set",
            setOf(favKey("latin_bold", "苹果"), favKey("latin_italic", "香蕉")),
        )

        val favorites = FavoritesStore(store)
        assertEquals(2, favorites.keys.size)
        assertTrue(favorites.keys.contains(favKey("latin_bold", "苹果")))

        assertTrue(store.getStringSet("favorites_legacy_set").isEmpty())
        assertEquals(favorites.keys.toList(), FavoritesStore(store).keys.toList())
    }

    @Test
    fun keyWithSeparatorIsNotSplit() {

        val store = FakeStore()
        val favorites = FavoritesStore(store)
        val key = favKey("latin_bold", "a\u0001b")
        favorites.toggle(key)

        assertEquals(listOf(key), favorites.keys.toList())
        assertEquals(listOf(key), FavoritesStore(store).keys.toList())
    }

    @Test
    fun dropsGroupMapEntryForMissingGroup() {
        val store = FakeStore()
        val favorites = FavoritesStore(store)
        favorites.addGroup("甲")
        val key = favKey("latin_bold", "苹果")
        favorites.toggle(key)
        favorites.moveTo(key, "甲")

        store.putString("favorite_groups", "")

        val reopened = FavoritesStore(store)
        assertEquals("", reopened.groupOf(key))
        assertTrue(reopened.keys.contains(key))
    }

    @Test
    fun backupRoundTripRestoresEverything() {
        val store = FakeStore()
        val favorites = FavoritesStore(store)
        favorites.addGroup("甲")
        favorites.addGroup("乙")
        val first = favKey("latin_bold", "苹果")
        val second = favKey("latin_italic", "香蕉")
        favorites.toggle(first)
        favorites.toggle(second)
        favorites.moveTo(first, "甲")
        favorites.moveTo(second, "乙")
        favorites.toggleCollapsed("甲")
        favorites.moveGroupTo("乙", 0)

        val backup = favorites.backupData()

        val otherStore = FakeStore()
        val other = FavoritesStore(otherStore)
        other.restore(backup)

        assertEquals(favorites.keys.toList(), other.keys.toList())
        assertEquals(favorites.groups.toList(), other.groups.toList())
        assertEquals(favorites.groupOrder.toList(), other.groupOrder.toList())
        assertEquals("甲", other.groupOf(first))
        assertEquals("乙", other.groupOf(second))
        assertTrue(other.isCollapsed("甲"))

        val reopened = FavoritesStore(otherStore)
        assertEquals(favorites.keys.toList(), reopened.keys.toList())
        assertEquals(favorites.groups.toList(), reopened.groups.toList())
        assertEquals("甲", reopened.groupOf(first))
        assertTrue(reopened.isCollapsed("甲"))
    }

    @Test
    fun backupSkipsKeysWithoutGroup() {
        val store = FakeStore()
        val favorites = FavoritesStore(store)
        favorites.addGroup("甲")
        val visible = favKey("latin_bold", "苹果")
        val orphan = favKey("latin_italic", "香蕉")
        favorites.toggle(visible)
        favorites.toggle(orphan)
        favorites.moveTo(visible, "甲")

        val data = favorites.backupData()
        assertEquals(listOf(visible), data.keys)
        assertEquals(mapOf(visible to "甲"), data.groupOf)
    }

    @Test
    fun restoreDropsUnknownGroups() {
        val store = FakeStore()
        val favorites = FavoritesStore(store)
        val key = favKey("latin_bold", "苹果")
        favorites.restore(
            com.qingning.sweetlime.core.FavoritesBackupData(
                keys = listOf(key),
                groups = emptyList(),
                groupOrder = emptyList(),
                groupOf = mapOf(key to "不存在的分组"),
                collapsed = emptyList(),
            ),
        )
        assertEquals(listOf(key), favorites.keys.toList())
        assertEquals("", favorites.groupOf(key))
    }

    @Test
    fun containsRequiresGroup() {
        val store = FakeStore()
        val favorites = FavoritesStore(store)
        val key = favKey("latin_bold", "苹果")

        favorites.toggle(key)
        assertFalse(favorites.contains(key))

        favorites.addGroup("甲")
        favorites.assign(key, "甲")
        assertTrue(favorites.contains(key))
        assertEquals("甲", favorites.groupOf(key))

        val reopened = FavoritesStore(store)
        assertTrue(reopened.contains(key))
        assertEquals("甲", reopened.groupOf(key))
        assertEquals(1, reopened.keys.size)
    }
    @Test
    fun deleteGroupRemovesAllItsKeysAfterReload() {
        val storage = FakeStore()
        val f = FavoritesStore(storage)
        f.addGroup("A")
        f.addGroup("B")
        val keep = favKey("latin_bold", "keep")
        f.assign(keep, "B")
        repeat(20) { f.assign(favKey("latin_bold", it.toString()), "A") }
        f.removeGroup("A")
        assertEquals(listOf(keep), f.keys.toList())
        val reopened = FavoritesStore(storage)
        assertEquals(listOf(keep), reopened.keys.toList())
        assertEquals("B", reopened.groupOf(keep))
    }
    @Test
    fun failedRestoreKeepsOriginal() {
        val storage = FakeStore()
        val f = FavoritesStore(storage)
        val empty = f.backupData()
        f.addGroup("A")
        val key = favKey("latin_bold", "keep")
        f.assign(key, "A")
        assertEquals(FavoritesStore.ImportResult(0, 0), f.restore(empty))
        assertTrue(f.contains(key))
        val incoming = FavoritesStore(FakeStore())
        incoming.addGroup("B")
        incoming.assign(favKey("latin_bold", "new"), "B")
        storage.fail = true
        assertEquals(null, f.restore(incoming.backupData()))
        assertEquals(listOf("A"), f.groups.toList())
        assertTrue(f.contains(key))
        assertTrue(FavoritesStore(storage).contains(key))
    }
    @Test
    fun unchangedOrderDoesNotWrite() {
        val storage = FakeStore()
        FavoritesStore(storage).addGroup("A")
        val before = storage.writes
        FavoritesStore(storage)
        assertEquals(before, storage.writes)
    }
    @Test
    fun mergePreservesNewFavoritesAndLocalChanges() {
        val storage = FakeStore()
        val f = FavoritesStore(storage)
        val a = favKey("latin_bold", "A")
        val b = favKey("latin_bold", "B")
        val c = favKey("latin_bold", "C")
        f.addGroup("one")
        f.addGroup("two")
        f.assign(a, "one")
        f.assign(b, "two")
        f.toggleCollapsed("two")
        val backup = f.backupData()
        f.removeGroup("two")
        f.addGroup("three")
        f.moveTo(a, "three")
        f.assign(c, "one")
        f.toggleCollapsed("one")
        f.moveGroupTo("three", 0)
        assertEquals(FavoritesStore.ImportResult(1, 1), f.restore(backup))
        assertEquals(listOf(c, a, b), f.keys.toList())
        assertEquals(FavoritesStore.ImportResult(0, 0), f.restore(backup))
        val reopened = FavoritesStore(storage)
        assertEquals(listOf(c, a, b), reopened.keys.toList())
        assertEquals("three", reopened.groupOf(a))
        assertEquals("two", reopened.groupOf(b))
        assertEquals("one", reopened.groupOf(c))
        assertEquals(listOf("three", "one", "two"), reopened.groupOrder.toList())
        assertTrue(reopened.isCollapsed("one"))
        assertTrue(reopened.isCollapsed("two"))
    }
    @Test
    fun naturalNamesAndNumbers() {
        val names = listOf("收藏10", "收藏2", "收藏1")
        assertEquals(listOf("收藏1", "收藏2", "收藏10"), names.naturalOrder { it })
        assertEquals(listOf("阿", "北", "中"), listOf("中", "北", "阿").naturalOrder { it })
        assertEquals(listOf("a2", "A10"), listOf("A10", "a2").naturalOrder { it })
    }
    @Test
    fun pinnedAcrossModesAndReload() {
        val storage = FakeStore()
        val f = FavoritesStore(storage)
        listOf("B", "A", "C").forEach { f.addGroup(it) }
        f.togglePin("A")
        f.togglePin("C")
        f.renameGroup("A", "X")
        val loaded = FavoritesStore(storage)
        for (mode in 0..4) for (reverse in listOf(true, false)) {
            assertEquals("B", loaded.sortedGroups(mode, reverse, emptyMap()).last())
        }
        loaded.removeGroup("X")
        loaded.addGroup("X")
        assertFalse(loaded.isPinned("X"))
    }
    @Test
    fun visibleOrderSurvivesReversal() {
        val f = FavoritesStore(FakeStore())
        listOf("C", "A", "B").forEach { f.addGroup(it) }
        val display = listOf("A", "C", "B")
        f.setGroupOrder(display, true)
        assertEquals(display, f.sortedGroups(2, true, emptyMap()))
        assertEquals(listOf("C", "A", "B"), f.sortedGroups(1, false, emptyMap()))
        f.setGroupOrder(listOf("A", "A", "B"), false)
        assertEquals(display, f.sortedGroups(2, true, emptyMap()))
    }
    @Test
    fun recentCountAndItemSortAreIndependent() {
        val f = FavoritesStore(FakeStore())
        f.addGroup("A")
        f.addGroup("B")
        val x = favKey("latin_bold", "test2")
        val y = favKey("latin_bold", "test10")
        f.assign(x, "A")
        f.assign(y, "A")
        f.assign(favKey("latin_bold", "z"), "B")
        val grouped = f.keys.groupBy(f::groupOf)
        assertEquals("A", f.sortedGroups(4, false, grouped).first())
        assertEquals("B", f.sortedGroups(3, false, grouped).first())
        f.selectItemMode(2)
        assertEquals(listOf(x, y), f.sortedItems(grouped.getValue("A")))
        f.reverseItems()
        assertEquals(listOf(y, x), f.sortedItems(grouped.getValue("A")))
        f.selectItemMode(0)
        assertFalse(f.itemReverse)
        f.selectItemMode(2)
        assertTrue(f.itemReverse)
    }
    @Test
    fun backupPreservesPinCreationAndCustomOrderWithoutOverwritingLocal() {
        val f = FavoritesStore(FakeStore())
        f.addGroup("A")
        f.togglePin("A")
        val x = favKey("latin_bold", "X")
        val y = favKey("latin_bold", "Y")
        f.assign(x, "A")
        f.assign(y, "A")
        f.setItemOrder("A", listOf(x, y))
        val codec = com.qingning.sweetlime.core.FavoritesBackup
        val data = kotlin.test.assertNotNull(codec.forImport(codec.encode(f.backupData())))
        val storage = FakeStore()
        FavoritesStore(storage).restore(data)
        val dest = FavoritesStore(storage)
        dest.selectItemMode(3)
        assertTrue(dest.isPinned("A"))
        assertEquals(listOf(x, y), dest.sortedItems(dest.keys))
        assertEquals(data.created, dest.backupData().created)
        dest.togglePin("A")
        dest.setItemOrder("A", listOf(y, x))
        f.addGroup("B")
        dest.restore(f.backupData())
        assertFalse(dest.isPinned("A"))
        assertEquals(listOf(y, x), dest.sortedItems(dest.keys))
    }
    @Test
    fun collapseAndExpandAllPersist() {
        val prefs = FakeStore()
        val f = FavoritesStore(prefs)
        f.addGroup("A")
        f.addGroup("B")
        f.toggleCollapsed("A")
        f.collapseAll(true)
        val next = FavoritesStore(prefs)
        assertTrue(next.groups.all(next::isCollapsed))
        next.collapseAll(false)
        val reopened = FavoritesStore(prefs)
        assertTrue(reopened.groups.none(reopened::isCollapsed))
    }
    @Test
    fun undoGroupRestoresMetadataAndKeepsNewItems() {
        val prefs = FakeStore()
        val f = FavoritesStore(prefs)
        listOf("A", "B", "C").forEach { f.addGroup(it) }
        val items = List(5) { favKey("latin_bold", it.toString()) }
        items.forEachIndexed { i, k -> f.assign(k, if (i % 2 == 0) "B" else "A") }
        f.moveGroupTo("B", 0)
        f.toggleCollapsed("B")
        f.togglePin("B")
        f.setItemOrder("B", listOf(items[2], items[4], items[0]))
        val old = f.backupData()
        val deletion = checkNotNull(f.deleteSelection(emptySet(), "B"))
        assertEquals(3, deletion.count)
        assertFalse("B" in f.groups)
        val new = favKey("latin_bold", "new")
        f.assign(new, "C")
        assertTrue(f.undoDeletion(deletion))
        val result = FavoritesStore(prefs).backupData()
        assertEquals(listOf(new) + old.keys, result.keys)
        assertEquals(old.groups, result.groups)
        assertEquals(old.created, result.created)
        assertEquals(old.pinned, result.pinned)
        assertEquals(old.collapsed, result.collapsed)
        assertEquals(old.groupOrder, result.groupOrder)
        assertEquals(old.itemOrder, result.itemOrder)
        assertEquals("C", result.groupOf[new])
    }
    @Test
    fun batchMoveAndUndoRespectLaterEdits() {
        val prefs = FakeStore()
        val f = FavoritesStore(prefs)
        f.addGroup("A")
        f.addGroup("B")
        val items = List(20) { favKey("latin_bold", it.toString()) }
        items.forEach { f.assign(it, "A") }
        val picked = items.take(10).toSet()
        assertFalse(f.moveSelection(picked, "unknown"))
        assertTrue(f.moveSelection(picked, "B"))
        val moved = FavoritesStore(prefs)
        assertTrue(picked.all { moved.groupOf(it) == "B" })
        val deletion = checkNotNull(moved.deleteSelection(picked))
        moved.assign(items[0], "A")
        assertTrue(moved.undoDeletion(deletion))
        val saved = FavoritesStore(prefs)
        assertEquals(20, saved.keys.distinct().size)
        assertEquals(20, saved.keys.size)
        assertEquals("A", saved.groupOf(items[0]))
        assertEquals("B", saved.groupOf(items[1]))
    }
    @Test
    fun failedBatchLeavesStateUntouched() {
        val prefs = FakeStore()
        val f = FavoritesStore(prefs)
        f.addGroup("A")
        f.addGroup("B")
        val k = favKey("latin_bold", "X")
        f.assign(k, "A")
        prefs.fail = true
        assertFalse(f.moveSelection(setOf(k), "B"))
        assertEquals(null, f.deleteSelection(setOf(k)))
        assertEquals("A", f.groupOf(k))
        assertTrue(FavoritesStore(prefs).contains(k))
    }
    @Test
    fun undoEmptyGroupAndSingleKey() {
        val f = FavoritesStore(FakeStore())
        f.addGroup("A")
        val group = checkNotNull(f.deleteSelection(emptySet(), "A"))
        assertTrue(f.undoDeletion(group))
        val k = favKey("latin_bold", "X")
        f.assign(k, "A")
        val single = checkNotNull(f.deleteSelection(setOf(k)))
        assertFalse(f.contains(k))
        assertTrue(f.undoDeletion(single))
        assertTrue(f.contains(k))
    }
}
