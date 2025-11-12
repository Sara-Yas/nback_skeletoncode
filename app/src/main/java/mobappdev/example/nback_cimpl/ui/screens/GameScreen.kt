// Path: app/src/main/java/mobappdev/example/nback_cimpl/ui/screens/GameScreen.kt

package mobappdev.example.nback_cimpl.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import mobappdev.example.nback_cimpl.ui.viewmodels.GameViewModel

/**
 * This is the Game screen composable.
 *
 * It is the user-interface for the actual N-back game.
 * It displays the score, the game grid, and the match buttons.
 * It gets all its data from the GameViewModel.
 *
 * Date: 28-09-2023
 * Author: Your Name
 */

@Composable
fun GameScreen(
    vm: GameViewModel,
    modifier: Modifier = Modifier
) {
    // These lines subscribe the UI to the data in your ViewModel.
    // When the values in the VM change, this UI will automatically "recompose" (redraw).
    val gameState by vm.gameState.collectAsState()
    val score by vm.score.collectAsState()
    //val highscore by vm.highscore.collectAsState() // Not needed on this screen

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Score Display
        ScoreDisplay(score = score)

        Spacer(modifier = Modifier.height(64.dp))

        // 2. The Game Grid (as required by the assignment)
        GameGrid(eventValue = gameState.eventValue)

        Spacer(modifier = Modifier.weight(1f)) // Pushes buttons to the bottom

        // 3. Match Buttons
        MatchButtons(
            onVisualMatch = { vm.checkMatch() }, // This calls the function in your VM
            onAudioMatch = { /* vm.checkAudioMatch() -> For higher grade */ }
        )
    }
}

@Composable
fun ScoreDisplay(score: Int) {
    Text(
        text = "Score: $score",
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold
    )
}

@Composable
fun GameGrid(eventValue: Int, gridSize: Int = 3) {
    Column {
        // Create a 3x3 grid of squares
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
                            // Highlight the box if its index matches the current eventValue
                            .background(if (isHighlighted) Color.Yellow else Color.LightGray)
                    )
                }
            }
        }
    }
}

@Composable
fun MatchButtons(onVisualMatch: () -> Unit, onAudioMatch: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Button(onClick = onVisualMatch) {
            Text("Visual Match", fontSize = 18.sp)
        }
        // The Audio Match button can be disabled for now as per basic requirements
        Button(onClick = onAudioMatch, enabled = false) {
            Text("Audio Match", fontSize = 18.sp)
        }
    }
}

@Preview
@Composable
fun GameScreenPreview() {
    GameScreen(vm = FakeVM())
}

