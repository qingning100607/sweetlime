package com.qingning.sweetlime.core

import kotlin.test.*

class AppBackgroundTest {
    private class Memory : KeyValueStore {
        val ints = mutableMapOf<String, Int>()
        override fun getInt(key: String, defaultValue: Int) = ints[key] ?: defaultValue
        override fun putInt(key: String, value: Int) { ints[key] = value }
        override fun getString(key: String, defaultValue: String) = defaultValue
        override fun putString(key: String, value: String) = Unit
        override fun getStringSet(key: String) = emptySet<String>()
        override fun putStringSet(key: String, values: Set<String>) = Unit
        private val flags = mutableMapOf<String, Boolean>()
        override fun getBoolean(key: String, defaultValue: Boolean) = flags[key] ?: defaultValue
        override fun putBoolean(key: String, value: Boolean) { flags[key] = value }
    }
    @Test
    fun largePhotoScalesWithoutStretching() {
        assertEquals(1920 to 2560, backgroundDimensions(6000, 8000))
        assertEquals(2560 to 1440, backgroundDimensions(7680, 4320))
        assertEquals(320 to 640, backgroundDimensions(320, 640))
        assertEquals(1 to 2560, backgroundDimensions(1, 50000))
        assertFailsWith<IllegalArgumentException> { backgroundDimensions(0, 500) }
    }
    @Test
    fun darkModeUsesBothControls() {
        val state = BackgroundState(Memory())
        assertEquals(1f, state.intensity(false))
        assertEquals(.7f, state.intensity(true))
        state.preview(BackgroundOption.Brightness, 50f)
        assertEquals(.35f, state.intensity(true))
        state.preview(BackgroundOption.Night, 0f)
        assertEquals(.5f, state.intensity(false))
        assertEquals(0f, state.intensity(true))
    }
    @Test
    fun previewCommitAndReopen() {
        val prefs = Memory()
        val state = BackgroundState(prefs)
        val option = BackgroundOption.Blur
        state.preview(option, 45.6f)
        assertEquals(46, state[option])
        assertTrue(prefs.ints.isEmpty())
        state.commit(option)
        val reopened = BackgroundState(prefs)
        assertEquals(46, reopened[option])
        assertEquals(100, reopened[BackgroundOption.Brightness])
    }
    @Test
    fun invalidPreferencesStayWithinBounds() {
        val prefs = Memory()
        prefs.ints[BackgroundOption.Blur.key] = 1000
        prefs.ints[BackgroundOption.Night.key] = -1
        val state = BackgroundState(prefs)
        assertEquals(60, state[BackgroundOption.Blur])
        assertEquals(0, state[BackgroundOption.Night])
    }
    @Test
    fun opacityDefaultsAndIndependentFrost() {
        val prefs = Memory()
        val state = BackgroundState(prefs)
        assertEquals(.55f, state.opacity(false))
        assertEquals(.42f, state.opacity(true))
        assertEquals(0, state[BackgroundOption.Frost])
        state.preview(BackgroundOption.Opacity, 20f)
        state.preview(BackgroundOption.Frost, 99f)
        state.commit(BackgroundOption.Opacity)
        state.commit(BackgroundOption.Frost)
        val loaded = BackgroundState(prefs)
        assertEquals(.2f, loaded.opacity(false))
        assertEquals(.42f, loaded.opacity(true))
        assertEquals(60, loaded[BackgroundOption.Frost])
        assertEquals(0, loaded[BackgroundOption.Blur])
    }
    @Test
    fun cropLimitsAndPersistence() {
        val p = Memory()
        val s = BackgroundState(p)
        s.crop = s.crop.change(100f, 200f, 1f, 2000f, -2000f, 10f, 50f, 100f)
        assertEquals(PictureCrop(4f, 0f, 1f), s.crop)
        s.saveCrop()
        assertEquals(s.crop, BackgroundState(p).crop)
        assertEquals(PictureCrop(), s.crop.change(100f, 200f, .5f, 1f, 1f, .01f, 0f, 0f))
    }
    @Test
    fun zoomFollowsGestureFocus() {
        assertEquals(PictureCrop(2f, .25f, .75f), PictureCrop().change(100f, 200f, .5f, 0f, 0f, 2f, 25f, 150f))
        assertEquals(PictureCrop(1f, .25f, .5f), PictureCrop().change(100f, 200f, 1f, 25f, 0f, 1f, 0f, 0f))
    }
    @Test
    fun exactValueValidatesAndPersists() {
        val prefs = Memory()
        val state = BackgroundState(prefs)
        for (option in BackgroundOption.entries) {
            assertTrue(state.setExact(option, "37"))
            assertFalse(state.setExact(option, ""))
            assertFalse(state.setExact(option, "-1"))
            assertEquals(37, BackgroundState(prefs)[option])
            assertTrue(state.setExact(option, "999"))
            assertEquals(option.max, state[option])
            assertTrue(state.setExact(option, "0"))
            assertEquals(0, state[option])
        }
    }
    @Test
    fun switchPreservesCropAndParameters() {
        val prefs = Memory()
        val state = BackgroundState(prefs)
        assertTrue(state.enabled)
        state.crop = PictureCrop(2f, .2f, .75f)
        state.saveCrop()
        state.setExact(BackgroundOption.Blur, "16")
        state.enable(false)
        val reopened = BackgroundState(prefs)
        assertFalse(reopened.enabled)
        reopened.enable(true)
        assertEquals(state.crop, reopened.crop)
        assertEquals(16, reopened[BackgroundOption.Blur])
        assertTrue(BackgroundState(prefs).enabled)
    }
    @Test
    fun neutralColorControlsPreserveExistingBrightness() {
        val state = BackgroundState(Memory())
        for (dark in listOf(false, true)) {
            val matrix = state.colorTransform(dark)
            for (i in matrix.indices) assertEquals(when (i) {
                0, 6, 12 -> state.intensity(dark)
                18 -> 1f
                else -> 0f
            }, matrix[i], .0001f)
        }
    }
    @Test
    fun colorControlsPersistAndLeaveAlphaAlone() {
        val prefs = Memory()
        val state = BackgroundState(prefs)
        state.setExact(BackgroundOption.Saturation, "0")
        state.setExact(BackgroundOption.Mask, "50")
        val matrix = BackgroundState(prefs).colorTransform(false)
        for (i in 0..2) {
            assertEquals(matrix[i], matrix[i + 5])
            assertEquals(matrix[i], matrix[i + 10])
        }
        assertEquals(.5f, matrix[0] + matrix[1] + matrix[2], .0001f)
        assertEquals(1f, matrix[18])
        state.setExact(BackgroundOption.Contrast, "0")
        assertEquals(63.75f, state.colorTransform(false)[4])
        state.setExact(BackgroundOption.Mask, "100")
        assertTrue(state.colorTransform(false).take(15).all { it == 0f })
    }
}
