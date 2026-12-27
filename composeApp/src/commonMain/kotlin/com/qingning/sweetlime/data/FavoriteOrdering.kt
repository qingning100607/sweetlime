package com.qingning.sweetlime.data

import com.qingning.sweetlime.core.nameComparator

private val pieces = Regex("[0-9]+|[^0-9]+")
internal fun List<String>.naturalOrder(label: (String) -> String): List<String> {
    if (size < 2) return this
    val names = nameComparator()
    val tokens = mutableMapOf<String, List<String>>()
    val parts = associateWith { key ->
        val name = label(key)
        tokens.getOrPut(name) { pieces.findAll(name).map { it.value }.toList() }
    }
    return sortedWith { left, right ->
        val a = parts.getValue(left)
        val b = parts.getValue(right)
        for (i in 0 until minOf(a.size, b.size)) {
            val x = a[i]
            val y = b[i]
            if (x == y) continue
            val dx = x.first() in '0'..'9'
            val dy = y.first() in '0'..'9'
            val result = when {
                dx && dy -> {
                    val m = x.trimStart('0')
                    val n = y.trimStart('0')
                    m.length.compareTo(n.length).takeIf { it != 0 } ?: m.compareTo(n)
                }
                dx -> -1
                dy -> 1
                else -> names.compare(x, y)
            }
            if (result != 0) return@sortedWith result
        }
        a.size.compareTo(b.size)
    }
}
