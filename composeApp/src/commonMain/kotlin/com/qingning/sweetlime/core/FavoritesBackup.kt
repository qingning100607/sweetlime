package com.qingning.sweetlime.core

import com.qingning.sweetlime.core.tools.Base64Codec

class FavoritesBackupData(
    val keys: List<String>,
    val groups: List<String>,
    val groupOrder: List<String>,
    val groupOf: Map<String, String>,
    val collapsed: List<String>,
    val pinned: List<String> = emptyList(),
    val recent: List<String> = emptyList(),
    val itemOrder: List<String> = emptyList(),
    val created: Map<String, Long> = emptyMap(),
)

object FavoritesBackup {

    const val MAGIC = "SweetLime-Favorites-Backup"

    const val VERSION = 2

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
        data.pinned.forEach { out.append("p:").append(Base64Codec.encode(it)).append('\n') }
        data.recent.forEach { out.append("r:").append(Base64Codec.encode(it)).append('\n') }
        data.itemOrder.forEach { out.append("i:").append(Base64Codec.encode(it)).append('\n') }
        data.created.forEach { (name, time) ->
            out.append("t:").append(time).append('|').append(Base64Codec.encode(name)).append('\n')
        }
        val body = out.toString()
        return body + "sum:" + com.qingning.sweetlime.core.tools.Md5.hash(body) + '\n'
    }

    fun decode(text: String): FavoritesBackupData? {
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
        if (lines.getOrNull(1) == "v:2") {
            val checksum = lines.removeAt(lines.lastIndex)
            val body = lines.joinToString("\n", postfix = "\n")
            if (checksum != "sum:" + com.qingning.sweetlime.core.tools.Md5.hash(body)) return null
        } else if (lines.getOrNull(1) != "v:1") return null
        if (lines.isEmpty()) return null
        if (lines.first() != MAGIC) return null
        val keys = ArrayList<String>()
        val groups = ArrayList<String>()
        val order = ArrayList<String>()
        val collapsed = ArrayList<String>()
        val groupOf = LinkedHashMap<String, String>()
        val pinned = linkedSetOf<String>()
        val recent = linkedSetOf<String>()
        val itemOrder = linkedSetOf<String>()
        val created = mutableMapOf<String, Long>()
        var versionSeen = false
        for (index in 1 until lines.size) {
            val line = lines[index]
            when {
                line.startsWith("v:") -> {
                    val version = line.removePrefix("v:").trim().toIntOrNull() ?: return null
                    if (versionSeen || version <= 0 || version > VERSION) return null
                    versionSeen = true
                }

                line.startsWith("p:") -> pinned.add(decodeField(line.drop(2)) ?: return null)
                line.startsWith("r:") -> recent.add(decodeField(line.drop(2)) ?: return null)
                line.startsWith("i:") -> itemOrder.add(decodeField(line.drop(2)) ?: return null)
                line.startsWith("t:") -> {
                    val time = line.drop(2).substringBefore('|').toLongOrNull() ?: return null
                    if (time <= 0 || '|' !in line) return null
                    created[decodeField(line.substringAfter('|')) ?: return null] = time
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
                    if (key.isEmpty() || group.isEmpty() || groupOf.put(key, group) != null) return null
                }

                line.startsWith(KEY_TAG) -> {
                    val value = decodeField(line.removePrefix(KEY_TAG)) ?: return null
                    if (value.isNotEmpty()) keys.add(value)
                }
                else -> return null
            }
        }
        if (!versionSeen) return null
        return FavoritesBackupData(keys.distinct(), groups.distinct(), order.distinct(), groupOf, collapsed.distinct(),
            pinned.toList(), recent.toList(), itemOrder.toList(), created)
    }
    fun forImport(text: String): FavoritesBackupData? {
        val data = decode(text) ?: return null
        val names = data.groups.toSet()
        val keys = data.keys.toSet()
        if (data.itemOrder.any { it !in keys } || data.pinned.any { it !in names } ||
            data.recent.any { it !in names } || data.created.keys.any { it !in names }) return null
        if (data.groupOf.keys != keys || data.groupOf.values.any { it !in names }) return null
        if (data.groupOrder.any { it !in names }) return null
        if (data.keys.any { TransformItem.fromKey(it) == null }) return null
        return data
    }
    private fun decodeField(value: String): String? =
        Base64Codec.decode(value.trim().replace(" ", "+"))?.takeIf {
            it.isNotEmpty() && '\u0002' !in it && '\u0003' !in it
        }
}