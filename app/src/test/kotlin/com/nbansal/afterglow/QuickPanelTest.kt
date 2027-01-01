package com.nbansal.afterglow

import android.content.Context
import android.os.Looper
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import org.robolectric.Shadows.shadowOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.nbansal.afterglow.panel.PanelContent
import com.nbansal.afterglow.ui.TvCanvas
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class QuickPanelTest {
    @get:Rule
    val rule = createComposeRule()

    /** A playing media session, so the Now playing card is on screen. */
    private fun play() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val session = MediaSession(context, "test")
        val controller = MediaController(context, session.sessionToken)
        shadowOf(controller).setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, "Stranger Things").build())
        shadowOf(controller).setPlaybackState(PlaybackState.Builder().setState(PlaybackState.STATE_PLAYING, 0, 1f).build())
        shadowOf(controller).setPackageName(context.packageName)
        shadowOf(context.getSystemService(MediaSessionManager::class.java)).addController(controller)
        context.getSystemService(AudioManager::class.java).setStreamVolume(AudioManager.STREAM_MUSIC, 6, 0)
    }

    @Test
    @Config(qualifiers = "w1920dp-h1080dp-mdpi")
    fun everyTileAndTheFooterFitOnScreen() {
        play()
        rule.mainClock.autoAdvance = false
        rule.setContent { TvCanvas { PanelContent(ApplicationProvider.getApplicationContext()) {} } }
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitUntil(5_000) { Thread.sleep(20); shadowOf(Looper.getMainLooper()).idle(); rule.mainClock.advanceTimeByFrame(); rule.onAllNodesWithText("Stranger Things").fetchSemanticsNodes().isNotEmpty() }
        listOf("Stranger Things", "Quick settings", "Sleep", "Sleep timer", "Wi-Fi", "Sound output", "Picture", "All settings", "Screensaver now", "Afterglow settings", "Back to close")
            .forEach { rule.onNodeWithText(it).assertIsDisplayed() }
    }
}
