package com.example.c001apk.compose.util

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * 系统 TTS 朗读（只用安卓自带引擎，不引第三方库）。
 *
 * 用法：TtsSpeaker.toggle(context, 文本) 开始或停止；
 *      TtsSpeaker.isSpeaking 供 Compose 观察，用来切换菜单文案。
 */
object TtsSpeaker {

    private var engine: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null
    private var session = 0

    /** 是否正在朗读 */
    var isSpeaking by mutableStateOf(false)
        private set

    fun toggle(context: Context, text: String) {
        if (isSpeaking || engine?.isSpeaking == true) {
            stop()
        } else {
            speak(context, text)
        }
    }

    fun speak(context: Context, text: String) {
        val content = text.trim()
        if (content.isEmpty()) return
        if (engine == null) {
            pending = content
            init(context.applicationContext)
            return
        }
        if (!ready) {
            pending = content
            return
        }
        speakNow(content)
    }

    fun stop() {
        session++
        pending = null
        isSpeaking = false
        runCatching { engine?.stop() }
    }

    private fun init(context: Context) {
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ready = true
                runCatching {
                    val result = engine?.setLanguage(Locale.SIMPLIFIED_CHINESE)
                    if (result == TextToSpeech.LANG_MISSING_DATA ||
                        result == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        engine?.setLanguage(Locale.getDefault())
                    }
                    engine?.setSpeechRate(1.0f)
                    engine?.setOnUtteranceProgressListener(
                        object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String) {
                                isSpeaking = true
                            }

                            override fun onDone(utteranceId: String) {
                                isSpeaking = false
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String) {
                                isSpeaking = false
                            }

                            override fun onStop(utteranceId: String, interrupted: Boolean) {
                                isSpeaking = false
                            }
                        }
                    )
                }
                val queued = pending
                pending = null
                if (queued != null) speakNow(queued)
            } else {
                ready = false
                pending = null
                isSpeaking = false
            }
        }
    }

    private fun speakNow(text: String) {
        val id = (++session).toString()
        isSpeaking = true
        val result = runCatching {
            engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        }.getOrNull()
        if (result != TextToSpeech.SUCCESS) isSpeaking = false
    }
}
