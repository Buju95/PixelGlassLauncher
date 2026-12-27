package com.pixelglass.launcher

import com.pixelglass.launcher.data.repository.AppFilterParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFilterParserTest {
    @Test
    fun parsesValidAndMalformedEntriesAndNormalizesShortActivityNames() {
        val sampleXml = """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <item component="ComponentInfo{com.google.android.dialer/.extensions.GoogleDialtactsActivity}" drawable="ic_phone" />
                <item component="ComponentInfo{com.example.chat/com.example.chat.MainActivity}" drawable="ic_chat" />
                <item component="MalformedEntry" drawable="ic_bad" />
                <item component="ComponentInfo{com.example.empty/com.example.empty.Main}" drawable="" />
                <item drawable="ic_missing_component" />
                <!-- Duplicate should keep first mapping -->
                <item component="ComponentInfo{com.example.chat/com.example.chat.MainActivity}" drawable="ic_chat_dup" />
            </resources>
        """.trimIndent()

        val parsed = AppFilterParser.parseXmlText(sampleXml)
        assertEquals(2, parsed.size)
        assertEquals(
            "ic_phone",
            AppFilterParser.lookupDrawableName(
                parsed,
                "com.google.android.dialer",
                ".extensions.GoogleDialtactsActivity",
            ),
        )
        assertEquals(
            "ic_phone",
            AppFilterParser.lookupDrawableName(
                parsed,
                "com.google.android.dialer",
                "com.google.android.dialer.extensions.GoogleDialtactsActivity",
            ),
        )
        assertEquals(
            "ic_chat",
            AppFilterParser.lookupDrawableName(parsed, "com.example.chat", "com.example.chat.MainActivity"),
        )
        assertNull(AppFilterParser.lookupDrawableName(parsed, "com.unknown.app", "com.unknown.Main"))
    }

    @Test
    fun normalizeComponentKeyRejectsBlankOrInvalidInput() {
        assertNull(AppFilterParser.normalizeComponentKey(""))
        assertNull(AppFilterParser.normalizeComponentKey("ComponentInfo{/}"))
        assertNull(AppFilterParser.normalizeComponentKey("not_a_component"))
        assertTrue(
            AppFilterParser.normalizeComponentKey("ComponentInfo{com.foo/.Bar}") == "com.foo/com.foo.Bar",
        )
    }
}
