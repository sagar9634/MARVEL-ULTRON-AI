package com.example

import com.example.data.local.QuickShortcutEntity
import com.example.engine.CommandRouter
import com.example.engine.MathEvaluator
import com.example.engine.UltronCommand
import com.example.engine.VolumeDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UltronEngineTest {

    @Test
    fun mathEvaluator_handlesNaturalLanguageMultiply() {
        val result = MathEvaluator.tryEvaluate("Calculate 25 multiplied by 45")
        assertNotNull(result)
        assertEquals("1125", result?.formattedValue)
    }

    @Test
    fun mathEvaluator_handlesComplexExpressionAndSqrt() {
        val result = MathEvaluator.tryEvaluate("(10 + 5) * 4 + sqrt(144)")
        assertNotNull(result)
        assertEquals("72", result?.formattedValue)
    }

    @Test
    fun mathEvaluator_handlesPercentOf() {
        val result = MathEvaluator.tryEvaluate("What is 20 percent of 250?")
        assertNotNull(result)
        assertEquals("50", result?.formattedValue)
    }

    @Test
    fun commandRouter_parsesCoreVoiceCommands() {
        assertTrue(CommandRouter.parse("Hey Ultron") is UltronCommand.WakeAck)
        assertTrue(CommandRouter.parse("Tell me today's date") is UltronCommand.TellDate)
        assertEquals(UltronCommand.Flashlight(true), CommandRouter.parse("Turn on flashlight"))
        assertEquals(UltronCommand.Flashlight(false), CommandRouter.parse("Turn off torch"))
        assertEquals(UltronCommand.AdjustVolume(VolumeDirection.UP), CommandRouter.parse("Increase volume"))
        assertEquals(UltronCommand.OpenApp("youtube"), CommandRouter.parse("Open YouTube"))
        assertEquals(UltronCommand.OpenApp("whatsapp"), CommandRouter.parse("Open WhatsApp"))
        assertEquals(UltronCommand.OpenApp("chrome"), CommandRouter.parse("Open Chrome"))
    }

    @Test
    fun commandRouter_parsesAlarmAndShortcuts() {
        val alarm = CommandRouter.parse("Set an alarm for 6:30 am") as UltronCommand.SetAlarm
        assertEquals(6, alarm.hour)
        assertEquals(30, alarm.minute)

        val customShortcut = QuickShortcutEntity(
            id = 1,
            title = "Flash",
            voiceTrigger = "beacon",
            actionType = "AUTOMATION",
            payload = "torch_on"
        )
        val matched = CommandRouter.parse("Hey Ultron activate beacon", listOf(customShortcut))
        assertTrue(matched is UltronCommand.RunShortcut)
    }

    @Test
    fun mcqJsonParser_parsesValidArray() {
        val json = """
            [
              {
                "question": "2 + 2 = ?",
                "options": ["3", "4", "5", "6"],
                "correctIndex": 1,
                "explanation": "Basic addition."
              }
            ]
        """.trimIndent()
        val parsed = com.example.engine.McqParser.parseJson(json)
        assertEquals(1, parsed.size)
        assertEquals(1, parsed.first().correctIndex)
        assertEquals("4", parsed.first().options[1])
    }
}
