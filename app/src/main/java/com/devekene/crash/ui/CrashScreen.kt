package com.devekene.crash.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devekene.crash.R
import com.devekene.crash.game.CrashViewModel
import com.devekene.crash.game.GamePhase
import com.devekene.crash.game.GameUiState
import com.devekene.crash.game.HapticCue
import com.devekene.crash.ui.theme.CrispWhite
import com.devekene.crash.ui.theme.DeepRoadSurface
import com.devekene.crash.ui.theme.ElevatedRoadCard
import com.devekene.crash.ui.theme.EmeraldBoost
import com.devekene.crash.ui.theme.HazardAmber
import com.devekene.crash.ui.theme.MidnightAsphalt
import com.devekene.crash.ui.theme.MutedSlate
import com.devekene.crash.ui.theme.NitroCyan
import com.devekene.crash.ui.theme.OrbitronFamily
import com.devekene.crash.ui.theme.RacingCrimson
import com.devekene.crash.ui.theme.SubtleBorder
import java.util.Locale

@Composable
fun CrashGameRoute(
    viewModel: CrashViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    // 60/120fps frame-synced game loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    viewModel.stepFrame(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    // Haptic cues synced to gameplay events
    LaunchedEffect(Unit) {
        viewModel.hapticCues.collect { cue ->
            when (cue) {
                HapticCue.Steer -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                HapticCue.NearMiss -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                HapticCue.Crash -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    BackHandler(enabled = state.phase == GamePhase.PLAYING || state.phase == GamePhase.PAUSED) {
        viewModel.togglePause()
    }

    CrashGameScreen(
        state = state,
        onStartGame = viewModel::startGame,
        onSteerLeft = viewModel::steerLeft,
        onSteerRight = viewModel::steerRight,
        onTogglePause = viewModel::togglePause,
        onReturnToMenu = viewModel::returnToMenu,
        onToggleSound = viewModel::toggleSound,
        onToggleHaptics = viewModel::toggleHaptics
    )
}

@Composable
fun CrashGameScreen(
    state: GameUiState,
    onStartGame: () -> Unit,
    onSteerLeft: () -> Unit,
    onSteerRight: () -> Unit,
    onTogglePause: () -> Unit,
    onReturnToMenu: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && state.phase == GamePhase.PLAYING) {
                    when (event.key) {
                        Key.DirectionLeft, Key.A -> {
                            onSteerLeft()
                            true
                        }
                        Key.DirectionRight, Key.D -> {
                            onSteerRight()
                            true
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        // Centered adaptive viewport so the 3-lane highway preserves crisp proportions on tablets/foldables
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Main 2D Highway Canvas Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    HighwayCanvas(
                        state = state,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top Gameplay HUD
                    if (state.phase == GamePhase.PLAYING || state.phase == GamePhase.PAUSED) {
                        GameplayHud(
                            state = state,
                            onTogglePause = onTogglePause,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(WindowInsets.statusBars.asPaddingValues())
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }

                // Responsive Left / Right Steering Controls Bar during gameplay
                if (state.phase == GamePhase.PLAYING || state.phase == GamePhase.PAUSED) {
                    SteeringControlsBar(
                        onSteerLeft = onSteerLeft,
                        onSteerRight = onSteerRight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MidnightAsphalt.copy(alpha = 0.92f),
                                        MidnightAsphalt
                                    )
                                )
                            )
                            .padding(WindowInsets.navigationBars.asPaddingValues())
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }
            }

            // Menu Overlay
            AnimatedVisibility(
                visible = state.phase == GamePhase.MENU,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                MenuOverlay(
                    state = state,
                    onStartGame = onStartGame,
                    onToggleSound = onToggleSound,
                    onToggleHaptics = onToggleHaptics
                )
            }

            // Pause Overlay
            AnimatedVisibility(
                visible = state.phase == GamePhase.PAUSED,
                enter = fadeIn() + scaleIn(initialScale = 0.94f),
                exit = fadeOut() + scaleOut(targetScale = 0.94f)
            ) {
                PausedOverlay(
                    onResume = onTogglePause,
                    onRestart = onStartGame,
                    onMenu = onReturnToMenu
                )
            }

            // Crash / Game Over Overlay
            AnimatedVisibility(
                visible = state.phase == GamePhase.CRASHED,
                enter = fadeIn() + scaleIn(initialScale = 0.9f, animationSpec = spring(dampingRatio = 0.75f)),
                exit = fadeOut()
            ) {
                CrashOverlay(
                    state = state,
                    onRetry = onStartGame,
                    onMenu = onReturnToMenu
                )
            }
        }
    }
}

@Composable
private fun GameplayHud(
    state: GameUiState,
    onTogglePause: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Score + Multiplier Pill
        Surface(
            color = DeepRoadSurface.copy(alpha = 0.88f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, SubtleBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.label_score),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                    Text(
                        text = state.score.toString(),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = OrbitronFamily,
                            fontSize = 22.sp
                        ),
                        color = CrispWhite
                    )
                }

                if (state.multiplier > 1) {
                    Surface(
                        color = HazardAmber.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, HazardAmber)
                    ) {
                        Text(
                            text = "x${state.multiplier}",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                            color = HazardAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Speed & Survival Timer Pill
        Surface(
            color = DeepRoadSurface.copy(alpha = 0.88f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, SubtleBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = NitroCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = formatDuration(state.elapsedSeconds),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = OrbitronFamily),
                            color = CrispWhite
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = RacingCrimson,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${state.speedKmh} KM/H",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                    }
                }

                Surface(
                    color = ElevatedRoadCard,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePause)
                        .testTag("pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = stringResource(R.string.cd_pause),
                            tint = CrispWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SteeringControlsBar(
    onSteerLeft: () -> Unit,
    onSteerRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InstantSteerPad(
            label = "LEFT",
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = stringResource(R.string.cd_steer_left),
            accentColor = NitroCyan,
            onTrigger = onSteerLeft,
            modifier = Modifier
                .weight(1f)
                .height(84.dp)
                .testTag("steer_left_button")
        )

        InstantSteerPad(
            label = "RIGHT",
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = stringResource(R.string.cd_steer_right),
            accentColor = RacingCrimson,
            onTrigger = onSteerRight,
            modifier = Modifier
                .weight(1f)
                .height(84.dp)
                .testTag("steer_right_button")
        )
    }
}

@Composable
private fun InstantSteerPad(
    label: String,
    icon: ImageVector,
    contentDescription: String,
    accentColor: Color,
    onTrigger: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(stiffness = 900f),
        label = "steerPadScale"
    )

    Surface(
        color = if (isPressed) accentColor.copy(alpha = 0.24f) else ElevatedRoadCard,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (isPressed) 2.5.dp else 1.5.dp,
            color = if (isPressed) accentColor else accentColor.copy(alpha = 0.48f)
        ),
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .semantics(mergeDescendants = true) {
                role = Role.Button
                this.contentDescription = contentDescription
                onClick {
                    onTrigger()
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    onTrigger()
                    waitForUpOrCancellation()
                    isPressed = false
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (label == "LEFT") {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OrbitronFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = CrispWhite
                )
            } else {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OrbitronFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = CrispWhite
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
    }
}

@Composable
private fun MenuOverlay(
    state: GameUiState,
    onStartGame: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt.copy(alpha = 0.72f))
            .padding(WindowInsets.statusBars.asPaddingValues())
            .padding(WindowInsets.navigationBars.asPaddingValues())
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Utility Row (Sound & Haptics)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleSound,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(ElevatedRoadCard.copy(alpha = 0.9f))
                    .border(1.dp, SubtleBorder, CircleShape)
                    .testTag("sound_toggle_button")
            ) {
                Icon(
                    imageVector = if (state.soundEnabled) {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    },
                    contentDescription = stringResource(R.string.cd_sound_toggle),
                    tint = if (state.soundEnabled) NitroCyan else MutedSlate
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            IconButton(
                onClick = onToggleHaptics,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(ElevatedRoadCard.copy(alpha = 0.9f))
                    .border(1.dp, SubtleBorder, CircleShape)
                    .testTag("haptics_toggle_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Vibration,
                    contentDescription = stringResource(R.string.cd_haptics_toggle),
                    tint = if (state.hapticsEnabled) EmeraldBoost else MutedSlate
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Hero Card + Title
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, NitroCyan.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_crash_hero),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MidnightAsphalt.copy(alpha = 0.85f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "CRASH",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 44.sp,
                                letterSpacing = 4.sp
                            ),
                            color = CrispWhite
                        )
                        Text(
                            text = stringResource(R.string.tagline),
                            style = MaterialTheme.typography.labelSmall,
                            color = NitroCyan
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Career Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    label = stringResource(R.string.label_best_score),
                    value = state.bestScore.toString(),
                    accentColor = HazardAmber,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.label_best_time),
                    value = formatDuration(state.bestTimeSeconds),
                    accentColor = NitroCyan,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.label_runs),
                    value = state.totalRuns.toString(),
                    accentColor = RacingCrimson,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Dodge Guide Card
            Surface(
                color = DeepRoadSurface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_dodge_guide),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrispWhite,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        VehicleBadge(Icons.Rounded.DirectionsCar, "CARS", NitroCyan)
                        VehicleBadge(Icons.Rounded.LocalShipping, "TRUCKS", HazardAmber)
                        VehicleBadge(Icons.Rounded.TwoWheeler, "MOTOS", EmeraldBoost)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Primary CTA Button
        Button(
            onClick = onStartGame,
            colors = ButtonDefaults.buttonColors(
                containerColor = RacingCrimson,
                contentColor = CrispWhite
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .testTag("start_game_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.action_race_now),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = OrbitronFamily,
                    letterSpacing = 2.sp
                )
            )
        }
    }
}

@Composable
private fun PausedOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt.copy(alpha = 0.78f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = DeepRoadSurface),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, NitroCyan.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_paused),
                    style = MaterialTheme.typography.displayMedium,
                    color = CrispWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = RacingCrimson),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("resume_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onRestart,
                    border = BorderStroke(1.dp, NitroCyan),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pause_restart_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = NitroCyan)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.action_restart),
                        style = MaterialTheme.typography.labelLarge,
                        color = NitroCyan
                    )
                }
                OutlinedButton(
                    onClick = onMenu,
                    border = BorderStroke(1.dp, SubtleBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pause_menu_button")
                ) {
                    Text(
                        stringResource(R.string.action_menu),
                        style = MaterialTheme.typography.labelLarge,
                        color = MutedSlate
                    )
                }
            }
        }
    }
}

@Composable
private fun CrashOverlay(
    state: GameUiState,
    onRetry: () -> Unit,
    onMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt.copy(alpha = 0.80f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = DeepRoadSurface),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(
                width = 1.5.dp,
                color = if (state.isNewRecord) HazardAmber else RacingCrimson
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (state.isNewRecord) {
                    Surface(
                        color = HazardAmber.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(1.dp, HazardAmber)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = HazardAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.label_new_record),
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                color = HazardAmber
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.label_wipeout),
                    style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 3.sp),
                    color = RacingCrimson
                )

                Text(
                    text = state.score.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp),
                    color = CrispWhite
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = stringResource(R.string.label_time),
                        value = formatDuration(state.elapsedSeconds),
                        accentColor = NitroCyan,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = stringResource(R.string.label_near_misses),
                        value = state.nearMisses.toString(),
                        accentColor = EmeraldBoost,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = stringResource(R.string.label_best_score),
                        value = state.bestScore.toString(),
                        accentColor = HazardAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RacingCrimson,
                        contentColor = CrispWhite
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("retry_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_race_again),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = OrbitronFamily)
                    )
                }

                OutlinedButton(
                    onClick = onMenu,
                    border = BorderStroke(1.dp, SubtleBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("menu_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_menu),
                        style = MaterialTheme.typography.labelLarge,
                        color = MutedSlate
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ElevatedRoadCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = OrbitronFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VehicleBadge(
    icon: ImageVector,
    label: String,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CrispWhite
        )
    }
}

private fun formatDuration(seconds: Float): String {
    val totalTenths = (seconds * 10f).toInt().coerceAtLeast(0)
    val minutes = totalTenths / 600
    val secs = (totalTenths % 600) / 10
    val tenths = totalTenths % 10
    return String.format(Locale.US, "%02d:%02d.%d", minutes, secs, tenths)
}
