package com.example.util

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Base64
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ParsedVoiceJobDetails(
    val fullTranscript: String,
    val jobHighlights: String,
    val aboutShop: String,
    val shiftTimingSummary: String,
    val salaryNotes: String,
    val detectedRole: String? = null,
    val detectedSalarySlab: String? = null,
    val detectedPayoutCycle: String? = null,
    val detectedShiftTiming: String? = null,
    val detectedWeeklyOff: String? = null,
    val detectedExperience: String? = null,
    val detectedLocality: String? = null,
    val detectedSkills: List<String> = emptyList()
)

object VoiceTranscriptParser {

    fun parseTranscript(rawText: String): ParsedVoiceJobDetails {
        val text = rawText.trim()
        if (text.isBlank()) {
            return ParsedVoiceJobDetails(
                fullTranscript = "",
                jobHighlights = "",
                aboutShop = "",
                shiftTimingSummary = "",
                salaryNotes = ""
            )
        }

        val lower = text.lowercase(Locale.ROOT)
        val sentences = text
            .split(Regex("[।.!?\\n]+|(?<=\\b(?:and|aur|or)\\b)", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.length > 2 }

        // 1. Detect Role
        val detectedRole = when {
            lower.containsAny("kitchen", "cook", "chef", "rasoi", "chai", "dhaba", "hotel", "रसोई", "खाना", "चाय") -> "Kitchen Staff"
            lower.containsAny("delivery", "rider", "bike", "parcel", "courier", "डिलीवरी", "पार्सल") -> "Delivery"
            lower.containsAny("counter", "billing", "cashier", "bill", "pos", "काउंटर", "बिलिंग") -> "Counter / Billing"
            lower.containsAny("sales", "bech", "showroom", "customer", "सेल्स", "बिक्री") -> "Sales Boy/Girl"
            lower.containsAny("clean", "safai", "housekeeping", "jhadu", "sweeper", "सफाई") -> "Cleaner / Housekeeping"
            lower.containsAny("guard", "security", "watchman", "chowkidar", "गार्ड", "चौकीदार") -> "Guard"
            lower.containsAny("helper", "madad", "packing", "godown", "kirana", "dukan", "shop", "हेल्पर", "पैकिंग", "दुकान") -> "Shop Helper"
            else -> null
        }

        // 2. Detect Salary Amount & Slab
        val numberRegex = Regex("(?:₹|rs\\.?|inr)?\\s*(\\d{3,5})(?:\\s*(?:k|hazar|हजार))?", RegexOption.IGNORE_CASE)
        val amountMatches = numberRegex.findAll(lower).mapNotNull { match ->
            val rawNum = match.groupValues[1].toIntOrNull() ?: return@mapNotNull null
            val hasK = match.value.contains("k", ignoreCase = true) ||
                match.value.contains("hazar", ignoreCase = true) ||
                match.value.contains("हजार")
            val normalized = if (hasK && rawNum in 1..99) rawNum * 1000 else rawNum
            normalized.takeIf { it in 250..100_000 }
        }.toList()

        val isDailyMention = lower.containsAny("per day", "/day", "daily", "roj", "roz", "dihadi", "दिहाड़ी", "रोज़", "रोज", "प्रतिदिन")
        val isWeeklyMention = lower.containsAny("weekly", "hafta", "hafte", "हफ्ता", "साप्ताहिक")
        val primaryAmount = amountMatches.firstOrNull()

        val detectedPayoutCycle = when {
            isDailyMention || (primaryAmount != null && primaryAmount in 250..950) -> "Daily"
            isWeeklyMention -> "Weekly"
            lower.containsAny("month", "mahina", "mahine", "salary", "महीना", "महीने") || (primaryAmount != null && primaryAmount >= 5000) -> "Monthly"
            else -> null
        }

        val detectedSalarySlab = when {
            detectedPayoutCycle == "Daily" || (primaryAmount != null && primaryAmount in 250..950) -> "₹400–₹500/day"
            primaryAmount != null && primaryAmount in 1000..10000 -> "₹8,000–₹10,000/mo"
            primaryAmount != null && primaryAmount in 10001..12000 -> "₹10,000–₹12,000/mo"
            primaryAmount != null && primaryAmount in 12001..15000 -> "₹12,000–₹15,000/mo"
            primaryAmount != null && primaryAmount > 15000 -> "₹15,000+/mo"
            else -> null
        }

        // 3. Detect Shift Timing
        val detectedShiftTiming = when {
            lower.containsAny("flexible", "any time", "part time", "अपनी मर्जी", "फ्लेक्सिबल") -> "Flexible"
            lower.containsAny("11", "eleven", "ग्यारह") && lower.containsAny("9", "nine", "नौ") -> "11 AM – 9 PM"
            lower.containsAny("10", "ten", "दस") && lower.containsAny("8", "eight", "आठ") -> "10 AM – 8 PM"
            lower.containsAny("9", "nine", "नौ") && lower.containsAny("7", "seven", "सात") -> "9 AM – 7 PM"
            lower.containsAny("morning", "subah", "सुबह") -> "9 AM – 7 PM"
            lower.containsAny("evening", "dopahar", "शाम") -> "11 AM – 9 PM"
            else -> null
        }

        // 4. Detect Weekly Off
        val detectedWeeklyOff = when {
            lower.containsAny("sunday", "ravivar", "itwar", "रविवार", "इतवार") -> "Sunday Off"
            lower.containsAny("monday", "somvar", "सोमवार") -> "Monday Off"
            lower.containsAny("4 days", "no fixed", "rotational", "koi fix", "4 chutti") -> "No Fixed Off (4 days/mo)"
            else -> null
        }

        // 5. Detect Experience
        val detectedExperience = when {
            lower.containsAny("1 year", "2 year", "1-2", "experienced", "anubhav", "साल") -> "1–2 Years"
            lower.containsAny("6 month", "6+", "chhah mahine", "half year", "महीने का अनुभव") -> "6+ Months"
            lower.containsAny("fresher", "no experience", "naya", "bina anubhav", "फ्रेशर") -> "Fresher OK"
            else -> null
        }

        // 6. Detect Locality
        val detectedLocality = when {
            lower.containsAny("wellesley", "ghantaghar", "वेलस्ली", "घंटाघर") -> "Wellesley Ganj"
            lower.containsAny("teliyaganj", "station", "तेलियागंज", "स्टेशन") -> "Teliyaganj"
            lower.containsAny("vindhyachal", "mandir", "विंध्याचल") -> "Vindhyachal"
            lower.containsAny("civil lines", "सिविल लाइंस") -> "Civil Lines"
            lower.containsAny("mirzapur", "मिर्जापुर") -> "Mirzapur Main"
            else -> null
        }

        // 7. Extract skills
        val detectedSkills = buildList {
            if (lower.containsAny("pack", "godown", "stock", "पैकिंग")) add("Packing")
            if (lower.containsAny("bill", "counter", "cash", "काउंटर")) add("Counter")
            if (lower.containsAny("deliver", "bike", "scooty", "डिलीवरी")) add("Delivery")
            if (lower.containsAny("customer", "sales", "बातचीत")) add("Customer Handling")
            if (lower.containsAny("clean", "safai", "सफाई")) add("Cleaning")
            if (lower.containsAny("cook", "tea", "chai", "kitchen", "खाना")) add("Kitchen Support")
            if (isEmpty() && detectedRole != null) {
                add(detectedRole)
            }
        }

        // 8. Categorize sentences into Job Highlights, About Shop, Shift Timings, Salary Notes
        val shopSentences = sentences.filter {
            it.lowercase(Locale.ROOT).containsAny(
                "shop", "dukan", "store", "mart", "emporium", "godown", "restaurant",
                "hotel", "kirana", "garment", "located", "near", "दुकान", "स्टोर", "बाजार"
            )
        }
        val timingSentences = sentences.filter {
            it.lowercase(Locale.ROOT).containsAny(
                "am", "pm", "baje", "subah", "shaam", "raat", "shift", "timing", "off",
                "chutti", "sunday", "monday", "बजे", "सुबह", "शाम", "छुट्टी"
            )
        }
        val salarySentences = sentences.filter {
            it.lowercase(Locale.ROOT).containsAny(
                "₹", "rs", "rupay", "rupee", "salary", "mahina", "pay", "daily", "weekly",
                "overtime", "bonus", "khana", "chai", "रुपये", "महीना", "सैलरी", "बोनस"
            )
        }
        val dutySentences = sentences.filterNot {
            shopSentences.contains(it) && !it.lowercase(Locale.ROOT).containsAny("helper", "staff", "work", "kaam", "chahiye", "chahie")
        }

        val jobHighlights = when {
            dutySentences.isNotEmpty() -> dutySentences.joinToString(" • ")
            else -> text
        }.take(600)

        val aboutShop = when {
            shopSentences.isNotEmpty() -> shopSentences.joinToString(". ")
            detectedLocality != null -> "Verified local business in $detectedLocality looking for reliable staff."
            else -> "Verified local shop hiring dependable nearby staff."
        }.take(600)

        val shiftTimingSummary = when {
            timingSentences.isNotEmpty() -> timingSentences.joinToString(" • ")
            detectedShiftTiming != null -> "$detectedShiftTiming (${detectedWeeklyOff ?: "Sunday Off"})"
            else -> "Standard daytime shop shift"
        }.take(200)

        val salaryNotes = when {
            salarySentences.isNotEmpty() -> salarySentences.joinToString(" • ")
            detectedSalarySlab != null -> "$detectedSalarySlab (${detectedPayoutCycle ?: "Monthly"} payout)"
            else -> "On-time direct payout • Overtime extra if needed"
        }.take(200)

        return ParsedVoiceJobDetails(
            fullTranscript = text,
            jobHighlights = jobHighlights,
            aboutShop = aboutShop,
            shiftTimingSummary = shiftTimingSummary,
            salaryNotes = salaryNotes,
            detectedRole = detectedRole,
            detectedSalarySlab = detectedSalarySlab,
            detectedPayoutCycle = detectedPayoutCycle,
            detectedShiftTiming = detectedShiftTiming,
            detectedWeeklyOff = detectedWeeklyOff,
            detectedExperience = detectedExperience,
            detectedLocality = detectedLocality,
            detectedSkills = detectedSkills
        )
    }

    private fun String.containsAny(vararg keywords: String): Boolean {
        return keywords.any { this.contains(it) }
    }
}

class VoiceNoteRecorderController(
    private val context: Context
) {
    private var mediaRecorder: MediaRecorder? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var outputFile: File? = null
    private var recordingStartMs: Long = 0L
    private var isActive = false

    private val accumulatedTranscript = StringBuilder()
    private var currentPartial: String = ""

    fun startRecording(
        languageTag: String = "hi-IN",
        onTranscriptUpdate: (String) -> Unit,
        onRecorderStateChanged: (recordingAudio: Boolean, recognizerAvailable: Boolean, statusHint: String) -> Unit,
        onAutoStopped: (audioBase64: String, durationSec: Int, transcript: String) -> Unit
    ) {
        stopInternal(releaseOnly = true)
        accumulatedTranscript.clear()
        currentPartial = ""

        val dir = File(context.cacheDir, "voice_notes").apply { mkdirs() }
        val file = File(dir, "turant_note_${System.currentTimeMillis()}.m4a")
        outputFile = file
        recordingStartMs = System.currentTimeMillis()

        var audioStarted = false
        try {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(16000)
                setAudioEncodingBitRate(16000)
                setMaxDuration(15_000)
                setMaxFileSize(120_000L)
                setOutputFile(file.absolutePath)
                setOnInfoListener { _, what, _ ->
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED ||
                        what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_FILESIZE_REACHED
                    ) {
                        val (b64, dur, txt) = finishRecording()
                        onAutoStopped(b64, dur, txt)
                    }
                }
                prepare()
                start()
            }
            mediaRecorder = recorder
            audioStarted = true
        } catch (_: Exception) {
            mediaRecorder?.runCatching { release() }
            mediaRecorder = null
            audioStarted = false
        }

        val hasSpeechRecognizer = SpeechRecognizer.isRecognitionAvailable(context)
        var speechStarted = false
        if (hasSpeechRecognizer) {
            try {
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}

                    override fun onError(error: Int) {
                        if (!isActive) return
                        when (error) {
                            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                            SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> {
                                if (languageTag != "en-IN") {
                                    startRecognizerIntent(recognizer, "en-IN")
                                }
                            }
                            SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                                if (isActive) {
                                    startRecognizerIntent(recognizer, languageTag)
                                }
                            }
                            else -> {
                                // Keep MediaRecorder active even if SpeechRecognizer hits mic contention
                            }
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        val best = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (best.isNotBlank()) {
                            if (accumulatedTranscript.isNotEmpty()) accumulatedTranscript.append(" ")
                            accumulatedTranscript.append(best)
                            currentPartial = ""
                            onTranscriptUpdate(accumulatedTranscript.toString())
                        }
                        if (isActive) {
                            startRecognizerIntent(recognizer, languageTag)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            currentPartial = partial
                            val combined = listOf(accumulatedTranscript.toString(), partial)
                                .filter { it.isNotBlank() }
                                .joinToString(" ")
                            onTranscriptUpdate(combined)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
                speechRecognizer = recognizer
                startRecognizerIntent(recognizer, languageTag)
                speechStarted = true
            } catch (_: Exception) {
                speechRecognizer?.runCatching { destroy() }
                speechRecognizer = null
                speechStarted = false
            }
        }

        isActive = audioStarted || speechStarted
        val statusHint = when {
            audioStarted && speechStarted -> "Recording audio & transcribing ($languageTag)..."
            audioStarted -> "Recording voice note (.m4a)..."
            speechStarted -> "Listening for Hindi / English speech..."
            else -> "Microphone busy — tap Edit text to type details."
        }
        onRecorderStateChanged(isActive, hasSpeechRecognizer, statusHint)
    }

    private fun startRecognizerIntent(recognizer: SpeechRecognizer, languageTag: String) {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            recognizer.startListening(intent)
        } catch (_: Exception) {
        }
    }

    fun readAmplitudeNormalized(): Float {
        val amp = try {
            mediaRecorder?.maxAmplitude ?: 0
        } catch (_: Exception) {
            0
        }
        return (amp.toFloat() / 16000f).coerceIn(0.08f, 1f)
    }

    fun currentElapsedSeconds(): Int {
        if (!isActive || recordingStartMs <= 0L) return 0
        return ((System.currentTimeMillis() - recordingStartMs) / 1000L).toInt().coerceAtLeast(0)
    }

    fun finishRecording(): Triple<String, Int, String> {
        val durationSec = currentElapsedSeconds().coerceAtLeast(1)
        stopInternal(releaseOnly = false)

        val finalTranscript = listOf(accumulatedTranscript.toString(), currentPartial)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .trim()

        val encodedAudio = try {
            val file = outputFile
            if (file != null && file.exists() && file.length() > 128L) {
                val bytes = file.readBytes()
                if (bytes.size <= 165_000) {
                    Base64.encodeToString(bytes, Base64.NO_WRAP)
                } else {
                    ""
                }
            } else {
                ""
            }
        } catch (_: Exception) {
            ""
        }

        return Triple(encodedAudio, if (encodedAudio.isNotBlank() || finalTranscript.isNotBlank()) durationSec else 0, finalTranscript)
    }

    fun release() {
        stopInternal(releaseOnly = true)
    }

    private fun stopInternal(releaseOnly: Boolean) {
        isActive = false
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null

        try {
            mediaRecorder?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaRecorder?.reset()
            mediaRecorder?.release()
        } catch (_: Exception) {
        }
        mediaRecorder = null

        if (releaseOnly) {
            outputFile?.runCatching { delete() }
        }
    }
}

class VoiceNotePlaybackController(
    private val context: Context
) {
    private var mediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var preparedCacheKey: String = ""

    suspend fun prepareAndPlay(
        cacheKey: String,
        voiceNoteBase64: String,
        fallbackTranscript: String,
        onDurationReady: (Int) -> Unit,
        onCompleted: () -> Unit
    ): Boolean {
        stopPlayback()
        if (voiceNoteBase64.isNotBlank()) {
            val tempFile = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = Base64.decode(voiceNoteBase64, Base64.DEFAULT)
                    val dir = File(context.cacheDir, "voice_playback").apply { mkdirs() }
                    val file = File(dir, "play_${cacheKey.hashCode()}.m4a")
                    if (!file.exists() || file.length() != bytes.size.toLong()) {
                        file.writeBytes(bytes)
                    }
                    file
                }.getOrNull()
            }
            if (tempFile != null && tempFile.exists()) {
                return try {
                    val player = MediaPlayer().apply {
                        setDataSource(tempFile.absolutePath)
                        prepare()
                        setOnCompletionListener {
                            onCompleted()
                        }
                    }
                    mediaPlayer = player
                    preparedCacheKey = cacheKey
                    val durSec = (player.duration / 1000).coerceAtLeast(1)
                    onDurationReady(durSec)
                    player.start()
                    true
                } catch (_: Exception) {
                    mediaPlayer?.runCatching { release() }
                    mediaPlayer = null
                    playWithTtsFallback(fallbackTranscript, onDurationReady, onCompleted)
                }
            }
        }
        return playWithTtsFallback(fallbackTranscript, onDurationReady, onCompleted)
    }

    private fun playWithTtsFallback(
        transcript: String,
        onDurationReady: (Int) -> Unit,
        onCompleted: () -> Unit
    ): Boolean {
        val textToSpeak = transcript.trim()
        if (textToSpeak.isBlank()) return false

        val approxSeconds = (textToSpeak.split(" ").size / 2).coerceIn(4, 25)
        onDurationReady(approxSeconds)

        if (tts != null && ttsReady) {
            speakText(textToSpeak, onCompleted)
            return true
        }
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                val engine = tts ?: return@TextToSpeech
                val hiLocale = Locale.Builder().setLanguage("hi").setRegion("IN").build()
                val res = engine.setLanguage(hiLocale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.language = Locale.Builder().setLanguage("en").setRegion("IN").build()
                }
                speakText(textToSpeak, onCompleted)
            } else {
                onCompleted()
            }
        }
        return true
    }

    private fun speakText(text: String, onCompleted: () -> Unit) {
        val engine = tts ?: return
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                onCompleted()
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onCompleted()
            }
        })
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "turant_voice_${System.currentTimeMillis()}")
    }

    fun pauseOrResume(resume: Boolean): Boolean {
        val player = mediaPlayer
        return if (player != null) {
            try {
                if (resume) player.start() else player.pause()
                true
            } catch (_: Exception) {
                false
            }
        } else {
            false
        }
    }

    fun seekToProgress(fraction: Float) {
        val player = mediaPlayer ?: return
        try {
            val dur = player.duration
            if (dur > 0) {
                player.seekTo((dur * fraction.coerceIn(0f, 1f)).toInt())
            }
        } catch (_: Exception) {
        }
    }

    fun currentProgressFraction(): Float {
        val player = mediaPlayer ?: return 0f
        return try {
            val dur = player.duration
            if (dur > 0) (player.currentPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
        } catch (_: Exception) {
            0f
        }
    }

    fun currentPositionSeconds(): Int {
        val player = mediaPlayer ?: return 0
        return try {
            (player.currentPosition / 1000).coerceAtLeast(0)
        } catch (_: Exception) {
            0
        }
    }

    fun hasMediaPlayerFor(cacheKey: String): Boolean {
        return mediaPlayer != null && preparedCacheKey == cacheKey
    }

    fun stopPlayback() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        preparedCacheKey = ""
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun release() {
        stopPlayback()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        ttsReady = false
    }
}

fun formatDurationSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}
