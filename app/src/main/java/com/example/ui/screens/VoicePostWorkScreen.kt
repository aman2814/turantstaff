package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalStrings
import com.example.localization.LocalizedChoice
import com.example.localization.TurantChoices
import com.example.model.EmployerProfile
import com.example.model.UserProfile
import com.example.ui.components.ShopPhotoImage
import com.example.ui.components.ShopVerifiedBadge
import com.example.ui.theme.OffWhiteBackground
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.ShiftBlueTint
import com.example.ui.theme.ShiftEmeraldGreen
import com.example.ui.theme.ShiftGreenTint
import com.example.ui.theme.ShiftRedTint
import com.example.ui.theme.ShiftRoyalBlue
import com.example.ui.theme.ShiftUrgentRed
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.util.ImageCompressor
import com.example.util.VoiceNotePlaybackController
import com.example.util.VoiceNoteRecorderController
import com.example.util.VoiceTranscriptParser
import com.example.util.formatDurationSeconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun EmbeddedVoiceNotePlayerCard(
    cacheKey: String,
    title: String,
    durationSec: Int,
    transcript: String,
    hasAudio: Boolean,
    onResolveAudioBase64: suspend () -> String,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val playbackController = remember(context) { VoiceNotePlaybackController(context) }

    DisposableEffect(playbackController) {
        onDispose {
            playbackController.release()
        }
    }

    var isLoadingAudio by remember(cacheKey) { mutableStateOf(false) }
    var isPlaying by remember(cacheKey) { mutableStateOf(false) }
    var hasPrepared by remember(cacheKey) { mutableStateOf(false) }
    var resolvedAudioBase64 by remember(cacheKey) { mutableStateOf<String?>(null) }
    var progress by remember(cacheKey) { mutableFloatStateOf(0f) }
    var currentSec by remember(cacheKey) { mutableIntStateOf(0) }
    var totalSec by remember(cacheKey, durationSec) { mutableIntStateOf(durationSec.coerceAtLeast(4)) }

    LaunchedEffect(isPlaying, cacheKey) {
        while (isPlaying) {
            if (playbackController.hasMediaPlayerFor(cacheKey)) {
                progress = playbackController.currentProgressFraction()
                currentSec = playbackController.currentPositionSeconds()
            } else {
                // Smooth progress approximation for TTS fallback
                delay(400L)
                currentSec = (currentSec + 1).coerceAtMost(totalSec)
                progress = (currentSec.toFloat() / totalSec.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                continue
            }
            delay(200L)
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ShiftBlueTint),
        border = BorderStroke(1.dp, ShiftRoyalBlue.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_note_player_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = {
                        if (isLoadingAudio) return@Surface
                        if (isPlaying) {
                            val handled = playbackController.pauseOrResume(resume = false)
                            if (!handled) {
                                playbackController.stopPlayback()
                            }
                            isPlaying = false
                        } else if (hasPrepared && playbackController.hasMediaPlayerFor(cacheKey)) {
                            playbackController.pauseOrResume(resume = true)
                            isPlaying = true
                        } else {
                            scope.launch {
                                isLoadingAudio = true
                                val audioB64 = resolvedAudioBase64 ?: if (hasAudio) {
                                    onResolveAudioBase64().also { resolvedAudioBase64 = it }
                                } else {
                                    ""
                                }
                                isLoadingAudio = false
                                currentSec = 0
                                progress = 0f
                                val started = playbackController.prepareAndPlay(
                                    cacheKey = cacheKey,
                                    voiceNoteBase64 = audioB64,
                                    fallbackTranscript = transcript,
                                    onDurationReady = { dur ->
                                        totalSec = dur.coerceAtLeast(1)
                                    },
                                    onCompleted = {
                                        isPlaying = false
                                        progress = 0f
                                        currentSec = 0
                                        hasPrepared = false
                                    }
                                )
                                hasPrepared = started
                                isPlaying = started
                            }
                        }
                    },
                    shape = CircleShape,
                    color = ShiftRoyalBlue,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("voice_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isLoadingAudio) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SlateTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${formatDurationSeconds(currentSec)} / ${formatDurationSeconds(totalSec)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ShiftRoyalBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        color = ShiftRoyalBlue,
                        trackColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(100.dp))
                    )

                    Text(
                        text = if (isLoadingAudio) strings.loadingAudioLabel else strings.tapPlayVoiceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (transcript.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PureWhiteCard,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = strings.transcriptLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = ShiftRoyalBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "\"$transcript\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextPrimary,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoicePostWorkScreen(
    user: UserProfile?,
    employerProfile: EmployerProfile?,
    isBusy: Boolean,
    onPostWork: (
        employerPhone: String,
        businessName: String,
        businessType: String,
        shopPhotoBase64: String,
        title: String,
        hireType: String,
        durationMonths: Int?,
        payAmount: Int,
        payUnit: String,
        date: String,
        shiftTiming: String,
        landmark: String,
        localityOverride: String?,
        payoutCycle: String,
        salarySlab: String,
        salaryNotes: String,
        weeklyOff: String,
        experienceRequired: String,
        skillsRequired: List<String>,
        jobHighlights: String,
        aboutShop: String,
        voiceNoteBase64: String,
        voiceNoteTranscript: String,
        voiceNoteDurationSec: Int
    ) -> Unit
) {
    val strings = LocalStrings.current
    val currentLanguage = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val recorderController = remember(context) { VoiceNoteRecorderController(context) }
    DisposableEffect(recorderController) {
        onDispose {
            recorderController.release()
        }
    }

    // Structured canonical chip selections (localized visually via TurantChoices)
    var selectedRole by remember { mutableStateOf("Shop Helper") }
    var selectedSalarySlab by remember { mutableStateOf("₹10,000–₹12,000/mo") }
    var selectedPayoutCycle by remember { mutableStateOf("Monthly") }
    var selectedShiftTiming by remember { mutableStateOf("9 AM – 7 PM") }
    var selectedWeeklyOff by remember { mutableStateOf("Sunday Off") }
    var selectedExperience by remember { mutableStateOf("Fresher OK") }
    var selectedLocality by remember(user?.locality, employerProfile?.locality) {
        mutableStateOf(
            employerProfile?.locality?.ifBlank { null }
                ?: user?.locality?.ifBlank { null }
                ?: "Wellesley Ganj"
        )
    }
    var selectedSkills by remember { mutableStateOf(listOf("Packing")) }

    // Shop details & Shopfront photo
    var shopPhotoBase64 by remember(employerProfile?.shopPhotoBase64) {
        mutableStateOf(employerProfile?.shopPhotoBase64.orEmpty())
    }
    var businessName by remember(employerProfile?.businessName) {
        mutableStateOf(employerProfile?.businessName?.ifBlank { "Shree Ganesh Kirana" } ?: "Shree Ganesh Kirana")
    }
    var businessType by remember(employerProfile?.businessType) {
        mutableStateOf(employerProfile?.businessType?.ifBlank { "Kirana Store" } ?: "Kirana Store")
    }
    var landmark by remember(employerProfile?.landmark, selectedLocality) {
        mutableStateOf(employerProfile?.landmark?.ifBlank { selectedLocality } ?: selectedLocality)
    }

    // Voice recording + parsed text states
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var micAmplitude by remember { mutableFloatStateOf(0.15f) }
    var recorderStatusHint by remember { mutableStateOf("") }
    var voiceNoteBase64 by remember { mutableStateOf("") }
    var voiceNoteDurationSec by remember { mutableIntStateOf(0) }
    var voiceTranscript by remember { mutableStateOf("") }
    var showEditText by remember { mutableStateOf(false) }
    var autoFilledFromVoice by remember { mutableStateOf(false) }

    var jobHighlights by remember {
        mutableStateOf("Customer assistance, shelf stocking, and counter help at our shop.")
    }
    var aboutShop by remember(selectedLocality) {
        mutableStateOf("Verified local shop in $selectedLocality hiring dependable staff.")
    }
    var salaryNotes by remember {
        mutableStateOf("On-time direct payout • Overtime extra if needed")
    }
    var shiftTimingNotes by remember {
        mutableStateOf("9 AM – 7 PM (Sunday Off)")
    }

    fun applyParsedVoiceResult(
        encodedAudio: String,
        durSec: Int,
        transcriptText: String
    ) {
        voiceNoteBase64 = encodedAudio
        voiceNoteDurationSec = durSec
        voiceTranscript = transcriptText
        if (transcriptText.isNotBlank()) {
            val parsed = VoiceTranscriptParser.parseTranscript(transcriptText)
            if (parsed.jobHighlights.isNotBlank()) jobHighlights = parsed.jobHighlights
            if (parsed.aboutShop.isNotBlank()) aboutShop = parsed.aboutShop
            if (parsed.shiftTimingSummary.isNotBlank()) shiftTimingNotes = parsed.shiftTimingSummary
            if (parsed.salaryNotes.isNotBlank()) salaryNotes = parsed.salaryNotes
            parsed.detectedRole?.let { selectedRole = it }
            parsed.detectedSalarySlab?.let { selectedSalarySlab = it }
            parsed.detectedPayoutCycle?.let { selectedPayoutCycle = it }
            parsed.detectedShiftTiming?.let { selectedShiftTiming = it }
            parsed.detectedWeeklyOff?.let { selectedWeeklyOff = it }
            parsed.detectedExperience?.let { selectedExperience = it }
            parsed.detectedLocality?.let { loc ->
                selectedLocality = loc
                landmark = loc
            }
            if (parsed.detectedSkills.isNotEmpty()) {
                selectedSkills = parsed.detectedSkills
            }
            autoFilledFromVoice = true
        }
    }

    fun beginVoiceRecording() {
        isRecording = true
        recordingSeconds = 0
        recorderController.startRecording(
            languageTag = currentLanguage.speechLocale,
            onTranscriptUpdate = { partialOrFinal ->
                voiceTranscript = partialOrFinal
            },
            onRecorderStateChanged = { active, _, statusHint ->
                isRecording = active
                recorderStatusHint = statusHint
            },
            onAutoStopped = { b64, dur, txt ->
                isRecording = false
                applyParsedVoiceResult(b64, dur, txt)
            }
        )
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            beginVoiceRecording()
        } else {
            recorderStatusHint = "Microphone permission denied — tap boxes below or Edit text."
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            recordingSeconds = recorderController.currentElapsedSeconds().coerceIn(0, 15)
            micAmplitude = recorderController.readAmplitudeNormalized()
            delay(150L)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    ImageCompressor.compressBitmapToBase64(bitmap)
                }
                shopPhotoBase64 = encoded
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    ImageCompressor.compressUriToBase64(context, uri)
                }
                if (!encoded.isNullOrBlank()) {
                    shopPhotoBase64 = encoded
                }
            }
        }
    }

    val roles = remember(currentLanguage) { TurantChoices.roles(currentLanguage) }
    val salarySlabs = remember(currentLanguage) { TurantChoices.salarySlabs(currentLanguage) }
    val payoutCycles = remember(currentLanguage) { TurantChoices.payoutCycles(currentLanguage) }
    val shiftTimings = remember(currentLanguage) { TurantChoices.shiftTimings(currentLanguage) }
    val weeklyOffs = remember(currentLanguage) { TurantChoices.weeklyOffs(currentLanguage) }
    val experiences = remember(currentLanguage) { TurantChoices.experienceLevels(currentLanguage) }
    val localities = remember { TurantChoices.localities() }

    val hasValidPhoto = shopPhotoBase64.isNotBlank()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhiteBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Voice-First Hero Recording Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isRecording) ShiftRedTint else PureWhiteCard
                ),
                border = BorderStroke(
                    width = if (isRecording) 1.5.dp else 1.dp,
                    color = if (isRecording) ShiftUrgentRed else ShiftRoyalBlue.copy(alpha = 0.3f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isRecording) ShiftUrgentRed else ShiftBlueTint,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isRecording) Icons.Default.GraphicEq else Icons.Default.Mic,
                                    contentDescription = strings.recordVoiceNoteButton,
                                    tint = if (isRecording) Color.White else ShiftRoyalBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.voicePostHeadline,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SlateTextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.voicePostSubhead,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateTextSecondary,
                                lineHeight = 18.sp
                            )
                        }
                    }

                    if (isRecording) {
                        // Animated Waveform + Live Transcript Preview
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(PureWhiteCard)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(0.55f, 0.9f, 0.7f, 1.0f, 0.65f, 0.85f, 0.5f).forEachIndexed { idx, factor ->
                                    val barHeight by animateFloatAsState(
                                        targetValue = (10f + 22f * micAmplitude * factor * (if (idx % 2 == 0) 1f else 0.82f)),
                                        label = "WaveBar$idx"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(barHeight.dp)
                                            .clip(RoundedCornerShape(100.dp))
                                            .background(ShiftUrgentRed)
                                    )
                                }
                            }
                            Text(
                                text = "${formatDurationSeconds(recordingSeconds)} / 0:15",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = ShiftUrgentRed
                            )
                        }

                        Text(
                            text = voiceTranscript.ifBlank { strings.recordingListeningHint },
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextPrimary,
                            fontWeight = FontWeight.Medium
                        )

                        Button(
                            onClick = {
                                val (b64, dur, txt) = recorderController.finishRecording()
                                isRecording = false
                                applyParsedVoiceResult(b64, dur, txt)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShiftUrgentRed,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 50.dp)
                                .testTag("stop_voice_record_button")
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.stopAndAutoFillButton,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    beginVoiceRecording()
                                } else {
                                    recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShiftRoyalBlue,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 50.dp)
                                .testTag("record_voice_note_button")
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (voiceNoteBase64.isNotBlank() || voiceTranscript.isNotBlank()) {
                                    strings.reRecordVoiceButton
                                } else {
                                    "${strings.recordVoiceNoteButton} (${currentLanguage.nativeName})"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (recorderStatusHint.isNotBlank()) {
                            Text(
                                text = recorderStatusHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateTextSecondary
                            )
                        }
                    }

                    if (!isRecording && (voiceNoteBase64.isNotBlank() || voiceTranscript.isNotBlank())) {
                        EmbeddedVoiceNotePlayerCard(
                            cacheKey = "draft_${voiceNoteBase64.hashCode()}_${voiceTranscript.hashCode()}",
                            title = strings.voiceTranscriptPreviewLabel,
                            durationSec = voiceNoteDurationSec.coerceAtLeast(4),
                            transcript = voiceTranscript,
                            hasAudio = voiceNoteBase64.isNotBlank(),
                            onResolveAudioBase64 = { voiceNoteBase64 }
                        )
                    }
                }
            }

            // 2. Mandatory Shopfront Photo Card (* Required, full-width 180.dp banner preview)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (hasValidPhoto) ShiftEmeraldGreen else ShiftUrgentRed
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.shopPhotoCardTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = SlateTextPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (hasValidPhoto) {
                            ShopVerifiedBadge()
                        } else {
                            Surface(shape = RoundedCornerShape(6.dp), color = ShiftRedTint) {
                                Text(
                                    text = strings.requiredTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ShiftUrgentRed,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (hasValidPhoto) {
                        ShopPhotoImage(
                            base64 = shopPhotoBase64,
                            contentDescription = "Uploaded shopfront photo preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ShiftRedTint.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddAPhoto,
                                    contentDescription = "Add shop photo",
                                    tint = ShiftUrgentRed,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = strings.shopPhotoEmptyHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ShiftUrgentRed,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                try {
                                    cameraLauncher.launch(null)
                                } catch (_: Exception) {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("voice_camera_photo_button")
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.cameraButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("voice_gallery_photo_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.galleryButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Text(
                        text = strings.sampleShopPhotoPrompt,
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateTextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SampleShopChip(
                            label = "Kirana",
                            modifier = Modifier.weight(1f),
                            testTag = "voice_demo_photo_kirana"
                        ) {
                            scope.launch {
                                shopPhotoBase64 = withContext(Dispatchers.IO) {
                                    ImageCompressor.compressDrawableToBase64(context, R.drawable.img_shop_kirana)
                                }
                                businessType = "Kirana Store"
                            }
                        }
                        SampleShopChip(
                            label = "Garments",
                            modifier = Modifier.weight(1f),
                            testTag = "voice_demo_photo_garments"
                        ) {
                            scope.launch {
                                shopPhotoBase64 = withContext(Dispatchers.IO) {
                                    ImageCompressor.compressDrawableToBase64(context, R.drawable.img_shop_garments)
                                }
                                businessType = "Garment Shop"
                            }
                        }
                        SampleShopChip(
                            label = "Warehouse",
                            modifier = Modifier.weight(1f),
                            testTag = "voice_demo_photo_warehouse"
                        ) {
                            scope.launch {
                                shopPhotoBase64 = withContext(Dispatchers.IO) {
                                    ImageCompressor.compressDrawableToBase64(context, R.drawable.img_shop_warehouse)
                                }
                                businessType = "Warehouse"
                            }
                        }
                    }
                }
            }

            // 3. Seven Zero-Typing Tap-Chip Selectors
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ChoiceChipGroup(
                        title = strings.selectRoleLabel,
                        choices = roles,
                        selectedCanonical = selectedRole,
                        onSelect = { selectedRole = it },
                        tagPrefix = "voice_role"
                    )

                    HorizontalDivider(color = SlateBorder)

                    ChoiceChipGroup(
                        title = strings.selectSalarySlabLabel,
                        choices = salarySlabs,
                        selectedCanonical = selectedSalarySlab,
                        onSelect = { slab ->
                            selectedSalarySlab = slab
                            if (slab.contains("/day")) {
                                selectedPayoutCycle = "Daily"
                            } else if (selectedPayoutCycle == "Daily") {
                                selectedPayoutCycle = "Monthly"
                            }
                        },
                        tagPrefix = "voice_slab"
                    )

                    HorizontalDivider(color = SlateBorder)

                    ChoiceChipGroup(
                        title = strings.selectPayoutCycleLabel,
                        choices = payoutCycles,
                        selectedCanonical = selectedPayoutCycle,
                        onSelect = { cycle ->
                            selectedPayoutCycle = cycle
                            if (cycle == "Daily" && !selectedSalarySlab.contains("/day")) {
                                selectedSalarySlab = "₹400–₹500/day"
                            }
                        },
                        tagPrefix = "voice_payout"
                    )

                    HorizontalDivider(color = SlateBorder)

                    ChoiceChipGroup(
                        title = strings.selectShiftTimingLabel,
                        choices = shiftTimings,
                        selectedCanonical = selectedShiftTiming,
                        onSelect = { selectedShiftTiming = it },
                        tagPrefix = "voice_timing"
                    )

                    HorizontalDivider(color = SlateBorder)

                    ChoiceChipGroup(
                        title = strings.selectWeeklyOffLabel,
                        choices = weeklyOffs,
                        selectedCanonical = selectedWeeklyOff,
                        onSelect = { selectedWeeklyOff = it },
                        tagPrefix = "voice_off"
                    )

                    HorizontalDivider(color = SlateBorder)

                    ChoiceChipGroup(
                        title = strings.selectExperienceLabel,
                        choices = experiences,
                        selectedCanonical = selectedExperience,
                        onSelect = { selectedExperience = it },
                        tagPrefix = "voice_exp"
                    )

                    HorizontalDivider(color = SlateBorder)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = ShiftRoyalBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.selectLocalityLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SlateTextPrimary
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            localities.forEach { loc ->
                                val selected = selectedLocality.equals(loc, ignoreCase = true)
                                SelectableChipPill(
                                    label = loc,
                                    selected = selected,
                                    onClick = {
                                        selectedLocality = loc
                                        landmark = loc
                                    },
                                    testTag = "voice_loc_${loc.lowercase().replace(" ", "_")}"
                                )
                            }
                        }
                    }
                }
            }

            // 4. Auto-Filled Summary Card + Optional "Edit text" Toggle
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = if (autoFilledFromVoice) ShiftEmeraldGreen else ShiftRoyalBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.autoSummaryCardTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SlateTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = { showEditText = !showEditText },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("toggle_edit_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (showEditText) strings.editTextToggleHide else strings.editTextToggleShow,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (autoFilledFromVoice) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ShiftGreenTint
                        ) {
                            Text(
                                text = strings.voiceAutoFilledBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = ShiftEmeraldGreen,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    SummaryLine(label = strings.shopNameLabel.removeSuffix(" *"), value = "$businessName • $selectedLocality")
                    SummaryLine(label = strings.jobHighlightsLabel, value = jobHighlights)
                    SummaryLine(label = strings.aboutShopLabel, value = aboutShop)
                    SummaryLine(label = strings.salaryNotesLabel, value = "$selectedSalarySlab • $salaryNotes")

                    AnimatedVisibility(visible = showEditText) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = businessName,
                                onValueChange = { businessName = it },
                                label = { Text(strings.shopNameLabel) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_shop_name_input")
                            )
                            OutlinedTextField(
                                value = landmark,
                                onValueChange = { landmark = it },
                                label = { Text(strings.landmarkLabel) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_landmark_input")
                            )
                            OutlinedTextField(
                                value = jobHighlights,
                                onValueChange = { jobHighlights = it },
                                label = { Text(strings.jobHighlightsLabel) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = aboutShop,
                                onValueChange = { aboutShop = it },
                                label = { Text(strings.aboutShopLabel) },
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = salaryNotes,
                                onValueChange = { salaryNotes = it },
                                label = { Text(strings.salaryNotesLabel) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            if (!hasValidPhoto) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ShiftRedTint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.shopPhotoMandatoryNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = ShiftUrgentRed,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            // 5. Primary Submit CTA
            Button(
                onClick = {
                    val (hireType, payAmount, payUnit) = resolvePayTuple(selectedSalarySlab, selectedPayoutCycle)
                    val combinedSkills = (selectedSkills + selectedRole).distinct().take(6)
                    val displayShift = if (shiftTimingNotes.contains(selectedShiftTiming)) {
                        shiftTimingNotes
                    } else {
                        selectedShiftTiming
                    }
                    onPostWork(
                        user?.phone.orEmpty(),
                        businessName.trim().ifBlank { "Local Shop" },
                        businessType.trim().ifBlank { "Kirana Store" },
                        shopPhotoBase64,
                        selectedRole,
                        hireType,
                        null,
                        payAmount,
                        payUnit,
                        if (hireType == "one_day") "Today" else "Immediate Joining",
                        displayShift,
                        landmark.trim().ifBlank { selectedLocality },
                        selectedLocality,
                        selectedPayoutCycle,
                        selectedSalarySlab,
                        salaryNotes,
                        selectedWeeklyOff,
                        selectedExperience,
                        combinedSkills,
                        jobHighlights,
                        aboutShop,
                        voiceNoteBase64,
                        voiceTranscript,
                        voiceNoteDurationSec
                    )
                },
                enabled = !isBusy && hasValidPhoto && !isRecording,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ShiftRoyalBlue,
                    contentColor = Color.White,
                    disabledContainerColor = SlateBorder,
                    disabledContentColor = SlateMuted
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 54.dp)
                    .testTag("post_work_submit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = strings.postWorkForFree,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(86.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceChipGroup(
    title: String,
    choices: List<LocalizedChoice>,
    selectedCanonical: String,
    onSelect: (String) -> Unit,
    tagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = SlateTextPrimary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            choices.forEachIndexed { idx, choice ->
                val selected = selectedCanonical.equals(choice.canonicalValue, ignoreCase = true)
                SelectableChipPill(
                    label = choice.displayLabel,
                    selected = selected,
                    onClick = { onSelect(choice.canonicalValue) },
                    testTag = "${tagPrefix}_$idx"
                )
            }
        }
    }
}

@Composable
private fun SelectableChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ShiftBlueTint else OffWhiteBackground,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ShiftRoyalBlue else SlateBorder
        ),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = ShiftRoyalBlue,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) ShiftRoyalBlue else SlateTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SampleShopChip(
    label: String,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = OffWhiteBackground,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = SlateTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SlateTextSecondary,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = SlateTextPrimary,
            lineHeight = 18.sp
        )
    }
}

private fun resolvePayTuple(salarySlab: String, payoutCycle: String): Triple<String, Int, String> {
    if (salarySlab.contains("/day") || payoutCycle == "Daily") {
        return Triple("one_day", 500, "per_day")
    }
    val monthlyPay = when (salarySlab) {
        "₹8,000–₹10,000/mo" -> 9000
        "₹10,000–₹12,000/mo" -> 11000
        "₹12,000–₹15,000/mo" -> 13500
        "₹15,000+/mo" -> 16000
        else -> 11000
    }
    return Triple("full_time", monthlyPay, "per_month")
}
