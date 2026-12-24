package com.qingning.sweetlime.data

import com.qingning.sweetlime.core.KeyValueStore
import com.qingning.sweetlime.core.TransformItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FavoritesStoreTest {

    private class FakeStore : KeyValueStore {
        private val strings = mutableMapOf<String, String>()
        private val sets = mutableMapOf<String, Set<String>>()

        override fun getString(key: String, defaultValue: String): String =
            strings[key] ?: defaultValue

        override fun putString(key: String, value: String) {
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
        other.addGroup("旧")
        other.toggle(favKey("latin_bold", "旧的"))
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
}
