package com.qingning.sweetlime.core.tools

object CssGradient {


    fun linear(angle: Int, start: String, end: String): String {
        val a = start.trim().ifEmpty { "#FF5722" }
        val b = end.trim().ifEmpty { "#2196F3" }
        return "background: linear-gradient(${angle}deg, $a 0%, $b 100%);"
    }
}
