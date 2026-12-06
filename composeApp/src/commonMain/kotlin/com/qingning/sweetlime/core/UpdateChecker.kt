package com.qingning.sweetlime.core

object UpdateChecker {

    const val FEED_URL: String = "https://api.github.com/repos/qingning100607/sweetlime/releases/latest"

    const val FALLBACK_FEED_URL: String =
        "https://raw.githubusercontent.com/qingning100607/sweetlime/master/version.json"

    const val FALLBACK_MIRROR_URL: String =
        "https://cdn.jsdelivr.net/gh/qingning100607/sweetlime@master/version.json"

    const val RELEASES_PAGE_URL: String =
        "https://github.com/qingning100607/sweetlime/releases"

    const val REPO_URL: String = "https://github.com/qingning100607/sweetlime"

    data class Feed(
        val version: String,

        val pageUrl: String? = null,

        val apkUrl: String? = null,
        val notes: String? = null,
    )

    sealed interface Result {

        data class NotConfigured(val current: String) : Result

        data class Failed(val current: String) : Result

        data class UpToDate(val current: String) : Result

        data class Newer(
            val latest: String,
            val current: String,
            val releaseUrl: String? = null,

            val apkUrl: String? = null,
            val notes: String? = null,
        ) : Result
    }

    suspend fun check(): Result {
        val current = APP_VERSION

        var feed = parseFeed(httpGetText(FEED_URL).orEmpty())

        for (mirror in listOf(FALLBACK_FEED_URL, FALLBACK_MIRROR_URL)) {
            if (feed != null && !feed.notes.isNullOrBlank()) break
            val fallback = parseFeed(httpGetText(mirror).orEmpty()) ?: continue
            feed = if (feed == null) {
                fallback
            } else {
                feed.copy(
                    notes = feed.notes ?: fallback.notes,
                    apkUrl = feed.apkUrl ?: fallback.apkUrl,
                    pageUrl = feed.pageUrl ?: fallback.pageUrl,
                )
            }
        }
        val latest = feed?.version ?: return Result.Failed(current)
        return if (compareVersions(latest, current) > 0) {
            Result.Newer(latest, current, feed.pageUrl, feed.apkUrl, feed.notes)
        } else {
            Result.UpToDate(current)
        }
    }

    fun homeBanner(result: Result?, dismissedVersion: String): Result.Newer? =
        (result as? Result.Newer)?.takeIf {
            it.latest.isNotBlank() && it.latest != dismissedVersion
        }

    internal fun parseLatest(text: String): Pair<String, String?>? =
        parseFeed(text)?.let { it.version to it.pageUrl }

    internal fun parseFeed(text: String): Feed? {
        if (text.isBlank()) return null
        val apk = apkLink(text)
        val notes = bodyText(text)
        TAG_PATTERN.find(text)?.let { return Feed(it.groupValues[1], releaseLink(text), apk, notes) }
        KEYED_VERSION_PATTERN.find(text)?.let {
            return Feed(it.groupValues[1], releaseLink(text), apk, notes)
        }

        if (ERROR_BODY_PATTERN.containsMatchIn(text)) return null

        VERSION_PATTERN.find(text)?.let { return Feed(it.value, releaseLink(text), apk, notes) }
        return null
    }

    private fun apkLink(text: String): String? =
        (APK_URL_PATTERN.find(text) ?: KEYED_APK_PATTERN.find(text))?.groupValues?.getOrNull(1)

    private fun bodyText(text: String): String? {
        val matched = BODY_PATTERN.find(text) ?: KEYED_NOTES_PATTERN.find(text)
        if (matched != null) return cleanupNotes(decodeEscapes(matched.groupValues[1]))
        val fromArray = notesArrayText(text)
        if (fromArray != null) return fromArray
        return cleanupNotes(decodeEscapes(text))
    }

    private fun decodeEscapes(raw: String): String {
        val out = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '\\' && i + 1 < raw.length) {
                when (val next = raw[i + 1]) {
                    'n' -> out.append('\n')
                    'r' -> out.append('\r')
                    't' -> out.append('\t')
                    'b' -> out.append('\b')
                    '"' -> out.append('"')
                    '\\' -> out.append('\\')
                    '/' -> out.append('/')
                    'u' -> {
                        val hex = raw.substring(i + 2, minOf(i + 6, raw.length))
                        errorBody(hex)?.let { out.append(it) }
                        i += 4
                    }
                    else -> out.append(next)
                }
                i += 2
            } else {
                out.append(ch)
                i++
            }
        }
        return out.toString()
    }

    private fun errorBody(hex: String): Char? = hex.toIntOrNull(16)?.toChar()

    private fun cleanupNotes(raw: String): String? {
        val lines = raw.split('\n')
            .map { it.trimEnd() }
            .filterNot { it.trimStart().startsWith('#') }
        return lines.joinToString("\n").trim().ifBlank { null }
    }

    private fun notesArrayText(text: String): String? {
        val key = NOTES_ARRAY_KEY.find(text) ?: return null
        val bracket = text.indexOf('[', key.range.last + 1)
        if (bracket < 0) return null
        var depth = 0
        var index = bracket
        var inString = false
        var end = -1
        while (index < text.length) {
            val ch = text[index]
            if (inString) {
                if (ch == '\\') {
                    index += 2
                    continue
                }
                if (ch == '"') inString = false
                index++
                continue
            }
            when (ch) {
                '"' -> inString = true
                '[' -> depth++
                ']' -> {
                    depth--
                    if (depth == 0) {
                        end = index
                    }
                }
            }
            if (end >= 0) break
            index++
        }
        if (end < 0) return null
        val body = text.substring(bracket + 1, end)
        val items = mutableListOf<String>()
        var cursor = 0
        while (cursor < body.length) {
            val quote = body.indexOf('"', cursor)
            if (quote < 0) break
            var i = quote + 1
            val sb = StringBuilder()
            while (i < body.length) {
                val ch = body[i]
                if (ch == '\\' && i + 1 < body.length) {
                    when (val next = body[i + 1]) {
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'b' -> sb.append('\b')
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'u' -> {
                            val hex = body.substring(i + 2, minOf(i + 6, body.length))
                            errorBody(hex)?.let { sb.append(it) }
                            i += 4
                        }
                        else -> sb.append(next)
                    }
                    i += 2
                    continue
                }
                if (ch == '"') {
                    i++
                    break
                }
                sb.append(ch)
                i++
            }
            items.add(sb.toString())
            cursor = i
        }
        if (items.isEmpty()) return null
        return cleanupNotes(items.joinToString("\n") { "- $it" })
    }

    private fun releaseLink(text: String): String? {
        val match = RELEASE_URL_PATTERN.find(text) ?: FALLBACK_URL_PATTERN.find(text)
        return match?.groupValues?.getOrNull(1)
    }

    internal fun compareVersions(a: String, b: String): Int {
        val x = a.split('.').map { it.toIntOrNull() ?: 0 }
        val y = b.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) {
            val r = (x.getOrNull(i) ?: 0).compareTo(y.getOrNull(i) ?: 0)
            if (r != 0) return r
        }
        return 0
    }

    private val TAG_PATTERN = Regex("\"tag_name\"\\s*:\\s*\"v?([0-9]+(?:\\.[0-9]+)*)\"")

    private val RELEASE_URL_PATTERN = Regex("\"html_url\"\\s*:\\s*\"(https://github\\.com/[^\"]+)\"")

    private val FALLBACK_URL_PATTERN = Regex("\"url\"\\s*:\\s*\"(https://github\\.com/[^\"]+)\"")

    private val APK_URL_PATTERN = Regex("\"browser_download_url\"\\s*:\\s*\"(https://[^\"]+\\.apk)\"")

    private val BODY_PATTERN = Regex("\"body\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")

    private val KEYED_NOTES_PATTERN = Regex("\"notes\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")

    private val NOTES_ARRAY_KEY = Regex("\"notes\"\\s*:")

    private val KEYED_APK_PATTERN = Regex("\"apk\"\\s*:\\s*\"(https://[^\"]+)\"")

    private val KEYED_VERSION_PATTERN = Regex("\"version\"\\s*:\\s*\"v?([0-9]+(?:\\.[0-9]+)*)\"")

    private val ERROR_BODY_PATTERN = Regex("\"(message|documentation_url)\"\\s*:")

    private val VERSION_PATTERN = Regex("[0-9]+(\\.[0-9]+)+")
}