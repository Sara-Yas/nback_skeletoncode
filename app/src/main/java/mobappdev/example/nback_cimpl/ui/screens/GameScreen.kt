package mobappdev.example.nback_cimpl.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mobappdev.example.nback_cimpl.ui.viewmodels.FakeVM
import mobappdev.example.nback_cimpl.ui.viewmodels.GameType
import mobappdev.example.nback_cimpl.ui.viewmodels.GameViewModel

@Composable
fun GameScreen(vm: GameViewModel, modifier: Modifier = Modifier) {
    val gameState by vm.gameState.collectAsState()
    val score by vm.score.collectAsState()
    val currentEventIndex by vm.currentEventIndex.collectAsState()
    val gameSettings by vm.gameSettings.collectAsState()

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceAround
    ) {
        // Top section with Score and Event Counter
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "Score: $score", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            // Requirement: Information on the state in an ongoing round
            Text(
                text = "Event: ${currentEventIndex + 1} / ${gameSettings.nrOfEvents}",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // Middle section with the 3x3 Grid
        // Requirement: Show the visual stimuli in a 3x3 grid.
        GameGrid(eventValue = gameState.eventValue)

        // Bottom section with Match Buttons
        // Requirement: Users controls to input an n-back match.
        MatchButtons(
            onVisualMatch = { vm.checkMatch() },
            onAudioMatch = { vm.checkAudioMatch() },
            isDualMode = gameState.gameType == GameType.AudioVisual,
            buttonsEnabled = currentEventIndex >= vm.nBack
        )
    }
}

@Composable
fun GameGrid(eventValue: Int, gridSize: Int = 3) {
    Column {
        repeat(gridSize) { rowIndex ->
            Row {
                repeat(gridSize) { colIndex ->
                    val squareIndex = rowIndex * gridSize + colIndex
                    val isHighlighted = (squareIndex == eventValue)
                    Box(
                        modifier = Modifier
                            .size(100.dp)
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
    onVisualMatch: () -> Unit,
    onAudioMatch: () -> Unit,
    isDualMode: Boolean,
    buttonsEnabled: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Button(onClick = onVisualMatch, enabled = buttonsEnabled) {
            Text("Visual Match", fontSize = 18.sp)
        }
        Button(onClick = onAudioMatch, enabled = isDualMode && buttonsEnabled) {
            Text("Audio Match", fontSize = 18.sp)
        }
    }
}

@Preview
@Composable
fun GameScreenPreview() {
    GameScreen(vm = FakeVM())
}
