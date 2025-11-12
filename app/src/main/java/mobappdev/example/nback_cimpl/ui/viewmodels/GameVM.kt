package mobappdev.example.nback_cimpl.ui.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mobappdev.example.nback_cimpl.GameApplication
import mobappdev.example.nback_cimpl.NBackHelper
import mobappdev.example.nback_cimpl.data.UserPreferencesRepository

/**
 * This is the GameViewModel.
 *
 * It is good practice to first make an interface, which acts as the blueprint
 * for your implementation. With this interface we can create fake versions
 * of the viewmodel, which we can use to test other parts of our app that depend on the VM.
 *
 * Our viewmodel itself has functions to start a game, to specify a gametype,
 * and to check if we are having a match
 *
 * Date: 25-08-2023
 * Version: Version 1.0
 * Author: Yeetivity
 *
 */


interface GameViewModel {
    val gameState: StateFlow<GameState>
    val score: StateFlow<Int>
    val highscore: StateFlow<Int>
    val nBack: Int

    fun setGameType(gameType: GameType)
    fun startGame()

    fun checkMatch()
}

class GameVM(
    private val userPreferencesRepository: UserPreferencesRepository
): GameViewModel, ViewModel() {
    private val _gameState = MutableStateFlow(GameState())
    override val gameState: StateFlow<GameState>
        get() = _gameState.asStateFlow()

    private val _score = MutableStateFlow(0)
    override val score: StateFlow<Int>
        get() = _score

    private val _highscore = MutableStateFlow(0)
    override val highscore: StateFlow<Int>
        get() = _highscore

    // nBack is currently hardcoded
    override val nBack: Int = 2

    private var job: Job? = null  // coroutine job for the game event
    private val eventInterval: Long = 2000L  // 2000 ms (2s)

    private val nBackHelper = NBackHelper()  // Helper that generate the event array
    private var events = emptyArray<Int>()  // Array with all events

    private val _currentEventIndex = MutableStateFlow(0)// check this
    private var lastMatchCheckIndex = -1 // Prevents multiple checks for the same event // this too

        override fun setGameType(gameType: GameType) {
        // update the gametype in the gamestate
        _gameState.value = _gameState.value.copy(gameType = gameType)
    }

    override fun startGame() {
        job?.cancel()  // Cancel any existing game loop

        // Get the events from our C-model (returns IntArray, so we need to convert to Array<Int>)
        events = nBackHelper.generateNBackString(10, 9, 30, nBack).toList().toTypedArray()  // Todo Higher Grade: currently the size etc. are hardcoded, make these based on user input
        Log.d("GameVM", "The following sequence was generated: ${events.contentToString()}")

        job = viewModelScope.launch {
            when (gameState.value.gameType) {
                GameType.Audio -> runAudioGame()
                GameType.AudioVisual -> runAudioVisualGame()
                GameType.Visual -> runVisualGame(events)
            }
            updateHighscore()
        }
    }


    override fun checkMatch() {// check this too
        val currentIndex = _currentEventIndex.value

        // Requirement: "Make sure the user can only register a match once for each event."
        if (currentIndex <= lastMatchCheckIndex) {
            Log.d("GameVM", "Match button already pressed for event index $currentIndex.")
            return // Exit the function to prevent multiple checks
        }
        lastMatchCheckIndex = currentIndex

        // A match is only possible if we have seen at least 'nBack' previous events.
        val isMatchPossible = currentIndex >= nBack

        if (!isMatchPossible) {
            Log.d("GameVM", "Incorrect guess (too early). Score decremented.")
            _score.value-- // Punish for pressing when a match isn't possible.
            return
        }

        // The actual N-Back check: Compare the current event with the n-back event.
        val isCorrectMatch = events[currentIndex] == events[currentIndex - nBack]

        if (isCorrectMatch) {
            Log.d("GameVM", "Correct! Match found for index $currentIndex.")
            _score.value++
        } else {
            Log.d("GameVM", "Incorrect. No match for index $currentIndex. Score decremented.")
            _score.value--
        }
    }
    private fun runAudioGame() {
        // Todo: Make work for Basic grade
    }

    private suspend fun runVisualGame(events: Array<Int>){ // check this too
        // Reset state at the beginning of a new game
        _score.value = 0
        lastMatchCheckIndex = -1

        // Loop through each event and update the state for the UI to observe
        for ((index, value) in events.withIndex()) {
            _currentEventIndex.value = index // Update the current position
            _gameState.value = _gameState.value.copy(eventValue = value) // Tell the UI which tile to highlight
            delay(eventInterval) // Wait for the specified interval (2s)
        }

        // After the loop, the game is over. Reset the visual display.
        _gameState.value = _gameState.value.copy(eventValue = -1) // -1 means no tile is active
    }

    private fun runAudioVisualGame(){
        // Todo: Make work for Higher grade
    }

    private fun updateHighscore() {
        viewModelScope.launch {
            if (score.value > highscore.value) {
                userPreferencesRepository.saveHighScore(score.value)
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as GameApplication)
                GameVM(application.userPreferencesRespository)
            }
        }
    }

    init {
        // Code that runs during creation of the vm
        viewModelScope.launch {
            userPreferencesRepository.highscore.collect {
                _highscore.value = it
            }
        }
    }
}

// Class with the different game types
enum class GameType{
    Audio,
    Visual,
    AudioVisual
}

data class GameState(
    // You can use this state to push values from the VM to your UI.
    val gameType: GameType = GameType.Visual,  // Type of the game
    val eventValue: Int = -1  // The value of the array string
)

class FakeVM: GameViewModel{
    override val gameState: StateFlow<GameState>
        get() = MutableStateFlow(GameState()).asStateFlow()
    override val score: StateFlow<Int>
        get() = MutableStateFlow(2).asStateFlow()
    override val highscore: StateFlow<Int>
        get() = MutableStateFlow(42).asStateFlow()
    override val nBack: Int
        get() = 2

    override fun setGameType(gameType: GameType) {
    }

    override fun startGame() {
    }

    override fun checkMatch() {
    }


}


