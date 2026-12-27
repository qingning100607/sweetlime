package com.qingning.sweetlime.data

import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
    private fun saved(key: String) = store.getString(key, "").split(SEP).filter { it.isNotEmpty() }
    private val pins = mutableStateListOf<String>()
    private val recent = mutableStateListOf<String>()
    private val custom = mutableStateListOf<String>()
    private val created = mutableStateMapOf<String, Long>()
    var itemMode by androidx.compose.runtime.mutableIntStateOf(store.getInt("favorite_item_mode", 0))
        private set
    private val reversedModes = mutableStateMapOf<Int, Boolean>().apply {
        for (i in 0..3) put(i, store.getBoolean("favorite_item_reverse_$i", false))
    }
    val itemReverse get() = reversedModes[itemMode] == true
    fun selectItemMode(mode: Int) {
        itemMode = mode
        store.putInt("favorite_item_mode", mode)
    }
    fun reverseItems() {
        reversedModes[itemMode] = !itemReverse
        store.putBoolean("favorite_item_reverse_$itemMode", itemReverse)
    }
    fun isPinned(name: String) = name in pins
    fun togglePin(name: String) {
        if (name !in groups) return
        if (!pins.remove(name)) pins.add(name)
        store.putString(PINS, pins.joinToString(SEP))
    }
    fun setGroupOrder(visible: List<String>, reversed: Boolean) {
        if (visible.size != groups.size || visible.toSet() != groups.toSet()) return
        val order = if (reversed) visible.reversed() else visible.toList()
        _order.clear()
        _order.addAll(order)
        persistOrder()
    }
    fun setItemOrder(group: String, visible: List<String>) {
        val members = keys.filter { groupOf(it) == group }.toSet()
        if (visible.size != members.size || visible.toSet() != members) return
        custom.removeAll(members)
        custom.addAll(if (reversedModes[3] == true) visible.reversed() else visible)
        store.putString(ITEMS, custom.joinToString(SEP))
        selectItemMode(3)
    }
    fun sortedItems(input: List<String>): List<String> {
        val sorted = when (itemMode) {
            1, 2 -> {
                val titles = mutableMapOf<String, String>()
                input.naturalOrder { key ->
                    val id = key.substringBefore('\u0001')
                    if (itemMode == 2) key.substringAfter('\u0001')
                    else titles.getOrPut(id) { com.qingning.sweetlime.core.TransformRegistry.byId(id)?.title ?: id }
                }
            }
            3 -> input.sortedBy { itemRanks.value[it] ?: Int.MAX_VALUE }
            else -> input
        }
        return if (itemReverse) sorted.reversed() else sorted
    }
    private val itemRanks = androidx.compose.runtime.derivedStateOf { custom.withIndex().associate { it.value to it.index } }
    fun sortedGroups(mode: Int, reverse: Boolean, grouped: Map<String, List<String>>): List<String> {
        val sorted = when (mode) {
            0 -> groups.naturalOrder { it }
            1 -> groups.sortedBy { created[it] ?: Long.MIN_VALUE }
            3 -> ordered(recent, groups.toSet())
            4 -> groups.sortedByDescending { grouped[it]?.size ?: 0 }
            else -> groupOrder.toList()
        }
        val fixed = pins.toSet()
        val (top, rest) = (if (reverse) sorted.reversed() else sorted).partition { it in fixed }
        return top + rest
    }
    private fun touch(name: String) {
        if (name !in groups) return
        recent.remove(name)
        recent.add(0, name)
        store.putString(RECENT, recent.joinToString(SEP))
    }
    private fun times(values: Map<String, Long>) = values.entries.joinToString(SEP) { it.value.toString() + UNIT + it.key }
    private fun saveGroupInfo() {
        store.putString(PINS, pins.joinToString(SEP))
        store.putString(RECENT, recent.joinToString(SEP))
        store.putString(CREATED, times(created))
    }
    init {
        _keys.addAll(load())
        _groups.addAll(loadGroups())
        _groupOf.putAll(loadGroupMap())
        _collapsed.addAll(loadCollapsed())
        prune()
        syncOrder(loadOrder())
        val names = groups.toSet()
        val valid = keys.toSet()
        pins.addAll(saved(PINS).filter { it in names })
        custom.addAll(saved(ITEMS).filter { it in valid })
        recent.addAll(saved(RECENT).filter { it in names })
        if (recent.isEmpty()) recent.addAll(keys.mapNotNull { _groupOf[it] }.distinct())
        saved(CREATED).forEach { entry ->
            val name = entry.substringAfter(UNIT)
            if (name in names) entry.substringBefore(UNIT).toLongOrNull()?.let { created[name] = it }
        }
    }
    private fun syncOrder(stored: List<String>) {
        _order.addAll(ordered(stored, _groups.toSet()))
        if (_order.toList() != stored) persistOrder()
    }
    private fun ordered(stored: List<String>, names: Set<String>): List<String> =
        (stored.filterTo(linkedSetOf()) { it in names } + names).toList()
    fun moveGroupTo(name: String, index: Int) {
        val from = _order.indexOf(name)
        if (from < 0) return
        val to = index.coerceIn(0, _order.lastIndex)
        if (to == from) return
        _order.removeAt(from)
        _order.add(to, name)
        persistOrder()
    }
    private fun prune() {
        val names = _groups.toSet()
        val keys = _keys.toSet()
        var changed = false
        _groupOf.keys.toList().forEach { key ->
            if (_groupOf.getValue(key) !in names || key !in keys) {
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
        created[value] = com.qingning.sweetlime.core.nowMillis()
        store.putString(CREATED, times(created))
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
        for (list in listOf(pins, recent)) {
            val at = list.indexOf(old)
            if (at >= 0) list[at] = value
        }
        created.remove(old)?.let { created[value] = it }
        saveGroupInfo()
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
        pins.remove(name)
        recent.remove(name)
        created.remove(name)
        saveGroupInfo()
        _order.remove(name)
        persistOrder()
        val affected = _groupOf.entries.filter { it.value == name }.map { it.key }
        affected.forEach { _groupOf.remove(it) }
        if (_keys.removeAll(affected.toSet())) persist()
        if (_collapsed.remove(name)) persistCollapsed()
        persistGroups()
        persistGroupMap()
    }

    fun collapseAll(collapse: Boolean) {
        val next = if (collapse) groups.map(::encodeGroup) else emptyList()
        if (_collapsed.toList() == next) return
        _collapsed.clear()
        _collapsed.addAll(next)
        persistCollapsed()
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
        val visible = visibleKeys.toSet()
        return FavoritesBackupData(
            keys = visibleKeys,
            groups = _groups.toList(),
            groupOrder = _order.toList(),
            groupOf = _groupOf.filter { it.key in visible && it.value in names },
            collapsed = _collapsed.toList(),
            pinned = pins.toList(), recent = recent.toList(),
            itemOrder = custom.filter { it in visible }, created = created.toMap(),
        )
    }

    data class ImportResult(val items: Int, val groups: Int)

    fun restore(data: FavoritesBackupData): ImportResult? {
        val localNames = _groups.toSet()
        val addedNames = data.groups.toSet() - localNames
        val addedKeys = data.keys.filterNot { _groupOf.containsKey(it) }.toSet()
        val result = ImportResult(addedKeys.size, addedNames.size)
        if (addedKeys.isEmpty() && addedNames.isEmpty()) return result
        val names = localNames + addedNames
        val keys = _keys.toSet() + addedKeys
        val order = _order.toList() + ordered(data.groupOrder, addedNames)
        val mapping = _groupOf.toMutableMap()
        data.groupOf.forEach { (key, group) ->
            if (key in addedKeys && group in names) mapping[key] = group
        }
        val collapsed = _collapsed.toSet() + data.collapsed.filter { it in addedNames }
        val newPins = pins.toList() + data.pinned.filter { it in addedNames }
        val newRecent = recent.toList() + data.recent.filter { it in addedNames }
        val newCustom = custom.toList() + data.itemOrder.filter { it in addedKeys && it !in itemRanks.value }
        val newCreated = created.toMap() + data.created.filterKeys { it in addedNames }
        return if (writeState(keys, names, order, mapping, collapsed, newPins, newRecent, newCustom, newCreated)) result else null
    }
    private fun writeState(
        keys: Collection<String>, names: Collection<String>, order: List<String>, mapping: Map<String, String>,
        collapsed: Collection<String>, newPins: List<String>, newRecent: List<String>, newCustom: List<String>,
        newCreated: Map<String, Long>,
    ): Boolean {
        val values = mapOf(
            PINS to newPins.joinToString(SEP), RECENT to newRecent.joinToString(SEP),
            ITEMS to newCustom.joinToString(SEP), CREATED to times(newCreated),
            KEY to keys.joinToString(SEP),
            KEY_GROUPS to names.joinToString(SEP),
            KEY_ORDER to order.joinToString(SEP),
            KEY_GROUP_MAP to mapping.entries.joinToString(SEP) { it.key + UNIT + it.value },
            KEY_COLLAPSED to collapsed.joinToString(SEP),
        )
        if (!store.replaceStrings(values)) return false
        pins.clear()
        pins.addAll(newPins)
        recent.clear()
        recent.addAll(newRecent)
        custom.clear()
        custom.addAll(newCustom)
        created.clear()
        created.putAll(newCreated)
        _keys.clear()
        _keys.addAll(keys)
        _groups.clear()
        _groups.addAll(names)
        _order.clear()
        _order.addAll(order)
        _groupOf.clear()
        _groupOf.putAll(mapping)
        _collapsed.clear()
        _collapsed.addAll(collapsed)
        return true
    }

    class Deletion internal constructor(
        internal val before: FavoritesBackupData, internal val removed: Set<String>, val group: String?,
    ) {
        val count get() = removed.size
    }
    fun deleteSelection(selected: Set<String>, group: String? = null): Deletion? {
        if (group != null && group !in groups) return null
        val before = backupData()
        val removed = before.keys.filterTo(linkedSetOf()) {
            if (group != null) before.groupOf[it] == group else it in selected
        }
        if (removed.isEmpty() && group == null) return null
        val saved = writeState(
            keys.filterNot { it in removed }, groups.filterNot { it == group }, groupOrder.filterNot { it == group },
            _groupOf.filter { it.key !in removed && it.value != group }, _collapsed.filterNot { it == group },
            pins.filterNot { it == group }, recent.filterNot { it == group }, custom.filterNot { it in removed },
            created.filterKeys { it != group },
        )
        return if (saved) Deletion(before, removed, group) else null
    }
    fun moveSelection(selected: Set<String>, target: String): Boolean {
        if (target !in groups || selected.isEmpty()) return false
        val mapping = _groupOf.toMutableMap()
        var changed = false
        for (key in selected) {
            if (key !in mapping) continue
            if (mapping[key] != target) changed = true
            mapping[key] = target
        }
        if (!changed) return true
        return writeState(keys.toList(), groups.toList(), groupOrder.toList(), mapping, _collapsed.toList(),
            pins.toList(), listOf(target) + recent.filterNot { it == target }, custom.toList(), created.toMap())
    }
    private fun reinsert(current: List<String>, previous: List<String>, restore: Set<String>): List<String> {
        if (restore.isEmpty()) return current.toList()
        val live = current.toSet()
        val after = mutableMapOf<String, MutableList<String>>()
        val first = mutableListOf<String>()
        var anchor: String? = null
        for (item in previous.asReversed()) {
            if (item in live) anchor = item
            else if (item in restore) {
                if (anchor == null) first.add(item) else after.getOrPut(anchor) { mutableListOf() }.add(item)
            }
        }
        return buildList {
            for (item in current) {
                after[item]?.let { addAll(it.asReversed()) }
                add(item)
            }
            addAll(first.asReversed())
        }
    }
    fun undoDeletion(deletion: Deletion): Boolean {
        val old = deletion.before
        val missing = setOfNotNull(deletion.group) - groups.toSet()
        val available = groups.toSet() + missing
        val restoring = deletion.removed.filterTo(linkedSetOf()) { it !in _groupOf && old.groupOf[it] in available }
        if (restoring.isEmpty() && missing.isEmpty()) return false
        return writeState(
            reinsert(keys, old.keys, restoring), reinsert(groups, old.groups, missing),
            reinsert(groupOrder, old.groupOrder, missing), _groupOf.toMap() + old.groupOf.filterKeys { it in restoring },
            reinsert(_collapsed, old.collapsed, missing), reinsert(pins, old.pinned, missing),
            reinsert(recent, old.recent, missing), reinsert(custom, old.itemOrder, restoring),
            created.toMap() + old.created.filterKeys { it in missing },
        )
    }
    fun moveTo(key: String, group: String) {
        if (group.isEmpty()) {
            _groupOf.remove(key)
        } else {
            _groupOf[key] = group
            touch(group)
        }
        persistGroupMap()
    }

    fun contains(key: String): Boolean = _keys.contains(key) && _groupOf.containsKey(key)

    fun assign(key: String, group: String) {
        _keys.remove(key)
        _keys.add(0, key)
        _groupOf[key] = group
        touch(group)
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
        if (custom.isNotEmpty() && custom.retainAll(_keys.toSet())) store.putString(ITEMS, custom.joinToString(SEP))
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
        const val PINS = "favorite_pins"
        const val ITEMS = "favorite_item_order"
        const val RECENT = "favorite_recent_groups"
        const val CREATED = "favorite_created"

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