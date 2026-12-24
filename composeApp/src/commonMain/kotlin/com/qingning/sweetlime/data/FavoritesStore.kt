package com.qingning.sweetlime.data

import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import com.qingning.sweetlime.core.FavoritesBackupData
import com.qingning.sweetlime.core.KeyValueStore

class FavoritesStore(private val store: KeyValueStore) {

    private val _keys: SnapshotStateList<String> = mutableStateListOf()

    private val _groups: SnapshotStateList<String> = mutableStateListOf()

    private val _groupOf = mutableStateMapOf<String, String>()

    private val _collapsed: SnapshotStateList<String> = mutableStateListOf()
    private val _order: SnapshotStateList<String> = mutableStateListOf()
    val keys: List<String> get() = _keys
    val groupOrder: List<String> get() = _order
    init {
        _keys.addAll(load())
        _groups.addAll(loadGroups())
        _groupOf.putAll(loadGroupMap())
        _collapsed.addAll(loadCollapsed())
        prune()
        syncOrder(loadOrder())
    }
    private fun syncOrder(stored: List<String>) {
        _order.clear()
        stored.forEach { if (_groups.contains(it) && !_order.contains(it)) _order.add(it) }
        _groups.forEach { if (!_order.contains(it)) _order.add(it) }
        persistOrder()
    }
    fun moveGroupTo(name: String, index: Int) {
        val from = _order.indexOf(name)
        if (from < 0) return
        val to = index.coerceIn(0, _order.lastIndex)
        if (to == from) return
        _order.removeAt(from)
        _order.add(to, name)
        persistOrder()
    }
    fun moveGroup(name: String, offset: Int) {
        val from = _order.indexOf(name)
        if (from < 0) return
        val to = (from + offset).coerceIn(0, _order.lastIndex)
        if (to == from) return
        _order.removeAt(from)
        _order.add(to, name)
        persistOrder()
    }

    private fun prune() {
        val names = _groups.toSet()
        var changed = false
        _groupOf.keys.toList().forEach { key ->
            if (_groupOf.getValue(key) !in names || !_keys.contains(key)) {
                _groupOf.remove(key)
                changed = true
            }
        }
        if (changed) persistGroupMap()
    }

    val groups: List<String> get() = _groups

    fun addGroup(name: String): Boolean {
        val value = name.trim()
        if (value.isEmpty() || _groups.contains(value)) return false
        _groups.add(value)
        _order.add(value)
        persistGroups()
        persistOrder()
        return true
    }

    fun renameGroup(old: String, new: String): Boolean {
        val value = new.trim()
        if (value == old) return true
        if (value.isEmpty() || _groups.contains(value)) return false
        val index = _groups.indexOf(old)
        if (index < 0) return false
        _groups[index] = value
        val orderIndex = _order.indexOf(old)
        if (orderIndex >= 0) _order[orderIndex] = value
        _groupOf.keys.toList().forEach { key ->
            if (_groupOf[key] == old) _groupOf[key] = value
        }
        val token = encodeGroup(old)
        val collapsedIndex = _collapsed.indexOf(token)
        if (collapsedIndex >= 0) _collapsed[collapsedIndex] = encodeGroup(value)
        persistGroups()
        persistOrder()
        persistGroupMap()
        persistCollapsed()
        return true
    }
    fun removeGroup(name: String) {
        if (!_groups.remove(name)) return
        _order.remove(name)
        persistOrder()
        val affected = _groupOf.entries.filter { it.value == name }.map { it.key }
        affected.forEach { _groupOf.remove(it) }
        if (affected.any { _keys.remove(it) }) persist()
        if (_collapsed.remove(name)) persistCollapsed()
        persistGroups()
        persistGroupMap()
    }

    fun isCollapsed(group: String): Boolean = _collapsed.contains(encodeGroup(group))

    fun toggleCollapsed(group: String) {
        val token = encodeGroup(group)
        if (!_collapsed.remove(token)) _collapsed.add(token)
        persistCollapsed()
    }
    fun groupOf(key: String): String = _groupOf[key].orEmpty()

    fun backupData(): FavoritesBackupData {
        val names = _groups.toSet()
        val visibleKeys = _keys.filter { _groupOf[it] in names }
        return FavoritesBackupData(
            keys = visibleKeys,
            groups = _groups.toList(),
            groupOrder = _order.toList(),
            groupOf = _groupOf.filter { it.key in visibleKeys && it.value in names },
            collapsed = _collapsed.toList(),
        )
    }

    fun restore(data: FavoritesBackupData) {
        _keys.clear()
        _keys.addAll(data.keys.distinct())
        _groups.clear()
        _groups.addAll(data.groups.distinct())
        _order.clear()
        data.groupOrder.distinct().forEach { if (_groups.contains(it) && !_order.contains(it)) _order.add(it) }
        _groups.forEach { if (!_order.contains(it)) _order.add(it) }
        _groupOf.clear()
        val names = _groups.toSet()
        data.groupOf.forEach { (key, group) ->
            if (group in names && _keys.contains(key)) _groupOf[key] = group
        }
        _collapsed.clear()
        _collapsed.addAll(data.collapsed.distinct())
        persist()
        persistGroups()
        persistOrder()
        persistGroupMap()
        persistCollapsed()
    }


    fun moveTo(key: String, group: String) {
        if (group.isEmpty()) {
            _groupOf.remove(key)
        } else {
            _groupOf[key] = group
        }
        persistGroupMap()
    }

    fun contains(key: String): Boolean = _keys.contains(key) && _groupOf.containsKey(key)

    fun assign(key: String, group: String) {
        _keys.remove(key)
        _keys.add(0, key)
        _groupOf[key] = group
        persist()
        persistGroupMap()
    }

    fun toggle(key: String) {
        if (_keys.remove(key)) {
            if (_groupOf.remove(key) != null) persistGroupMap()
        } else {
            _keys.add(0, key)
        }
        persist()
    }

    fun remove(key: String) {
        _keys.remove(key)
        if (_groupOf.remove(key) != null) persistGroupMap()
        persist()
    }

    fun clear() {
        _keys.clear()
        _groupOf.clear()
        persist()
        persistGroupMap()
    }

    private fun persist() {
        store.putString(KEY, _keys.joinToString(SEP))
    }

    private fun persistGroups() {
        store.putString(KEY_GROUPS, _groups.joinToString(SEP))
    }
    private fun persistOrder() {
        store.putString(KEY_ORDER, _order.joinToString(SEP))
    }
    private fun loadOrder(): List<String> =
        store.getString(KEY_ORDER, "").split(SEP).filter { it.isNotEmpty() }

    private fun persistCollapsed() {
        store.putString(KEY_COLLAPSED, _collapsed.joinToString(SEP))
    }

    private fun persistGroupMap() {
        store.putString(
            KEY_GROUP_MAP,
            _groupOf.entries.joinToString(SEP) { it.key + UNIT + it.value },
        )
    }

    private fun loadCollapsed(): List<String> =
        store.getString(KEY_COLLAPSED, "").split(SEP).filter { it.isNotEmpty() }

    private fun encodeGroup(group: String): String =
        if (group.isEmpty()) UNNAMED_TOKEN else group

    private fun loadGroups(): List<String> =
        store.getString(KEY_GROUPS, "").split(SEP).filter { it.isNotEmpty() }

    private fun loadGroupMap(): Map<String, String> {
        val raw = store.getString(KEY_GROUP_MAP, "")
        if (raw.isEmpty()) return emptyMap()
        return buildMap {
            raw.split(SEP).forEach { entry ->
                val at = entry.indexOf(UNIT)
                if (at > 0) put(entry.substring(0, at), entry.substring(at + 1))
            }
        }
    }

    private fun load(): List<String> {
        val raw = store.getString(KEY, "")
        if (raw.isNotEmpty()) return raw.split(SEP).filter { it.isNotEmpty() }

        val legacy = store.getStringSet(LEGACY_KEY).sorted()
        if (legacy.isNotEmpty()) {
            store.putString(KEY, legacy.joinToString(SEP))
            store.putStringSet(LEGACY_KEY, emptySet())
        }
        return legacy
    }

    private companion object {

        const val KEY = "favorites"

        const val LEGACY_KEY = "favorites_legacy_set"

        const val SEP = "\u0002"

        const val KEY_GROUPS = "favorite_groups"

        const val KEY_GROUP_MAP = "favorite_group_map"

        const val KEY_COLLAPSED = "favorite_collapsed"
        const val KEY_ORDER = "favorite_group_order"

        const val UNNAMED_TOKEN = "\u0004"

        const val UNIT = "\u0003"
    }
}