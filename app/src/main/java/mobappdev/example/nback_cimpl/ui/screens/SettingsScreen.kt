package mobappdev.example.nback_cimpl.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mobappdev.example.nback_cimpl.ui.viewmodels.FakeVM
import mobappdev.example.nback_cimpl.ui.viewmodels.GameViewModel

@Composable
fun SettingsScreen(
    vm: GameViewModel,
    onNavigateBack: () -> Unit
) {
    val gameSettings by vm.gameSettings.collectAsState()

    var nBackValue by remember(gameSettings.nBack) { mutableFloatStateOf(gameSettings.nBack.toFloat()) }
    var nrOfEventsValue by remember(gameSettings.nrOfEvents) { mutableFloatStateOf(gameSettings.nrOfEvents.toFloat()) }
    var eventIntervalValue by remember(gameSettings.eventInterval) { mutableFloatStateOf(gameSettings.eventInterval / 1000f) }
    var gridSizeValue by remember(gameSettings.gridSize) { mutableFloatStateOf(gameSettings.gridSize.toFloat()) }
    var nrOfLettersValue by remember(gameSettings.nrOfLetters) { mutableFloatStateOf(gameSettings.nrOfLetters.toFloat()) }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text("Settings", style = MaterialTheme.typography.displaySmall)
            Spacer(modifier = Modifier.height(16.dp))

            SettingSlider(
                label = "N-Back value: ${nBackValue.toInt()}",
                value = nBackValue,
                onValueChange = { nBackValue = it },
                range = 1f..5f,
                steps = 3
            )

            SettingSlider(
                label = "Number of Events: ${nrOfEventsValue.toInt()}",
                value = nrOfEventsValue,
                onValueChange = { nrOfEventsValue = it },
                range = 5f..25f,
                steps = 19
            )

            SettingSlider(
                label = "Time between Events: ${"%.1f".format(eventIntervalValue)}s",
                value = eventIntervalValue,
                onValueChange = { eventIntervalValue = it },
                range = 1f..5f,
                steps = 39
            )
            SettingSlider(
                label = "Grid Size: ${gridSizeValue.toInt()}x${gridSizeValue.toInt()}",
                value = gridSizeValue,
                onValueChange = { gridSizeValue = it },
                range = 3f..7f,
                steps = 4
            )

            SettingSlider(
                label = "Number of Letters: ${nrOfLettersValue.toInt()}",
                value = nrOfLettersValue,
                onValueChange = { nrOfLettersValue = it },
                range = 5f..26f,
                steps = 21
            )

            Spacer(Modifier.weight(1f))

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    vm.updateGameSettings(
                        nBack = nBackValue.toInt(),
                        nrOfEvents = nrOfEventsValue.toInt(),
                        eventInterval = (eventIntervalValue * 1000).toLong(),
                        gridSize = gridSizeValue.toInt(),
                        nrOfLetters = nrOfLettersValue.toInt()
                    )
                    onNavigateBack()
                }
            ) {
                Text("Save and Go Back")
            }
        }
    }
}

@Composable
private fun SettingSlider(label: String, value: Float, onValueChange: (Float) -> Unit, range: ClosedFloatingPointRange<Float>, steps: Int) {
    Column {
        Text(label, style = MaterialTheme.typography.titleMedium)
        Slider(value = value, onValueChange = onValueChange, valueRange = range, steps = steps)
    }
}

@Preview
@Composable
fun SettingsScreenPreview(){
    SettingsScreen(vm = FakeVM(), onNavigateBack = {})
}
