package com.swpad.community
import org.junit.Assert.assertEquals
import org.junit.Test
class WritingToolsTest {
    @Test fun tamilWords() = assertEquals(3, WritingTools.wordCount("வணக்கம் தமிழ் உலகம்!"))
    @Test fun empty() = assertEquals(0, WritingTools.wordCount(" \n!"))
    @Test fun mixed() = assertEquals(3, WritingTools.wordCount("தமிழ், English 123"))
    @Test fun replace() = assertEquals("தமிழ் தமிழ்", WritingTools.replaceAll("கதை கதை", "கதை", "தமிழ்"))
    @Test fun literalSearch() = assertEquals(2, WritingTools.occurrences("a.b.c", "."))
    @Test fun emptySearch() = assertEquals("abc", WritingTools.replaceAll("abc", "", "x"))
    @Test fun unicode() = assertEquals(2, WritingTools.characterCount("😀அ"))
}
