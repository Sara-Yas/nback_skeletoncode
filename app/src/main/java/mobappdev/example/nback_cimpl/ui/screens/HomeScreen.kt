// Path: app/src/main/java/mobappdev/example/nback_cimpl/ui/screens/HomeScreen.kt

package mobappdev.example.nback_cimpl.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mobappdev.example.nback_cimpl.R
import mobappdev.example.nback_cimpl.ui.viewmodels.FakeVM
import mobappdev.example.nback_cimpl.ui.viewmodels.GameType
import mobappdev.example.nback_cimpl.ui.viewmodels.GameViewModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings

@Composable
fun HomeScreen(
    vm: GameViewModel,
    onStartGameClicked: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val highscore by vm.highscore.collectAsState()
    val gameState by vm.gameState.collectAsState()
    val gameSettings by vm.gameSettings.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Section: High Score and Settings Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                modifier = Modifier.padding(16.dp),
                text = "High Score:\n$highscore",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Button(onClick = onNavigateToSettings) {
                // 2. CHANGE THIS LINE to use the built-in icon
                Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings")
            }
        }

        // Middle Section: Start Button
        Button(
            onClick = {
                vm.startGame()
                onStartGameClicked()
            },
            enabled = gameState.isAudioSelected || gameState.isVisualSelected
        ) {
            Text(text = "Start Game", style = MaterialTheme.typography.headlineMedium)
        }

        // Bottom Section: Mode Selection and Settings Display
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Requirement: Information on the current settings on the home screen
            Text(
                text = "N-Back: ${gameSettings.nBack} | Events: ${gameSettings.nrOfEvents} | Interval: ${gameSettings.eventInterval / 1000}s",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Text(
                modifier = Modifier.padding(bottom = 8.dp),
                text = "Choose Game Mode".uppercase(),
                style = MaterialTheme.typography.titleLarge
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Dynamic Audio Button
                val audioButtonColors = if (gameState.isAudioSelected) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary) else ButtonDefaults.buttonColors(containerColor = Color.Gray)
                Button(onClick = { vm.toggleAudioSelection() }, colors = audioButtonColors) {
                    Icon(painter = painterResource(id = R.drawable.sound_on), contentDescription = "Sound", modifier = Modifier
                        .height(48.dp)
                        .aspectRatio(3f / 2f))
                }

                // Dynamic Visual Button
                val visualButtonColors = if (gameState.isVisualSelected) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary) else ButtonDefaults.buttonColors(containerColor = Color.Gray)
                Button(onClick = { vm.toggleVisualSelection() }, colors = visualButtonColors) {
                    Icon(painter = painterResource(id = R.drawable.visual), contentDescription = "Visual", modifier = Modifier
                        .height(48.dp)
                        .aspectRatio(3f / 2f))
                }
            }
        }
    }
}

@Preview
@Composable
fun HomeScreenPreview() {
    Surface {
        HomeScreen(FakeVM(), onStartGameClicked = {}, onNavigateToSettings = {})
    }
}
