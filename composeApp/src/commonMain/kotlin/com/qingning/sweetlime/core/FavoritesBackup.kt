package com.qingning.sweetlime.core

import com.qingning.sweetlime.core.tools.Base64Codec

class FavoritesBackupData(
    val keys: List<String>,
    val groups: List<String>,
    val groupOrder: List<String>,
    val groupOf: Map<String, String>,
    val collapsed: List<String>,
)

object FavoritesBackup {

    const val MAGIC = "SweetLime-Favorites-Backup"

    const val VERSION = 1

    private const val KEY_TAG = "k:"

    private const val GROUP_TAG = "g:"

    private const val ORDER_TAG = "o:"

    private const val MAP_TAG = "m:"

    private const val COLLAPSED_TAG = "c:"

    private const val MAP_SEPARATOR = "|"

    fun encode(data: FavoritesBackupData): String {
        val out = StringBuilder()
        out.append(MAGIC).append('\n')
        out.append("v:").append(VERSION).append('\n')
        data.groups.forEach { out.append(GROUP_TAG).append(Base64Codec.encode(it)).append('\n') }
        data.groupOrder.forEach { out.append(ORDER_TAG).append(Base64Codec.encode(it)).append('\n') }
        data.groupOf.forEach { (key, group) ->
            out.append(MAP_TAG)
                .append(Base64Codec.encode(key))
                .append(MAP_SEPARATOR)
                .append(Base64Codec.encode(group))
                .append('\n')
        }
        data.collapsed.forEach { out.append(COLLAPSED_TAG).append(Base64Codec.encode(it)).append('\n') }
        data.keys.forEach { out.append(KEY_TAG).append(Base64Codec.encode(it)).append('\n') }
        return out.toString()
    }

    fun decode(text: String): FavoritesBackupData? {
        val lines = text.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null
        if (lines.first() != MAGIC) return null
        val keys = ArrayList<String>()
        val groups = ArrayList<String>()
        val order = ArrayList<String>()
        val collapsed = ArrayList<String>()
        val groupOf = LinkedHashMap<String, String>()
        var versionSeen = false
        for (index in 1 until lines.size) {
            val line = lines[index]
            when {
                line.startsWith("v:") -> {
                    val version = line.removePrefix("v:").trim().toIntOrNull() ?: return null
                    if (version <= 0 || version > VERSION) return null
                    versionSeen = true
                }

                line.startsWith(GROUP_TAG) -> {
                    val value = decodeField(line.removePrefix(GROUP_TAG)) ?: return null
                    if (value.isNotEmpty()) groups.add(value)
                }

                line.startsWith(ORDER_TAG) -> {
                    val value = decodeField(line.removePrefix(ORDER_TAG)) ?: return null
                    if (value.isNotEmpty()) order.add(value)
                }

                line.startsWith(COLLAPSED_TAG) -> {
                    val value = decodeField(line.removePrefix(COLLAPSED_TAG)) ?: return null
                    if (value.isNotEmpty()) collapsed.add(value)
                }

                line.startsWith(MAP_TAG) -> {
                    val payload = line.removePrefix(MAP_TAG)
                    val at = payload.indexOf(MAP_SEPARATOR)
                    if (at < 0) return null
                    val key = decodeField(payload.substring(0, at)) ?: return null
                    val group = decodeField(payload.substring(at + 1)) ?: return null
                    if (key.isNotEmpty() && group.isNotEmpty()) groupOf[key] = group
                }

                line.startsWith(KEY_TAG) -> {
                    val value = decodeField(line.removePrefix(KEY_TAG)) ?: return null
                    if (value.isNotEmpty()) keys.add(value)
                }
            }
        }
        if (!versionSeen) return null
        if (keys.isEmpty() && groups.isEmpty()) return FavoritesBackupData(emptyList(), emptyList(), emptyList(), emptyMap(), emptyList())
        return FavoritesBackupData(keys, groups, order, groupOf, collapsed)
    }

    private fun decodeField(value: String): String? =
        Base64Codec.decode(value.trim().replace(" ", "+"))
}