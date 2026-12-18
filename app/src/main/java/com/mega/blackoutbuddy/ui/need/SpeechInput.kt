package com.mega.blackoutbuddy.ui.need

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.mega.blackoutbuddy.R
import com.mega.blackoutbuddy.ui.components.RoundButton
import com.mega.blackoutbuddy.ui.components.TextAction
import com.mega.blackoutbuddy.ui.theme.BB
import java.util.Locale

/** Start only on an explicit tap. The transcript stays editable until Understand. */
@Composable
internal fun SpeechInput(onText: (String) -> Unit, onMessage: (String) -> Unit) {
    val context = LocalContext.current
    val append by rememberUpdatedState(onText)
    val message by rememberUpdatedState(onMessage)
    var active by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var language by rememberSaveable { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }

    fun release() {
        val old = active
        active = null
        old?.destroy()
    }
    LifecycleStartEffect(Unit) { onStopOrDispose { release() } }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            message("Microphone permission is off. You can type instead.")
            return@rememberLauncherForActivityResult
        }
        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            active = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) {
                    if (active !== recognizer) return
                    val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    release()
                    if (!words.isNullOrBlank()) append(words) else message("No speech heard. Try again or type.")
                }
                override fun onError(error: Int) {
                    if (active !== recognizer) return
                    release()
                    message("Couldn’t hear that. Try another language or type.")
                }
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            recognizer.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                if (language.isNotEmpty()) putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                else if (Build.VERSION.SDK_INT >= 34) {
                    putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_DETECTION, true)
                    putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH, RecognizerIntent.LANGUAGE_SWITCH_BALANCED)
                }
            })
        } catch (_: RuntimeException) {
            release()
            message("Voice input unavailable. You can type instead.")
        }
    }
    if (active != null) {
        TextAction("Listening… Cancel") { release() }
    } else {
        Box {
            TextAction(if (language.isBlank()) "Voice language" else Locale.forLanguageTag(language).displayLanguage) { menu = true }
            if (menu) {
                val languages = remember {
                    Locale.getAvailableLocales().filter { it.language.isNotBlank() }
                        .distinctBy { it.language }.sortedBy { it.displayLanguage }
                }
                DropdownMenu(expanded = true, onDismissRequest = { menu = false }, containerColor = BB.surfaceHigh) {
                    DropdownMenuItem(text = { Text("Device default") }, onClick = { language = ""; menu = false })
                    languages.forEach { locale ->
                        DropdownMenuItem(
                            text = { Text(locale.displayLanguage) },
                            onClick = { language = locale.language; menu = false },
                        )
                    }
                }
            }
        }
        RoundButton("Speak your need", Modifier.size(56.dp), onClick = {
            if (SpeechRecognizer.isRecognitionAvailable(context)) permission.launch(Manifest.permission.RECORD_AUDIO)
            else message("Voice input unavailable. You can type instead.")
        }) { Icon(painterResource(R.drawable.ic_mic), contentDescription = null, tint = BB.amber) }
    }
}
