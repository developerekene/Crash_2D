package com.devekene.crash

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.devekene.crash.audio.ArcadeSoundEngine
import com.devekene.crash.data.GameStatsRepository
import com.devekene.crash.game.CrashViewModel
import com.devekene.crash.game.GamePhase
import com.devekene.crash.game.Lane
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CrashRobolectricTest {

    @Test
    fun `app name and package match com devekene crash`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Crash", context.getString(R.string.app_name))
        assertEquals("com.devekene.crash", context.packageName)
    }

    @Test
    fun `player starts in center lane and steers left and right cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundEngine = ArcadeSoundEngine().apply { enabled = false }
        val viewModel = CrashViewModel(GameStatsRepository(context), soundEngine)

        viewModel.startGame()
        assertEquals(GamePhase.PLAYING, viewModel.uiState.value.phase)
        assertEquals(Lane.CENTER, viewModel.uiState.value.targetLane)

        viewModel.steerLeft()
        assertEquals(Lane.LEFT, viewModel.uiState.value.targetLane)

        viewModel.steerRight()
        assertEquals(Lane.CENTER, viewModel.uiState.value.targetLane)

        viewModel.steerRight()
        assertEquals(Lane.RIGHT, viewModel.uiState.value.targetLane)

        // Advance simulation frames to verify smooth interpolation and traffic spawning
        repeat(80) {
            viewModel.stepFrame(0.016f)
        }
        assertTrue(viewModel.uiState.value.playerLanePosition > 1.8f)
        assertTrue(viewModel.uiState.value.traffic.isNotEmpty())
    }
}
