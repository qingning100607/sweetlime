package com.qingning.sweetlime.core.styles

import com.qingning.sweetlime.core.StyleGroup
import com.qingning.sweetlime.core.TextTransform
import com.qingning.sweetlime.core.mapping.codePointToString
import com.qingning.sweetlime.core.mapping.mapEach
import com.qingning.sweetlime.core.transform

private val CUNEIFORM_MAP: Map<Char, String> = buildMap {
    val letters = "abcdefghijklmnopqrstuvwxyz"
    letters.forEachIndexed { index, ch ->
        put(ch, codePointToString(0x12000 + index * 2))
        put(ch.uppercaseChar(), codePointToString(0x12000 + index * 2))
    }
    put('0', codePointToString(0x12400))
    put('1', codePointToString(0x12401))
    put('2', codePointToString(0x12402))
    put('3', codePointToString(0x12403))
    put('4', codePointToString(0x12404))
    put('5', codePointToString(0x12405))
    put('6', codePointToString(0x12406))
    put('7', codePointToString(0x12407))
    put('8', codePointToString(0x12408))
    put('9', codePointToString(0x12409))
}

internal val rareStyles: List<TextTransform>
    get() = listOf(
        transform("rare_cuneiform", "楔形文字", StyleGroup.SYMBOL) { input ->
            mapEach(input) { CUNEIFORM_MAP[it] }
        },
    )
