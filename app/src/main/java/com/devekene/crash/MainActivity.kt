package com.devekene.crash

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.devekene.crash.audio.ArcadeSoundEngine
import com.devekene.crash.data.GameStatsRepository
import com.devekene.crash.game.CrashViewModel
import com.devekene.crash.ui.CrashGameRoute
import com.devekene.crash.ui.theme.CrashTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val statsRepository = GameStatsRepository(applicationContext)
        val soundEngine = ArcadeSoundEngine()

        setContent {
            CrashTheme {
                val viewModel: CrashViewModel = viewModel(
                    factory = CrashViewModel.Factory(
                        statsRepository = statsRepository,
                        soundEngine = soundEngine
                    )
                )
                CrashGameRoute(viewModel = viewModel)
            }
        }
    }
}
