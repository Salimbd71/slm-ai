package com.slm.slmai

import com.slm.slmai.domain.command.AccessibilityActionType
import com.slm.slmai.domain.command.AssistantIntentAction
import com.slm.slmai.domain.command.CommandResolution
import com.slm.slmai.domain.command.LocalCommandEngine
import com.slm.slmai.domain.model.InstalledAppInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalCommandEngineTest {

    private val engine = LocalCommandEngine()

    private val sampleApps = listOf(
        InstalledAppInfo("com.whatsapp", "WhatsApp", "whatsapp"),
        InstalledAppInfo("com.google.android.youtube", "YouTube", "youtube"),
        InstalledAppInfo("com.spotify.music", "Spotify", "spotify"),
        InstalledAppInfo("com.facebook.katana", "Facebook", "facebook"),
        InstalledAppInfo("org.telegram.messenger", "Telegram", "telegram"),
    )

    @Test
    fun `compound english youtube command extracts song query`() {
        val res = engine.resolveSingle(
            "Open YouTube and play Shah Rukh Khan songs",
            sampleApps,
        )
        assertTrue(res is CommandResolution.LocalAction)
        val local = res as CommandResolution.LocalAction
        assertTrue(local.action is AssistantIntentAction.YouTubeSearchAndPlay)
        val yt = local.action as AssistantIntentAction.YouTubeSearchAndPlay
        assertEquals("Shah Rukh Khan songs", yt.query)
    }

    @Test
    fun `bangla youtube command extracts query and responds in bangla`() {
        val res = engine.resolveSingle(
            "ইউটিউব খোলো আর অরিজিৎ সিং এর গান চালাও",
            sampleApps,
        )
        assertTrue(res is CommandResolution.LocalAction)
        val local = res as CommandResolution.LocalAction
        assertEquals("bn", local.languageTag)
        assertTrue(local.action is AssistantIntentAction.YouTubeSearchAndPlay)
        val yt = local.action as AssistantIntentAction.YouTubeSearchAndPlay
        assertTrue(yt.query.contains("অরিজিৎ সিং"))
    }

    @Test
    fun `unclear pronunciation banglish app launch matches WhatsApp`() {
        val res = engine.resolveSingle("watsap kholo", sampleApps)
        assertTrue(res is CommandResolution.LocalAction)
        val local = res as CommandResolution.LocalAction
        assertTrue(local.action is AssistantIntentAction.LaunchApp)
        assertEquals(
            "com.whatsapp",
            (local.action as AssistantIntentAction.LaunchApp).app.packageName,
        )
    }

    @Test
    fun `bangla script transliteration matches Telegram automatically`() {
        val res = engine.resolveSingle("টেলিগ্রাম ওপেন করো", sampleApps)
        assertTrue(res is CommandResolution.LocalAction)
        val local = res as CommandResolution.LocalAction
        assertTrue(local.action is AssistantIntentAction.LaunchApp)
        assertEquals(
            "org.telegram.messenger",
            (local.action as AssistantIntentAction.LaunchApp).app.packageName,
        )
    }

    @Test
    fun `fuzzy phonetic typo matches Spotify`() {
        val res = engine.resolveSingle("open spottify", sampleApps)
        assertTrue(res is CommandResolution.LocalAction)
        val local = res as CommandResolution.LocalAction
        assertTrue(local.action is AssistantIntentAction.LaunchApp)
        assertEquals(
            "com.spotify.music",
            (local.action as AssistantIntentAction.LaunchApp).app.packageName,
        )
    }

    @Test
    fun `bangla accessibility back command resolves`() {
        val res = engine.resolveSingle("ব্যাক যাও", sampleApps)
        assertTrue(res is CommandResolution.LocalAction)
        val local = res as CommandResolution.LocalAction
        assertEquals("bn", local.languageTag)
        assertEquals(
            AssistantIntentAction.AccessibilityControl(AccessibilityActionType.BACK),
            local.action,
        )
    }

    @Test
    fun `bangla time query resolves locally`() {
        val res = engine.resolveSingle("এখন কয়টা বাজে", sampleApps)
        assertTrue(res is CommandResolution.LocalAction)
        val local = res as CommandResolution.LocalAction
        assertEquals(AssistantIntentAction.SpeakTime, local.action)
        assertEquals("bn", local.languageTag)
    }

    @Test
    fun `conversational question falls back to AI`() {
        val res = engine.resolveSingle("Explain quantum computing simply", sampleApps)
        assertTrue(res is CommandResolution.NeedsAiFallback)
    }
}
