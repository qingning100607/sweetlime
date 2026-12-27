package com.qingning.sweetlime.core

import java.nio.charset.Charset
import kotlin.test.Test
import kotlin.test.assertEquals

class TextCharsetTest {

    private val chineseBytes = "\u4e2d\u6587\u6d4b\u8bd5".toByteArray(Charset.forName("GB18030"))
    private val chineseText = "\u4e2d\u6587\u6d4b\u8bd5"

    @Test
    fun detectsUtf8() {
        assertEquals(chineseText, decodeTextBytes(chineseText.encodeToByteArray()))
    }

    @Test
    fun detectsUtf8WithBom() {
        val withBom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            chineseText.toByteArray(Charsets.UTF_8)

        assertEquals(chineseText, decodeTextBytes(withBom))
    }

    @Test
    fun detectsAndReadsGbk() {

        assertEquals(chineseText, decodeTextBytes(chineseBytes))
    }

    @Test
    fun detectsUtf16() {
        val le = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + chineseText.toByteArray(Charsets.UTF_16LE)
        assertEquals(chineseText, decodeTextBytes(le))

        val be = byteArrayOf(0xFE.toByte(), 0xFF.toByte()) + chineseText.toByteArray(Charsets.UTF_16BE)
        assertEquals(chineseText, decodeTextBytes(be))
    }
}
