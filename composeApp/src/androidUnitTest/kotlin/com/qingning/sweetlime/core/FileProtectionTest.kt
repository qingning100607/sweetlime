package com.qingning.sweetlime.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FileProtectionTest {
    @Test
    fun boundedReadStopsAtFirstExtraByte() {
        val stream = ByteArray(100000).inputStream()
        assertNull(readPickedBytes(stream, 1024))
        assertEquals(100000 - 1025, stream.available())
        assertEquals(1024, readPickedBytes(ByteArray(1024).inputStream(), 1024)?.size)
    }
    @Test
    fun noBackupNoWrite() {
        val dir = kotlin.io.path.createTempDirectory().toFile()
        var opened = false
        try {
            assertFalse(guardedWrite(dir, { null }, { opened = true; null }) {})
            assertFalse(opened)
            assertTrue(dir.listFiles()!!.isEmpty())
        } finally { dir.deleteRecursively() }
    }
    @Test
    fun partialWriteRestoresOriginal() {
        val dir = kotlin.io.path.createTempDirectory().toFile()
        val file = dir.resolve("original")
        try {
            file.writeText("before")
            assertFalse(guardedWrite(dir, { file.inputStream() }, { file.outputStream() }) {
                it.write(42)
                error("interrupted")
            })
            assertEquals("before", file.readText())
            assertEquals(1, dir.listFiles()!!.size)
        } finally { dir.deleteRecursively() }
    }
}
