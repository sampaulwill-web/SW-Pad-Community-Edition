package com.swpad.community

object WritingTools {
    private val wordPattern = Regex("[\\p{L}\\p{N}\\p{M}]+(?:['’][\\p{L}\\p{N}\\p{M}]+)*")
    fun wordCount(text: String): Int = wordPattern.findAll(text).count()
    fun characterCount(text: String): Int = text.codePointCount(0, text.length)
    fun replaceAll(text: String, search: String, replacement: String): String =
        if (search.isEmpty()) text else text.replace(search, replacement)
    fun occurrences(text: String, search: String): Int {
        if (search.isEmpty()) return 0
        var count = 0
        var start = 0
        while (true) {
            val found = text.indexOf(search, start)
            if (found < 0) return count
            count++
            start = found + search.length
        }
    }
}
