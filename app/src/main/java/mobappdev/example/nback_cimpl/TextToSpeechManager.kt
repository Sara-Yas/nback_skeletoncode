// Path: app/src/main/java/mobappdev/example/nback_cimpl/TextToSpeechManager.kt
package mobappdev.example.nback_cimpl

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class TextToSpeechManager(
    context: Context,
    private val onInit: (Boolean) -> Unit
) : TextToSpeech.OnInitListener {

    private val tts: TextToSpeech = TextToSpeech(context, this)
    private var isReady = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e("TTS", "The Language specified is not supported!")
                isReady = false
                onInit(false)
            } else {
                Log.i("TTS", "TTS Engine Initialized successfully.")
                isReady = true
                onInit(true)
            }
        } else {
            Log.e("TTS", "TTS Initialization Failed!")
            isReady = false
            onInit(false)
        }
    }

    fun speak(text: String) {
        if (isReady) {
            tts.speak(text, TextToSpeech.QUEUE_ADD, null, null)
        } else {
            Log.e("TTS", "TTS not ready, cannot speak.")
        }
    }

    fun shutdown() {

        tts.stop()
        tts.shutdown()
    }

}

