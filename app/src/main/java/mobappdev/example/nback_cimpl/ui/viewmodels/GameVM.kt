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
import mobappdev.example.nback_cimpl.TextToSpeechManager
import java.util.concurrent.atomic.AtomicBoolean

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
    val currentEventIndex: StateFlow<Int>
    val gameSettings: StateFlow<UserPreferencesRepository.GameSettings> // <-- ADD THIS
    fun toggleAudioSelection() // <-- ADD THIS
    fun toggleVisualSelection() // <-- ADD THIS

    fun checkAudioMatch() // <-- ADD THIS

    fun setGameType(gameType: GameType)
    fun startGame()

    fun checkMatch()

    fun shutdown()
}

class GameVM(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val context: android.content.Context
): GameViewModel, ViewModel() {

    private var ttsManager: TextToSpeechManager? = null

    // --- RENAME and ADD new properties ---
    private var visualEvents = emptyArray<Int>()
    private var audioEvents = emptyArray<Int>()

    private var lastVisualMatchCheckIndex = -1 // More descriptive name
    private var lastAudioMatchCheckIndex = -1  // A separate tracker
    private val isTtsInitialized = AtomicBoolean(false)

    private val _gameState = MutableStateFlow(GameState())
    override val gameState: StateFlow<GameState>
        get() = _gameState.asStateFlow()

    private val _score = MutableStateFlow(0)
    override val score: StateFlow<Int>
        get() = _score

    private val _highscore = MutableStateFlow(0)
    override val highscore: StateFlow<Int>
        get() = _highscore

    private val _currentEventIndex = MutableStateFlow(0)
    override val currentEventIndex: StateFlow<Int> get() = _currentEventIndex.asStateFlow()

    // nBack is currently hardcoded
    override val nBack: Int = 2

    private var job: Job? = null  // coroutine job for the game event
    private val eventInterval: Long = 2000L  // 2000 ms (2s)

    private val nBackHelper = NBackHelper()  // Helper that generate the event array
    private var events = emptyArray<Int>()  // Array with all events

    private var lastMatchCheckIndex = -1 // Prevents multiple checks for the same event // this too

        override fun setGameType(gameType: GameType) {
        // update the gametype in the gamestate
        _gameState.value = _gameState.value.copy(gameType = gameType)
    }

//check this
    // In GameVM.kt

    // --- REPLACE the old startGame function with this new version ---
    override fun startGame() {
        job?.cancel()

        // 1. Determine the GameType dynamically
        val isAudio = gameState.value.isAudioSelected
        val isVisual = gameState.value.isVisualSelected
        val determinedGameType = when {
            isAudio && isVisual -> GameType.AudioVisual
            isAudio && !isVisual -> GameType.Audio
            !isAudio && isVisual -> GameType.Visual
            else -> GameType.Visual // Default case
        }
        _gameState.value = _gameState.value.copy(gameType = determinedGameType)

        // 2. Generate event arrays using the superior "split" method to guarantee difference
        if (determinedGameType == GameType.AudioVisual) {
            // Generate ONE array that is TWICE as long
            val dualModeEvents = nBackHelper.generateNBackString(20, 9, 30, nBack).toList() // Size 20

            // Split the single array into two different halves
            visualEvents = dualModeEvents.subList(0, 10).toTypedArray()      // First 10 events
            audioEvents = dualModeEvents.subList(10, 20).toTypedArray()     // Second 10 events

        } else {
            // For single modes, we only need one sequence
            val singleEvents = nBackHelper.generateNBackString(10, 9, 30, nBack).toList().toTypedArray()
            visualEvents = singleEvents
            audioEvents = singleEvents // This is fine for single mode as only one array is ever used
        }

        Log.d("GameVM", "Running Game: $determinedGameType")
        Log.d("GameVM", "Visual Sequence: ${visualEvents.contentToString()}")
        Log.d("GameVM", "Audio Sequence: ${audioEvents.contentToString()}")

        // 3. Launch the game loop
        job = viewModelScope.launch {
            when (determinedGameType) {
                GameType.Audio -> runAudioGame(audioEvents)
                GameType.AudioVisual -> runAudioVisualGame()
                GameType.Visual -> runVisualGame(visualEvents)
            }
            updateHighscore()
        }
    }
// ---------------------------------------------------------------



    /**
     * Checks for a match in the VISUAL stream of events.
     * This is called when the user presses the "Visual Match" button.
     */
    override fun checkMatch() {//see it
        val currentIndex = _currentEventIndex.value

        if (currentIndex <= lastVisualMatchCheckIndex) { return }
        lastVisualMatchCheckIndex = currentIndex

        // Only check if a match is possible. If not, do nothing.
        if (currentIndex >= nBack) {
            val isCorrectMatch = visualEvents[currentIndex] == visualEvents[currentIndex - nBack]
            if (isCorrectMatch) {
                Log.d("GameVM", "Correct Visual Match!")
                _score.value++
            }
        }

        // The actual N-Back check using the 'visualEvents' array
        val isCorrectMatch = visualEvents[currentIndex] == visualEvents[currentIndex - nBack]

        if (isCorrectMatch) {
            Log.d("GameVM", "Correct Visual Match!")
            _score.value++
        } else {
            Log.d("GameVM", "Incorrect Visual Match.")
            _score.value--
        }
    }

    /**
     * Checks for a match in the AUDIO stream of events.
     * This is called when the user presses the "Audio Match" button.
     */
    override fun checkAudioMatch() {
        val currentIndex = _currentEventIndex.value

        if (currentIndex <= lastAudioMatchCheckIndex) { return }
        lastAudioMatchCheckIndex = currentIndex

        // Only check if a match is possible. If not, do nothing.
        if (currentIndex >= nBack) {
            val isCorrectMatch = audioEvents[currentIndex] == audioEvents[currentIndex - nBack]
            if (isCorrectMatch) {
                Log.d("GameVM", "Correct Audio Match!")
                _score.value++
            }
        }

        // The actual N-Back check using the 'audioEvents' array
        val isCorrectMatch = audioEvents[currentIndex] == audioEvents[currentIndex - nBack]

        if (isCorrectMatch) {
            Log.d("GameVM", "Correct Audio Match!")
            _score.value++
        } else {
            Log.d("GameVM", "Incorrect Audio Match.")
            _score.value--
        }
    }

    private suspend fun runAudioGame(audioEvents: Array<Int>) { //check this
        // Check if TTS is ready before starting
        if (!isTtsInitialized.get()) {
            Log.e("GameVM", "TTS is not initialized, cannot run audio game.")
            return
        }

        // Reset state for a new game
        _score.value = 0
        lastMatchCheckIndex = -1

        // This map converts the integer from C (1-9) to a character ('A'-'I')
        val eventToCharMap = ('A'..'I').toList()

        for ((index, value) in events.withIndex()) {
            _currentEventIndex.value = index

            // The value from C is 1-based, our list is 0-indexed, so we subtract 1
            if (value > 0 && value <= eventToCharMap.size) {
                val letterToSpeak = eventToCharMap[value - 1].toString()
                ttsManager?.speak(letterToSpeak)
            } else {
                Log.e("GameVM", "Invalid event value for audio game: $value")
            }
            delay(eventInterval)
        }
    }

    // --- ADD THESE TWO NEW FUNCTIONS ---
    override fun toggleAudioSelection() {
        _gameState.value = _gameState.value.copy(
            isAudioSelected = !_gameState.value.isAudioSelected
        )
    }

    override fun toggleVisualSelection() {
        _gameState.value = _gameState.value.copy(
            isVisualSelected = !_gameState.value.isVisualSelected
        )
    }
    // ---------------------------------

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

    //check this
    private suspend fun runAudioVisualGame() {
        // Reset state for a new game
        _score.value = 0
        lastVisualMatchCheckIndex = -1
        lastAudioMatchCheckIndex = -1

        if (!isTtsInitialized.get()) {
            Log.e("GameVM", "TTS not initialized, cannot run dual-mode game.")
            return
        }

        val eventToCharMap = ('A'..'I').toList()

        // Loop using the size of the visual sequence (both are the same size)
        for (index in visualEvents.indices) {
            _currentEventIndex.value = index

            // --- 1. Perform the Visual Action ---
            val visualValue = visualEvents[index]
            _gameState.value = _gameState.value.copy(eventValue = visualValue)

            // --- 2. Perform the Audio Action ---
            val audioValue = audioEvents[index]
            if (audioValue > 0 && audioValue <= eventToCharMap.size) {
                val letterToSpeak = eventToCharMap[audioValue - 1].toString()
                ttsManager?.speak(letterToSpeak)
            }

            // --- 3. Wait for the interval ---
            delay(eventInterval)
        }
        // After the loop, the game is over
        _gameState.value = _gameState.value.copy(eventValue = -1)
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
                GameVM(application.userPreferencesRespository,
                    application.applicationContext )//check this
            }
        }
    }
    override fun onCleared() {
        super.onCleared()
        shutdown()
    }

    override fun shutdown() {
        ttsManager?.shutdown()
    }

    // --- REPLACE YOUR EXISTING init BLOCK WITH THIS ---
    init {
        // Initialize TTS Manager and set the flag when it's ready
        ttsManager = TextToSpeechManager(context) { success ->
            isTtsInitialized.set(success)
        }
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
    val eventValue: Int = -1,
    val isAudioSelected: Boolean = false,
    val isVisualSelected: Boolean = true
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
    override val currentEventIndex: StateFlow<Int> = MutableStateFlow(0).asStateFlow()
    override val gameSettings: StateFlow<UserPreferencesRepository.GameSettings> = MutableStateFlow(UserPreferencesRepository.GameSettings(2, 10, 2000L)) // <-- ADD THIS
    override fun setGameType(gameType: GameType) {
    }

    override fun startGame() {
    }

    override fun checkMatch() {
    }

    override fun shutdown() {

    }
    override fun checkAudioMatch() {

    }

    override fun toggleAudioSelection() {

    }

    override fun toggleVisualSelection() {

    }


}


