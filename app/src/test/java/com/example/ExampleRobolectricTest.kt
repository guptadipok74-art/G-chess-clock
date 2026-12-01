package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.audio.ClockFeedback
import com.example.data.ClockPreferencesStore
import com.example.data.StoredClockConfig
import com.example.model.ClockSettings
import com.example.model.TimeControlPreset
import com.example.ui.screens.ChessClockScreen
import com.example.ui.theme.ChessClockTheme
import com.example.viewmodel.ChessClockViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("G-chess clock", appName)
    }

    @Test
    fun `tapping black clock panel starts white turn and opens presets sheet`() {
        val fakeStore = object : ClockPreferencesStore {
            private val flow = MutableStateFlow(StoredClockConfig())
            override val configFlow: Flow<StoredClockConfig> = flow
            override suspend fun saveSelectedPresetId(presetId: String) {}
            override suspend fun saveCustomPresets(presets: List<TimeControlPreset>) {}
            override suspend fun saveSettings(settings: ClockSettings) {}
            override suspend fun saveCustomBaseTimeMillis(millis: Long) {}
        }
        val fakeFeedback = object : ClockFeedback {
            override fun playTap(soundEnabled: Boolean, hapticsEnabled: Boolean) {}
            override fun playLowTimeTick(soundEnabled: Boolean) {}
            override fun playFlagFall(soundEnabled: Boolean, hapticsEnabled: Boolean) {}
            override fun release() {}
        }
        val viewModel = ChessClockViewModel(
            preferencesStore = fakeStore,
            feedback = fakeFeedback,
            timeMillisProvider = { 1_000L },
            autoStartLoop = false
        )

        composeRule.setContent {
            ChessClockTheme {
                ChessClockScreen(viewModel = viewModel)
            }
        }

        composeRule.onNodeWithTag("clock_panel_white").assertIsDisplayed()
        composeRule.onNodeWithTag("clock_panel_black").assertIsDisplayed()
        composeRule.onNodeWithTag("play_pause_button").assertIsDisplayed()

        // Tapping Black's pad starts White's clock
        composeRule.onNodeWithTag("clock_panel_black").performClick()
        assertEquals(com.example.model.PlayerSide.WHITE, viewModel.uiState.value.activePlayer)

        // Verify Time Controls and Settings buttons are removed; sound toggle and direct reset work
        composeRule.onNodeWithTag("presets_button").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_button").assertDoesNotExist()
        composeRule.onNodeWithTag("sound_toggle_button").assertIsDisplayed().performClick()
        assertEquals(false, viewModel.uiState.value.settings.soundEnabled)

        // Direct reset returns immediately to READY without dialog
        composeRule.onNodeWithTag("reset_button").performClick()
        assertEquals(com.example.model.ClockPhase.READY, viewModel.uiState.value.phase)
        assertEquals(null, viewModel.uiState.value.activePlayer)

        // Tapping Set Time opens hours/minutes/seconds dialog and applies custom time
        composeRule.onNodeWithTag("set_time_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("set_time_hours_input").assertIsDisplayed()
        composeRule.onNodeWithTag("set_time_minutes_input").assertIsDisplayed()
        composeRule.onNodeWithTag("set_time_seconds_input").assertIsDisplayed()
        composeRule.onNodeWithTag("set_time_hours_plus").performClick()
        composeRule.onNodeWithTag("set_time_confirm_button").performClick()
        // Initial 10m + 1h = 1h 10m = 4_200_000ms
        assertEquals(4_200_000L, viewModel.uiState.value.whiteState.remainingMillis)
        assertEquals(4_200_000L, viewModel.uiState.value.blackState.remainingMillis)
    }
}
