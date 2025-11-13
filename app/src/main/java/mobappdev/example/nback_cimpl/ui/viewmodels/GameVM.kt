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


interface GameViewModel {
    val gameState: StateFlow<GameState>
    val score: StateFlow<Int>
    val highscore: StateFlow<Int>
    val nBack: Int
    val currentEventIndex: StateFlow<Int>
    val gameSettings: StateFlow<UserPreferencesRepository.GameSettings>

    val isGameOver: StateFlow<Boolean>
    fun toggleAudioSelection()
    fun toggleVisualSelection()

    fun checkAudioMatch()

    fun updateGameSettings(nBack: Int, nrOfEvents: Int, eventInterval:Long)

    fun startGame()

    fun checkMatch()

    fun consumeIsGameOver()

    fun shutdown()
}

class GameVM(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val context: android.content.Context
): GameViewModel, ViewModel() {

    private var ttsManager: TextToSpeechManager? = null

    private var visualEvents = emptyArray<Int>()
    private var audioEvents = emptyArray<Int>()

    private var lastVisualMatchCheckIndex = -1
    private var lastAudioMatchCheckIndex = -1
    private val isTtsInitialized = AtomicBoolean(false)

    private val _gameState = MutableStateFlow(GameState())
    override val gameState: StateFlow<GameState>
        get() = _gameState.asStateFlow()

    private val _score = MutableStateFlow(0)
    override val score: StateFlow<Int>
        get() = _score.asStateFlow()

    private val _highscore = MutableStateFlow(0)
    override val highscore: StateFlow<Int>
        get() = _highscore.asStateFlow()

    private val _currentEventIndex = MutableStateFlow(0)
    override val currentEventIndex: StateFlow<Int> get() = _currentEventIndex.asStateFlow()
    private val _gameSettings = MutableStateFlow(UserPreferencesRepository.GameSettings(2, 10, 2000L))
    override val gameSettings: StateFlow<UserPreferencesRepository.GameSettings> get() = _gameSettings.asStateFlow()

    private val _isGameOver = MutableStateFlow(false)
    override val isGameOver: StateFlow<Boolean> get() = _isGameOver.asStateFlow()


    override val nBack: Int get() = _gameSettings.value.nBack
    private var job: Job? = null

    private val nBackHelper = NBackHelper()

    override fun startGame() {
        job?.cancel()

        val settings = _gameSettings.value
        val nrOfEvents = settings.nrOfEvents


        val isAudio = gameState.value.isAudioSelected
        val isVisual = gameState.value.isVisualSelected
        val determinedGameType = when {
            isAudio && isVisual -> GameType.AudioVisual
            isAudio && !isVisual -> GameType.Audio
            !isAudio && isVisual -> GameType.Visual
            else -> GameType.Visual
        }
        _gameState.value = _gameState.value.copy(gameType = determinedGameType)


        if (determinedGameType == GameType.AudioVisual) {
            val (vis, aud) = nBackHelper.generateDualNBackStrings(nrOfEvents, 9, 30, nBack)
            visualEvents = vis.toList().toTypedArray()
            audioEvents = aud.toList().toTypedArray()

        } else {

            val singleEvents = nBackHelper.generateNBackString(nrOfEvents, 9, 30, nBack).toList().toTypedArray()
            visualEvents = singleEvents
            audioEvents = singleEvents
        }

        Log.d("GameVM", "Running Game: $determinedGameType")
        Log.d("GameVM", "Visual Sequence: ${visualEvents.contentToString()}")
        Log.d("GameVM", "Audio Sequence: ${audioEvents.contentToString()}")


        job = viewModelScope.launch {
            when (determinedGameType) {
                GameType.Audio -> runAudioGame(audioEvents)
                GameType.AudioVisual -> runAudioVisualGame()
                GameType.Visual -> runVisualGame(visualEvents)
            }
            updateHighscore()
            _isGameOver.value = true
        }
    }

    override fun checkMatch() {
        val currentIndex = _currentEventIndex.value
        if (currentIndex <= lastVisualMatchCheckIndex) { return }
        lastVisualMatchCheckIndex = currentIndex

        if (currentIndex >= nBack) {
            if (visualEvents[currentIndex] == visualEvents[currentIndex - nBack]) {
                Log.d("GameVM", "Correct Visual Match!")
                _score.value++
            }
        }
    }

    override fun checkAudioMatch() {
        val currentIndex = _currentEventIndex.value
        if (currentIndex <= lastAudioMatchCheckIndex) { return }
        lastAudioMatchCheckIndex = currentIndex

        if (currentIndex >= nBack) {
            if (audioEvents[currentIndex] == audioEvents[currentIndex - nBack]) {
                Log.d("GameVM", "Correct Audio Match!")
                _score.value++
            }
        }
    }

    override fun consumeIsGameOver() {
        _isGameOver.value = false
    }

    private suspend fun runAudioGame(audioEvents: Array<Int>) {
        if (!isTtsInitialized.get()) {
            Log.e("GameVM", "TTS is not initialized, cannot run audio game.")
            return
        }

        _score.value = 0
        lastVisualMatchCheckIndex = -1
        lastAudioMatchCheckIndex = -1
        _isGameOver.value = false

        val eventToCharMap = ('A'..'I').toList()

        for ((index, value) in audioEvents.withIndex()) {
            _currentEventIndex.value = index
            if (value > 0 && value <= eventToCharMap.size) {
                val letterToSpeak = eventToCharMap[value - 1].toString()
                ttsManager?.speak(letterToSpeak)
            } else {
                Log.e("GameVM", "Invalid event value for audio game: $value")
            }
            delay(_gameSettings.value.eventInterval)
        }
    }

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
    override fun updateGameSettings(nBack: Int, nrOfEvents: Int, eventInterval: Long) {
        viewModelScope.launch {
            userPreferencesRepository.saveGameSettings(nBack, nrOfEvents, eventInterval)
        }
    }

    private suspend fun runVisualGame(events: Array<Int>){
        _score.value = 0
        lastVisualMatchCheckIndex = -1
        lastAudioMatchCheckIndex = -1
        _isGameOver.value = false

        for ((index, value) in events.withIndex()) {
            _currentEventIndex.value = index
            _gameState.value = _gameState.value.copy(eventValue = value)
            delay(_gameSettings.value.eventInterval)
        }
        _gameState.value = _gameState.value.copy(eventValue = -1)
    }

    private suspend fun runAudioVisualGame() {
        _score.value = 0
        lastVisualMatchCheckIndex = -1
        lastAudioMatchCheckIndex = -1
        _isGameOver.value = false

        if (!isTtsInitialized.get()) {
            Log.e("GameVM", "TTS not initialized, cannot run dual-mode game.")
            return
        }

        val eventToCharMap = ('A'..'I').toList()

        for (index in visualEvents.indices) {
            _currentEventIndex.value = index

            val visualValue = visualEvents[index]
            _gameState.value = _gameState.value.copy(eventValue = visualValue)

            val audioValue = audioEvents[index]
            if (audioValue > 0 && audioValue <= eventToCharMap.size) {
                val letterToSpeak = eventToCharMap[audioValue - 1].toString()
                ttsManager?.speak(letterToSpeak)
            }

            delay(_gameSettings.value.eventInterval)
        }
        _gameState.value = _gameState.value.copy(eventValue = -1)
    }


    private fun updateHighscore() {
        viewModelScope.launch {
            if (score.value > highscore.value) {
                userPreferencesRepository.saveHighScore(score.value)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        ttsManager?.shutdown()
    }

    override fun shutdown() {
        job?.cancel()
        job = null
        _isGameOver.value = true
    }

    init {
        ttsManager = TextToSpeechManager(context) { success ->
            isTtsInitialized.set(success)
        }
        viewModelScope.launch {
            userPreferencesRepository.highscore.collect {
                _highscore.value = it
            }
        }

        viewModelScope.launch {
            userPreferencesRepository.gameSettings.collect { settings ->
                _gameSettings.value = settings
                Log.d("GameVM", "Game settings loaded: $settings")
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as GameApplication)
                GameVM(
                    application.userPreferencesRespository,
                    application.applicationContext
                )
            }
        }
    }

}

enum class GameType{
    Audio,
    Visual,
    AudioVisual
}

data class GameState(
    val gameType: GameType = GameType.Visual,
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
    override val gameSettings: StateFlow<UserPreferencesRepository.GameSettings> = MutableStateFlow(UserPreferencesRepository.GameSettings(2, 10, 2000L))
    override val isGameOver: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()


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
    override fun updateGameSettings(nBack: Int, nrOfEvents: Int, eventInterval: Long){

    }

    override fun consumeIsGameOver() {

    }
}
