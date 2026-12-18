package com.example.util

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.i18n.AppLanguage
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class VoiceUiState(
  val isRecognitionAvailable: Boolean = true,
  val isListening: Boolean = false,
  val partialTranscript: String = "",
  val isSpeaking: Boolean = false,
  val speakingMessageId: String? = null,
  val handsFreeLoop: Boolean = false,
  val errorMessage: String? = null,
)

/**
 * Bilingual Persian (`fa-IR`) & Turkish (`tr-TR`) voice input + TTS reply controller.
 * Safely manages Android SpeechRecognizer and TextToSpeech lifecycles on the main thread.
 */
class VoiceAssistantController(context: Context) {

  private val appContext = context.applicationContext
  private val mainHandler = Handler(Looper.getMainLooper())
  private val _state =
    MutableStateFlow(
      VoiceUiState(isRecognitionAvailable = SpeechRecognizer.isRecognitionAvailable(appContext))
    )
  val state: StateFlow<VoiceUiState> = _state.asStateFlow()

  private var speechRecognizer: SpeechRecognizer? = null
  private var tts: TextToSpeech? = null
  private var ttsReady: Boolean = false
  private var currentLanguage: AppLanguage = AppLanguage.PERSIAN
  private var onFinalTranscript: ((String) -> Unit)? = null
  private var onPlaybackComplete: (() -> Unit)? = null

  private fun ensureTts() {
    if (tts != null) return
    tts =
      TextToSpeech(appContext) { status ->
        ttsReady = (status == TextToSpeech.SUCCESS)
        if (ttsReady) {
          applyTtsLocale(currentLanguage)
          tts?.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
              override fun onStart(utteranceId: String?) = Unit

              override fun onDone(utteranceId: String?) {
                mainHandler.post {
                  _state.update { it.copy(isSpeaking = false, speakingMessageId = null) }
                  onPlaybackComplete?.invoke()
                }
              }

              @Deprecated("Deprecated in Java")
              override fun onError(utteranceId: String?) {
                mainHandler.post {
                  _state.update { it.copy(isSpeaking = false, speakingMessageId = null) }
                }
              }

              override fun onError(utteranceId: String?, errorCode: Int) {
                mainHandler.post {
                  _state.update { it.copy(isSpeaking = false, speakingMessageId = null) }
                }
              }
            }
          )
        }
      }
  }

  private fun applyTtsLocale(language: AppLanguage) {
    val locale =
      when (language) {
        AppLanguage.TURKISH -> Locale("tr", "TR")
        AppLanguage.PERSIAN -> Locale("fa", "IR")
      }
    val res = tts?.setLanguage(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
      tts?.setLanguage(Locale.US)
    }
  }

  fun setHandsFreeLoop(enabled: Boolean) {
    _state.update { it.copy(handsFreeLoop = enabled) }
  }

  fun clearError() {
    _state.update { it.copy(errorMessage = null) }
  }

  fun startListening(
    language: AppLanguage,
    onResult: (String) -> Unit,
  ) {
    currentLanguage = language
    onFinalTranscript = onResult
    mainHandler.post {
      stopSpeaking()
      if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
        _state.update {
          it.copy(
            isRecognitionAvailable = false,
            isListening = false,
            errorMessage = "Speech recognition service unavailable on this device",
          )
        }
        return@post
      }

      try {
        speechRecognizer?.destroy()
        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(
          object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
              _state.update { it.copy(isListening = true, partialTranscript = "", errorMessage = null) }
            }

            override fun onBeginningOfSpeech() = Unit

            override fun onRmsChanged(rmsdB: Float) = Unit

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
              _state.update { it.copy(isListening = false) }
            }

            override fun onError(error: Int) {
              val msg =
                when (error) {
                  SpeechRecognizer.ERROR_NO_MATCH -> null
                  SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> null
                  SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                  else -> "Voice input code: $error"
                }
              _state.update { it.copy(isListening = false, partialTranscript = "", errorMessage = msg) }
            }

            override fun onResults(results: Bundle?) {
              val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
              val text = matches?.firstOrNull()?.trim().orEmpty()
              _state.update { it.copy(isListening = false, partialTranscript = "") }
              if (text.isNotEmpty()) {
                onFinalTranscript?.invoke(text)
              }
            }

            override fun onPartialResults(partialResults: Bundle?) {
              val partial =
                partialResults
                  ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                  ?.firstOrNull()
                  .orEmpty()
              if (partial.isNotBlank()) {
                _state.update { it.copy(partialTranscript = partial) }
              }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
          }
        )

        val langTag = if (language == AppLanguage.TURKISH) "tr-TR" else "fa-IR"
        val intent =
          Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
          }
        _state.update { it.copy(isListening = true, partialTranscript = "", errorMessage = null) }
        recognizer.startListening(intent)
      } catch (e: Exception) {
        _state.update {
          it.copy(
            isListening = false,
            errorMessage = e.localizedMessage ?: "Failed to start microphone",
          )
        }
      }
    }
  }

  fun stopListening() {
    mainHandler.post {
      try {
        speechRecognizer?.stopListening()
      } catch (_: Exception) {}
      _state.update { it.copy(isListening = false) }
    }
  }

  fun speakText(
    messageId: String,
    text: String,
    language: AppLanguage,
    onDone: (() -> Unit)? = null,
  ) {
    val cleanText =
      text
        .replace(Regex("""[*_#`⚖️📊🏦⏰🎤•]"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()
        .take(2_500)
    if (cleanText.isEmpty()) return

    currentLanguage = language
    onPlaybackComplete = onDone
    mainHandler.post {
      ensureTts()
      applyTtsLocale(language)
      if (ttsReady) {
        _state.update { it.copy(isSpeaking = true, speakingMessageId = messageId) }
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, messageId)
      } else {
        mainHandler.postDelayed({
          if (ttsReady) {
            applyTtsLocale(language)
            _state.update { it.copy(isSpeaking = true, speakingMessageId = messageId) }
            tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, messageId)
          }
        }, 450L)
      }
    }
  }

  fun stopSpeaking() {
    mainHandler.post {
      try {
        tts?.stop()
      } catch (_: Exception) {}
      _state.update { it.copy(isSpeaking = false, speakingMessageId = null) }
    }
  }

  fun release() {
    mainHandler.post {
      try {
        speechRecognizer?.destroy()
      } catch (_: Exception) {}
      speechRecognizer = null
      try {
        tts?.stop()
        tts?.shutdown()
      } catch (_: Exception) {}
      tts = null
      ttsReady = false
    }
  }
}
