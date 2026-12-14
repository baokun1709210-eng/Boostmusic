package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.ExportFormat
import com.example.model.StudioTab
import com.example.ui.components.MiniTransportBar
import com.example.ui.components.StudioHeader
import com.example.ui.components.StudioTabStrip
import com.example.ui.screens.BoostTabScreen
import com.example.ui.screens.BrightTabScreen
import com.example.ui.screens.CompTabScreen
import com.example.ui.screens.EqTabScreen
import com.example.ui.screens.ExportTabScreen
import com.example.ui.screens.FxTabScreen
import com.example.ui.screens.MoreTabScreen
import com.example.ui.screens.PlayTabScreen
import com.example.ui.screens.PreampTabScreen
import com.example.ui.screens.SpatialTabScreen
import com.example.ui.screens.SplitTabScreen
import com.example.ui.screens.VocalTabScreen
import com.example.ui.screens.VoiceTabScreen
import com.example.ui.screens.fmtTimeMs
import com.example.ui.theme.BoostProTheme
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.StudioBg
import com.example.ui.theme.TextMuted
import com.example.viewmodel.BoostProViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BoostProTheme {
                BoostProApp()
            }
        }
    }
}

@Composable
fun BoostProApp(viewModel: BoostProViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val spectrumBars by viewModel.spectrumBars.collectAsStateWithLifecycle()

    var toastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            toastMessage = msg
        }
    }
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2600L)
            toastMessage = null
        }
    }

    // Return to main Play tab on back press when inspecting DSP tabs
    BackHandler(enabled = activeTab != StudioTab.PLAY) {
        viewModel.selectTab(StudioTab.PLAY)
    }

    val openAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.loadAudioUri(uri)
        }
    }

    val createExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            if (state.exportFormat == ExportFormat.MP3) "audio/mpeg" else "audio/wav"
        )
    ) { uri ->
        if (uri != null) {
            viewModel.exportAudio(targetUri = uri, quickMp3 = false)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        StudioBg,
                        Color(0xFF100E1B),
                        StudioBg
                    )
                )
            )
    ) {
        // Subtle ambient studio glow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            NeonCrimson.copy(alpha = 0.08f),
                            ElectricViolet.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val isWide = maxWidth >= 840.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = if (isWide) 760.dp else 560.dp)
                        .fillMaxSize()
                ) {
                    StudioHeader()
                    Spacer(Modifier.height(10.dp))

                    StudioTabStrip(
                        activeTab = activeTab,
                        onSelectTab = { viewModel.selectTab(it) }
                    )

                    if (state.isLoaded && activeTab != StudioTab.PLAY) {
                        Spacer(Modifier.height(8.dp))
                        val frac = if (state.durationMs > 0) {
                            state.currentPosMs.toFloat() / state.durationMs
                        } else 0f
                        MiniTransportBar(
                            fileName = state.fileName,
                            isPlaying = state.isPlaying,
                            progressFraction = frac,
                            timeLabel = "${fmtTimeMs(state.currentPosMs)} / ${fmtTimeMs(state.durationMs)}",
                            onTogglePlay = { viewModel.togglePlay() },
                            onOpenPlayTab = { viewModel.selectTab(StudioTab.PLAY) }
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                    ) {
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "tabContent"
                        ) { tab ->
                            when (tab) {
                                StudioTab.PLAY -> PlayTabScreen(
                                    state = state,
                                    spectrumBars = spectrumBars,
                                    onPickFile = { openAudioLauncher.launch(arrayOf("audio/*")) },
                                    viewModel = viewModel
                                )
                                StudioTab.BOOST -> BoostTabScreen(state, viewModel)
                                StudioTab.BRIGHT -> BrightTabScreen(state, viewModel)
                                StudioTab.VOCAL -> VocalTabScreen(state, viewModel)
                                StudioTab.PREAMP -> PreampTabScreen(state, viewModel)
                                StudioTab.EQ -> EqTabScreen(state, viewModel)
                                StudioTab.VOICE -> VoiceTabScreen(state, viewModel)
                                StudioTab.FX -> FxTabScreen(state, viewModel)
                                StudioTab.COMP -> CompTabScreen(state, viewModel)
                                StudioTab.SPATIAL -> SpatialTabScreen(state, viewModel)
                                StudioTab.SPLIT -> SplitTabScreen(state, viewModel)
                                StudioTab.EXPORT -> ExportTabScreen(
                                    state = state,
                                    onExportToUriPicker = {
                                        createExportLauncher.launch(viewModel.suggestedExportFileName(false))
                                    },
                                    viewModel = viewModel
                                )
                                StudioTab.MORE -> MoreTabScreen(state, viewModel)
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 24.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Made by ",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "Kuro",
                                color = NeonCrimson,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp
                            )
                            Text(
                                text = " · Tag ",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "K I N G",
                                color = NeonCrimson,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                        }
                    }
                }
            }
        }

        // Floating Studio Toast
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xF01E1E2A),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                shadowElevation = 12.dp
            ) {
                Text(
                    text = toastMessage.orEmpty(),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}
