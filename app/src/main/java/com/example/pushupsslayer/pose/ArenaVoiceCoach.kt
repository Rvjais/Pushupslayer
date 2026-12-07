package com.example.pushupsslayer.pose

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.pushupsslayer.R
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * Dual-channel audio coach for IRON ARENA:
 * - **Counting channel (`TextToSpeech`):** Speaks rep counts ("1", "2", "5! Stay sharp!") in
 *   real time and NEVER stops or waits for roast dialogues.
 * - **Dialogue channel (`MediaPlayer` over `res/raw/`):** Plays ElevenLabs roast MP3s one at
 *   a time to completion without interrupting or being canceled by rep counts (only ducking
 *   briefly while a rep number is spoken).
 */
class ArenaVoiceCoach(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val utteranceCounter = AtomicInteger(0)

    private val gameSpeechAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    @Volatile
    private var isTtsReady: Boolean = false

    @Volatile
    private var isShutdown: Boolean = false

    @Volatile
    var isDialoguePlaying: Boolean = false
        private set

    @Volatile
    private var pendingRepText: String? = null

    @Volatile
    private var pendingRepTimestampMs: Long = 0L

    private var activePlayer: MediaPlayer? = null
    private var activeOnFinished: (() -> Unit)? = null

    private val restoreVolumeRunnable = Runnable {
        runCatching { activePlayer?.setVolume(1.0f, 1.0f) }
    }

    private val safetyTimeoutRunnable = Runnable {
        completeActiveDialogue()
    }

    private var tts: TextToSpeech? = runCatching {
        TextToSpeech(appContext, this)
    }.getOrNull()

    override fun onInit(status: Int) {
        if (isShutdown) return
        val engine = tts ?: return
        if (status == TextToSpeech.SUCCESS) {
            runCatching {
                engine.setAudioAttributes(gameSpeechAttributes)
                val langResult = engine.setLanguage(Locale.US)
                if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.getDefault())
                }
                selectDeepMaleVoice(engine)?.let { engine.voice = it }
                engine.setPitch(0.82f)
                engine.setSpeechRate(1.02f)
                engine.setOnUtteranceProgressListener(
                    object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) {
                            if (utteranceId?.startsWith(DIALOGUE_UTTERANCE_PREFIX) == true) {
                                runOnMain { completeActiveDialogue() }
                            }
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (utteranceId?.startsWith(DIALOGUE_UTTERANCE_PREFIX) == true) {
                                runOnMain { completeActiveDialogue() }
                            }
                        }
                    },
                )
                isTtsReady = true
                val queued = pendingRepText
                val queuedAge = System.currentTimeMillis() - pendingRepTimestampMs
                pendingRepText = null
                if (queued != null && queuedAge in 0L..1_500L) {
                    speakTtsInternal(queued)
                }
            }
        }
    }

    /**
     * Speaks a rep number immediately via TTS without ever interrupting an active dialogue.
     */
    fun speakRepCount(text: String) {
        if (isShutdown || text.isBlank()) return
        runOnMain {
            if (isDialoguePlaying) {
                runCatching { activePlayer?.setVolume(0.42f, 0.42f) }
                mainHandler.removeCallbacks(restoreVolumeRunnable)
                mainHandler.postDelayed(restoreVolumeRunnable, 650L)
            }
        }
        if (!isTtsReady) {
            pendingRepText = text
            pendingRepTimestampMs = System.currentTimeMillis()
            return
        }
        speakTtsInternal(text)
    }

    /**
     * Plays a roast dialogue in full without canceling ongoing TTS rep counting.
     * Returns `false` if another dialogue is already playing (so dialogues never overlap
     * or cut each other off).
     */
    fun playDialogue(
        clipName: String,
        fallbackText: String,
        onFinished: () -> Unit,
    ): Boolean {
        if (isShutdown || isDialoguePlaying) return false

        val rawResId = resolveRawClipId(clipName)
        if (rawResId != 0) {
            val afd = runCatching { appContext.resources.openRawResourceFd(rawResId) }.getOrNull()
            if (afd != null) {
                val player = runCatching {
                    MediaPlayer().apply {
                        setAudioAttributes(gameSpeechAttributes)
                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        afd.close()
                        prepare()
                    }
                }.getOrNull()

                if (player != null) {
                    isDialoguePlaying = true
                    runOnMain {
                        if (isShutdown) {
                            runCatching { player.release() }
                            isDialoguePlaying = false
                            return@runOnMain
                        }
                        stopActivePlayerOnly()
                        activePlayer = player
                        activeOnFinished = onFinished
                        player.setOnCompletionListener {
                            completeActiveDialogue()
                        }
                        player.setOnErrorListener { _, _, _ ->
                            completeActiveDialogue()
                            true
                        }
                        mainHandler.removeCallbacks(safetyTimeoutRunnable)
                        mainHandler.postDelayed(safetyTimeoutRunnable, 8_000L)
                        runCatching { player.start() }.onFailure {
                            completeActiveDialogue()
                        }
                    }
                    return true
                } else {
                    runCatching { afd.close() }
                }
            }
        }

        // Fallback if resource is missing or failed to open: speak via TTS if ready and finish cleanly
        if (fallbackText.isNotBlank() && isTtsReady) {
            isDialoguePlaying = true
            runOnMain {
                activeOnFinished = onFinished
                mainHandler.removeCallbacks(safetyTimeoutRunnable)
                mainHandler.postDelayed(safetyTimeoutRunnable, 5_500L)
            }
            speakTtsInternal(fallbackText, prefix = DIALOGUE_UTTERANCE_PREFIX)
            return true
        }
        return false
    }

    private fun resolveRawClipId(clipName: String): Int = when (clipName) {
        "roast_shallow_1" -> R.raw.roast_shallow_1
        "roast_shallow_2" -> R.raw.roast_shallow_2
        "roast_shallow_3" -> R.raw.roast_shallow_3
        "roast_shallow_4" -> R.raw.roast_shallow_4
        "roast_lockout_1" -> R.raw.roast_lockout_1
        "roast_lockout_2" -> R.raw.roast_lockout_2
        "roast_lockout_3" -> R.raw.roast_lockout_3
        "roast_lockout_4" -> R.raw.roast_lockout_4
        "roast_posture_1" -> R.raw.roast_posture_1
        "roast_posture_2" -> R.raw.roast_posture_2
        "roast_posture_3" -> R.raw.roast_posture_3
        "roast_posture_4" -> R.raw.roast_posture_4
        "roast_rest_1" -> R.raw.roast_rest_1
        "roast_rest_2" -> R.raw.roast_rest_2
        "roast_rest_3" -> R.raw.roast_rest_3
        "roast_rest_4" -> R.raw.roast_rest_4
        else -> 0
    }

    private fun completeActiveDialogue() {
        mainHandler.removeCallbacks(safetyTimeoutRunnable)
        mainHandler.removeCallbacks(restoreVolumeRunnable)
        stopActivePlayerOnly()
        isDialoguePlaying = false
        val callback = activeOnFinished
        activeOnFinished = null
        callback?.invoke()
    }

    private fun speakTtsInternal(
        text: String,
        prefix: String = "arena_coach_",
    ) {
        val engine = tts ?: return
        val utteranceId = "$prefix${utteranceCounter.incrementAndGet()}"
        runCatching {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }
    }

    private fun selectDeepMaleVoice(engine: TextToSpeech): Voice? {
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        return voices
            .asSequence()
            .filter { voice ->
                voice.locale.language.equals("en", ignoreCase = true) &&
                    !voice.isNetworkConnectionRequired &&
                    !voice.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
            }
            .maxByOrNull { voice ->
                val name = voice.name.lowercase(Locale.US)
                var score = voice.quality
                if (name.contains("male") || KNOWN_MALE_VOICE_HINTS.any { name.contains(it) }) {
                    score += 1_000
                }
                if (voice.locale == Locale.US) {
                    score += 150
                }
                score
            }
    }

    fun stop() {
        pendingRepText = null
        runOnMain {
            mainHandler.removeCallbacks(safetyTimeoutRunnable)
            mainHandler.removeCallbacks(restoreVolumeRunnable)
            stopActivePlayerOnly()
            isDialoguePlaying = false
            activeOnFinished = null
        }
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        isShutdown = true
        isTtsReady = false
        pendingRepText = null
        runOnMain {
            mainHandler.removeCallbacks(safetyTimeoutRunnable)
            mainHandler.removeCallbacks(restoreVolumeRunnable)
            stopActivePlayerOnly()
            isDialoguePlaying = false
            activeOnFinished = null
        }
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }

    private fun stopActivePlayerOnly() {
        activePlayer?.let { player ->
            runCatching {
                if (player.isPlaying) {
                    player.stop()
                }
            }
            runCatching { player.release() }
        }
        activePlayer = null
    }

    private inline fun runOnMain(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post { block() }
        }
    }

    companion object {
        private const val DIALOGUE_UTTERANCE_PREFIX = "arena_dialogue_"
        private val KNOWN_MALE_VOICE_HINTS = listOf(
            "iol", "iom", "tpd", "tpf", "gbd", "rjs", "fis", "iog", "ioh",
        )
    }
}
