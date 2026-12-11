package com.qingning.sweetlime.core

import kotlin.test.Test
import kotlin.test.assertEquals

class LatinScriptTest {

    private val script = TransformRegistry.byId("latin_script")

    @Test
    fun lowercaseGBecomesUppercaseScriptG() {
        val style = script ?: error("latin_script 不存在")
        assertEquals("\uD835\uDCA2", style.transform("g"), "小写 g 应转成大写花体 G")
    }

    @Test
    fun bothCaseGShareTheUppercaseGlyph() {
        val style = script ?: error("latin_script 不存在")
        assertEquals(style.transform("G"), style.transform("g"))
    }

    @Test
    fun otherLettersKeepTheirScriptForms() {
        val style = script ?: error("latin_script 不存在")
        assertEquals("\u212F", style.transform("e"))
        assertEquals("\u2134", style.transform("o"))
    }
}
