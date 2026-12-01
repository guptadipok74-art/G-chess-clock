package com.example

import com.example.audio.ClockFeedback
import com.example.data.ClockPreferencesStore
import com.example.data.StoredClockConfig
import com.example.model.ClockPhase
import com.example.model.ClockSettings
import com.example.model.IncrementType
import com.example.model.PlayerSide
import com.example.model.PlayerTimeSpec
import com.example.model.TimeCategory
import com.example.model.TimeControlPreset
import com.example.ui.components.formatClockTime
import com.example.viewmodel.ChessClockViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChessClockEngineTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeStore : ClockPreferencesStore {
        private val flow = MutableStateFlow(StoredClockConfig())
        override val configFlow: Flow<StoredClockConfig> = flow
        override suspend fun saveSelectedPresetId(presetId: String) {}
        override suspend fun saveCustomPresets(presets: List<TimeControlPreset>) {}
        override suspend fun saveSettings(settings: ClockSettings) {}
        override suspend fun saveCustomBaseTimeMillis(millis: Long) {}
    }

    private class FakeFeedback : ClockFeedback {
        var tapCount = 0
        var flagCount = 0
        override fun playTap(soundEnabled: Boolean, hapticsEnabled: Boolean) {
            tapCount++
        }
        override fun playLowTimeTick(soundEnabled: Boolean) {}
        override fun playFlagFall(soundEnabled: Boolean, hapticsEnabled: Boolean) {
            flagCount++
        }
        override fun release() {}
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `default preset has zero increment and adds no bonus time`() = runTest {
        var now = 1_000L
        val vm = ChessClockViewModel(
            preferencesStore = FakeStore(),
            feedback = FakeFeedback(),
            timeMillisProvider = { now },
            autoStartLoop = false
        )
        advanceUntilIdle()

        assertEquals(0L, vm.uiState.value.preset.white.incrementMillis)
        assertEquals(600_000L, vm.uiState.value.whiteState.remainingMillis)

        vm.onPlayerTapped(PlayerSide.BLACK) // Starts White
        now += 5_000L
        vm.onPlayerTapped(PlayerSide.WHITE) // White completes move

        // 600_000 - 5_000 + 0 = 595_000ms (no increment added)
        assertEquals(595_000L, vm.uiState.value.whiteState.remainingMillis)
        assertEquals(1, vm.uiState.value.whiteState.moves)
    }

    @Test
    fun `setCustomTime sets hours minutes seconds for both players and persists on reset`() = runTest {
        val vm = ChessClockViewModel(
            preferencesStore = FakeStore(),
            feedback = FakeFeedback(),
            timeMillisProvider = { 1_000L },
            autoStartLoop = false
        )
        advanceUntilIdle()

        vm.setCustomTime(hours = 1, minutes = 30, seconds = 15)
        val expectedMs = ((1 * 3600L) + (30 * 60L) + 15L) * 1_000L

        assertEquals(expectedMs, vm.uiState.value.whiteState.remainingMillis)
        assertEquals(expectedMs, vm.uiState.value.blackState.remainingMillis)
        assertEquals(0L, vm.uiState.value.preset.white.incrementMillis)

        vm.onPlayPauseClicked()
        vm.onResetClicked()
        assertEquals(expectedMs, vm.uiState.value.whiteState.remainingMillis)
        assertEquals(expectedMs, vm.uiState.value.blackState.remainingMillis)
    }

    @Test
    fun `fischer increment adds bonus time on move completion`() = runTest {
        var now = 1_000L
        val feedback = FakeFeedback()
        val vm = ChessClockViewModel(
            preferencesStore = FakeStore(),
            feedback = feedback,
            timeMillisProvider = { now },
            autoStartLoop = false
        )
        advanceUntilIdle()

        vm.selectPreset(com.example.model.DefaultTimePresets.all.first { it.id == "blitz_3_2" })
        vm.onPlayerTapped(PlayerSide.BLACK) // Starts White
        assertEquals(ClockPhase.RUNNING, vm.uiState.value.phase)
        assertEquals(PlayerSide.WHITE, vm.uiState.value.activePlayer)

        now += 5_000L // White thinks for 5 seconds
        vm.onPlayerTapped(PlayerSide.WHITE) // White completes move

        // 180_000 - 5_000 + 2_000 = 177_000ms
        assertEquals(177_000L, vm.uiState.value.whiteState.remainingMillis)
        assertEquals(1, vm.uiState.value.whiteState.moves)
        assertEquals(PlayerSide.BLACK, vm.uiState.value.activePlayer)
        assertEquals(2, feedback.tapCount)
    }

    @Test
    fun `simple delay consumes delay before main clock`() = runTest {
        var now = 10_000L
        val vm = ChessClockViewModel(
            preferencesStore = FakeStore(),
            feedback = FakeFeedback(),
            timeMillisProvider = { now },
            autoStartLoop = false
        )
        advanceUntilIdle()

        val delayPreset = TimeControlPreset(
            id = "delay_test",
            name = "Delay 5m d5",
            category = TimeCategory.BLITZ,
            incrementType = IncrementType.SIMPLE_DELAY,
            white = PlayerTimeSpec(300_000L, 5_000L)
        )
        vm.selectPreset(delayPreset)
        vm.onPlayPauseClicked() // Starts White with 5s delay

        assertEquals(5_000L, vm.uiState.value.whiteState.activeDelayMillis)

        now += 3_000L
        vm.tickAt(now)
        assertEquals(2_000L, vm.uiState.value.whiteState.activeDelayMillis)
        assertEquals(300_000L, vm.uiState.value.whiteState.remainingMillis)

        now += 4_000L // 2s remaining delay + 2s main clock
        vm.tickAt(now)
        assertEquals(0L, vm.uiState.value.whiteState.activeDelayMillis)
        assertEquals(298_000L, vm.uiState.value.whiteState.remainingMillis)
    }

    @Test
    fun `bronstein delay refunds only up to time spent`() = runTest {
        var now = 1_000L
        val vm = ChessClockViewModel(
            preferencesStore = FakeStore(),
            feedback = FakeFeedback(),
            timeMillisProvider = { now },
            autoStartLoop = false
        )
        advanceUntilIdle()

        val bronsteinPreset = TimeControlPreset(
            id = "bronstein_test",
            name = "Bronstein 5m b5",
            category = TimeCategory.BLITZ,
            incrementType = IncrementType.BRONSTEIN,
            white = PlayerTimeSpec(300_000L, 5_000L)
        )
        vm.selectPreset(bronsteinPreset)
        vm.onPlayPauseClicked()

        now += 2_000L // Spent 2s (< 5s delay)
        vm.onPlayerTapped(PlayerSide.WHITE)
        // Refunds 2s, so stays at 300_000ms (does NOT gain extra 3s)
        assertEquals(300_000L, vm.uiState.value.whiteState.remainingMillis)

        // Black spends 8s (> 5s delay)
        now += 8_000L
        vm.onPlayerTapped(PlayerSide.BLACK)
        // 300_000 - 8_000 + 5_000 = 297_000ms
        assertEquals(297_000L, vm.uiState.value.blackState.remainingMillis)
    }

    @Test
    fun `flag fall stops clock and records flagged player`() = runTest {
        var now = 1_000L
        val feedback = FakeFeedback()
        val vm = ChessClockViewModel(
            preferencesStore = FakeStore(),
            feedback = feedback,
            timeMillisProvider = { now },
            autoStartLoop = false
        )
        advanceUntilIdle()

        vm.selectPreset(
            TimeControlPreset(
                id = "bullet_10s",
                name = "10s",
                category = TimeCategory.BULLET,
                incrementType = IncrementType.FISCHER,
                white = PlayerTimeSpec(10_000L, 0L)
            )
        )
        vm.onPlayPauseClicked()

        now += 10_500L
        vm.tickAt(now)

        assertEquals(ClockPhase.FLAGGED, vm.uiState.value.phase)
        assertEquals(PlayerSide.WHITE, vm.uiState.value.flaggedPlayer)
        assertNull(vm.uiState.value.activePlayer)
        assertEquals(0L, vm.uiState.value.whiteState.remainingMillis)
        assertEquals(1, feedback.flagCount)
    }

    @Test
    fun `time formatter handles hours minutes and tenths under 20s`() {
        assertEquals("3:00", formatClockTime(180_000L, showTenthsUnder20s = true))
        assertEquals("2:59", formatClockTime(179_000L, showTenthsUnder20s = true))
        assertEquals("0:20", formatClockTime(20_000L, showTenthsUnder20s = true))
        assertEquals("19.9", formatClockTime(19_999L, showTenthsUnder20s = true))
        assertEquals("0.0", formatClockTime(0L, showTenthsUnder20s = true))
        assertEquals("1:30:00", formatClockTime(5_400_000L, showTenthsUnder20s = true))
    }
}
