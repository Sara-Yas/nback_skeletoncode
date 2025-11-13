package mobappdev.example.nback_cimpl.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mobappdev.example.nback_cimpl.ui.viewmodels.FakeVM
import mobappdev.example.nback_cimpl.ui.viewmodels.GameType
import mobappdev.example.nback_cimpl.ui.viewmodels.GameViewModel

@Composable
fun GameScreen(
    vm: GameViewModel,
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {}
) {
    val gameState by vm.gameState.collectAsState()
    val score by vm.score.collectAsState()
    val currentEventIndex by vm.currentEventIndex.collectAsState()
    val gameSettings by vm.gameSettings.collectAsState()
    val currentGridSize by rememberUpdatedState(gameSettings.gridSize)
    val isGameOver by vm.isGameOver.collectAsState()


    LaunchedEffect(Unit) {
        vm.startGame()
    }

    DisposableEffect(Unit) {
        onDispose {
            vm.shutdown()
            vm.consumeIsGameOver()
        }
    }


    LaunchedEffect(isGameOver) {
        if (isGameOver) {
            onNavigateBack()
            vm.consumeIsGameOver()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceAround
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Score: $score",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Event ${currentEventIndex + 1} of ${gameSettings.nrOfEvents}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val totalProgress =
                if (gameSettings.nrOfEvents > 0)
                    (currentEventIndex + 1).toFloat() / gameSettings.nrOfEvents
                else 0f

            val animatedTotalProgress by animateFloatAsState(
                targetValue = totalProgress,
                label = "eventProgress"
            )

            LinearProgressIndicator(
                progress = animatedTotalProgress,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .height(12.dp)
                    .clip(MaterialTheme.shapes.medium),
                color = Color(0xFFFFD600),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
        GameGrid(eventValue = gameState.eventValue,
            gridSize = currentGridSize)
        
        MatchButtons(
            vm = vm,
            buttonsEnabled = currentEventIndex >= vm.nBack
        )
    }
}

@Composable
fun GameGrid(eventValue: Int, gridSize: Int ) {
    Column {
        repeat(gridSize) { rowIndex ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(gridSize) { colIndex ->
                    val squareIndex = rowIndex * gridSize + colIndex
                    val isHighlighted = (squareIndex == eventValue - 1)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(4.dp)
                            .border(2.dp, Color.Gray)
                            .background(if (isHighlighted) Color.Yellow else Color.LightGray)
                    )
                }
            }
        }
    }
}

@Composable
fun MatchButtons(
    vm: GameViewModel,
    buttonsEnabled: Boolean
) {
    val gameState by vm.gameState.collectAsState()
    val score by vm.score.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    val isAudioGame = gameState.gameType == GameType.Audio || gameState.gameType == GameType.AudioVisual
    val isVisualGame = gameState.gameType == GameType.Visual || gameState.gameType == GameType.AudioVisual

    var visualError by remember { mutableStateOf(false) }
    var audioError by remember { mutableStateOf(false) }

    val visualButtonColor by animateColorAsState(
        targetValue = if (visualError) Color.Red else MaterialTheme.colorScheme.primary,
        label = "visualFeedback"
    )
    val audioButtonColor by animateColorAsState(
        targetValue = if (audioError) Color.Red else MaterialTheme.colorScheme.primary,
        label = "audioFeedback"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Button(
            onClick = {
                val preScore = score
                vm.checkMatch()
                coroutineScope.launch {
                    delay(75)
                    if (vm.score.value == preScore) {
                        visualError = true
                        delay(200)
                        visualError = false
                    }
                }
            },
            enabled = buttonsEnabled && isVisualGame,
            colors = ButtonDefaults.buttonColors(containerColor = visualButtonColor)
        ) {
            Text("Visual Match", fontSize = 18.sp)
        }

        Button(
            onClick = {
                val preScore = score
                vm.checkAudioMatch()
                coroutineScope.launch {
                    delay(75)
                    if (vm.score.value == preScore) {
                        audioError = true
                        delay(200)
                        audioError = false
                    }
                }
            },
            enabled = buttonsEnabled && isAudioGame,
            colors = ButtonDefaults.buttonColors(containerColor = audioButtonColor)
        ) {
            Text("Audio Match", fontSize = 18.sp)
        }
    }
}

@Preview
@Composable
fun GameScreenPreview() {
    GameScreen(vm = FakeVM())
}
