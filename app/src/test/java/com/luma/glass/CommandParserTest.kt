package com.luma.glass

import com.luma.glass.ai.CommandParser
import com.luma.glass.ai.LauncherAction
import org.junit.Assert.*
import org.junit.Test

class CommandParserTest {
    @Test fun open_app() = assertEquals(listOf(LauncherAction.OpenApp("youtube")), CommandParser.parse("Open YouTube."))
    @Test fun blue_and_darker() {
        val r = CommandParser.parse("Make the glass blue and darker")
        assertTrue(r.any { it is LauncherAction.SetAccent })
        assertTrue(r.any { it is LauncherAction.AdjustGlass && it.delta < 0 })
    }
    @Test fun icon_large() = assertEquals(listOf(LauncherAction.SetIconSize(68)), CommandParser.parse("set icon size to large"))
    @Test fun gibberish_is_unknown() = assertEquals(listOf(LauncherAction.Unknown), CommandParser.parse("delete all files"))
}
