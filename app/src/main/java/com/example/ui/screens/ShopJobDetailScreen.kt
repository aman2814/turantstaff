package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalStrings
import com.example.localization.TurantChoices
import com.example.model.JobPosting
import com.example.model.ShopReview
import com.example.model.UiState
import com.example.ui.components.DirectConnectRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RupeePayPill
import com.example.ui.components.ShopPhotoImage
import com.example.ui.components.ShopVerifiedBadge
import com.example.ui.components.formatInr
import com.example.ui.components.hasValidContactNumber
import com.example.ui.components.openPhoneDialer
import com.example.ui.theme.OffWhiteBackground
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.ShiftAmberStar
import com.example.ui.theme.ShiftAmberTint
import com.example.ui.theme.ShiftBlueTint
import com.example.ui.theme.ShiftEmeraldGreen
import com.example.ui.theme.ShiftGreenTint
import com.example.ui.theme.ShiftRedTint
import com.example.ui.theme.ShiftRoyalBlue
import com.example.ui.theme.ShiftUrgentRed
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.util.LocationHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShopJobDetailScreen(
    job: JobPosting,
    distanceLabel: String,
    similarJobs: List<JobPosting>,
    isApplied: Boolean,
    isFollowingShop: Boolean,
    isSavedJob: Boolean,
    reviewsState: UiState<List<ShopReview>>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onResolveVoiceAudio: suspend (JobPosting) -> String,
    onToggleSaveJob: (String) -> Unit,
    onToggleFollowShop: (employerId: String, businessName: String) -> Unit,
    onSelectShopForReviews: (String) -> Unit,
    onSubmitReview: (employerId: String, businessName: String, rating: Int, comment: String, roleWorked: String, onDone: () -> Unit) -> Unit,
    onApplyJob: (JobPosting) -> Unit,
    onOpenSimilarJob: (JobPosting) -> Unit
) {
    val strings = LocalStrings.current
    val currentLanguage = LocalAppLanguage.current
    val context = LocalContext.current
    var selectedTab by remember(job.id) { mutableIntStateOf(0) } // 0 = Job Details, 1 = About Shop, 2 = Reviews

    LaunchedEffect(job.employerId) {
        onSelectShopForReviews(job.employerId)
    }

    val rolesChoices = remember(currentLanguage) { TurantChoices.roles(currentLanguage) }
    val payoutChoices = remember(currentLanguage) { TurantChoices.payoutCycles(currentLanguage) }
    val timingChoices = remember(currentLanguage) { TurantChoices.shiftTimings(currentLanguage) }
    val weeklyOffChoices = remember(currentLanguage) { TurantChoices.weeklyOffs(currentLanguage) }
    val experienceChoices = remember(currentLanguage) { TurantChoices.experienceLevels(currentLanguage) }

    val localizedTitle = remember(job.title, rolesChoices) {
        TurantChoices.displayForCanonical(rolesChoices, job.title)
    }
    val localizedPayout = remember(job.payoutCycle, payoutChoices) {
        TurantChoices.displayForCanonical(payoutChoices, job.payoutCycle)
    }
    val localizedShiftTiming = remember(job.shiftTiming, timingChoices) {
        TurantChoices.displayForCanonical(timingChoices, job.shiftTiming)
    }
    val localizedWeeklyOff = remember(job.weeklyOff, weeklyOffChoices) {
        TurantChoices.displayForCanonical(weeklyOffChoices, job.weeklyOff)
    }
    val localizedExperience = remember(job.experienceRequired, experienceChoices) {
        TurantChoices.displayForCanonical(experienceChoices, job.experienceRequired)
    }

    val salaryDisplay = remember(job.salarySlab, job.payAmount, job.payUnit, strings) {
        job.salarySlab.ifBlank {
            val unitSuffix = if (job.payUnit == "per_month") strings.perMonthLabel else strings.perDayLabel
            "${formatInr(job.payAmount)} $unitSuffix"
        }
    }
    val hasEmployerContact = remember(job.employerPhone) {
        hasValidContactNumber(job.employerPhone)
    }
    val whatsappInquiry = remember(localizedTitle, job.businessName, strings.whatsappJobInquiryTemplate) {
        strings.buildWhatsAppInquiryMessage(
            role = localizedTitle,
            shopName = job.businessName
        )
    }

    Scaffold(
        containerColor = OffWhiteBackground,
        bottomBar = {
            Surface(
                color = PureWhiteCard,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(thickness = 1.dp, color = SlateBorder)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Follow shop toggle for new openings
                        Surface(
                            onClick = { onToggleFollowShop(job.employerId, job.businessName) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isFollowingShop) ShiftGreenTint else ShiftBlueTint,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isFollowingShop) ShiftEmeraldGreen.copy(alpha = 0.45f) else ShiftRoyalBlue.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("follow_shop_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isFollowingShop) Icons.Default.Check else Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (isFollowingShop) ShiftEmeraldGreen else ShiftRoyalBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isFollowingShop) strings.followingShopButton else strings.followShopButton,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFollowingShop) ShiftEmeraldGreen else ShiftRoyalBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    openPhoneDialer(
                                        context = context,
                                        rawPhone = job.employerPhone,
                                        unavailableMessage = strings.dialerUnavailableFallback
                                    )
                                },
                                enabled = hasEmployerContact,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (hasEmployerContact) ShiftRoyalBlue else SlateBorder
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("detail_call_shop_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Call,
                                    contentDescription = strings.callShopLabel,
                                    tint = if (hasEmployerContact) ShiftRoyalBlue else SlateTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.callShopLabel,
                                    color = if (hasEmployerContact) ShiftRoyalBlue else SlateTextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = { if (!isApplied && !isBusy) onApplyJob(job) },
                                enabled = !isApplied && !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isApplied) ShiftGreenTint else ShiftRoyalBlue,
                                    contentColor = if (isApplied) ShiftEmeraldGreen else Color.White,
                                    disabledContainerColor = ShiftGreenTint,
                                    disabledContentColor = ShiftEmeraldGreen
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.35f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("detail_apply_button")
                            ) {
                                Text(
                                    text = if (isApplied) strings.appliedCheck else strings.applyFree,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Full-width 180.dp High-Resolution Shopfront Banner + Top Action Buttons
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    ShopPhotoImage(
                        base64 = job.shopPhotoBase64,
                        contentDescription = "${job.businessName} shopfront photo",
                        cacheKey = "job_${job.id}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onBack,
                            shape = CircleShape,
                            color = Color(0xCCFFFFFF),
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("detail_back_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = strings.backContentDescription,
                                    tint = SlateTextPrimary
                                )
                            }
                        }

                        Surface(
                            onClick = { onToggleSaveJob(job.id) },
                            shape = CircleShape,
                            color = if (isSavedJob) ShiftBlueTint else Color(0xCCFFFFFF),
                            border = BorderStroke(1.dp, if (isSavedJob) ShiftRoyalBlue else SlateBorder),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("detail_save_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isSavedJob) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = strings.saveJobContentDescription,
                                    tint = if (isSavedJob) ShiftRoyalBlue else SlateTextPrimary
                                )
                            }
                        }
                    }

                    // Bottom Overlay Chips: Hire Type + Distance
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isOneDay = job.hireType == "one_day"
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isOneDay) ShiftUrgentRed else ShiftRoyalBlue
                        ) {
                            Text(
                                text = strings.hireTypeBadgeLabel(job.hireType),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xB8000000)
                        ) {
                            Text(
                                text = distanceLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Header & Trust Strip + Salaries Card inside Header
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = localizedTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = SlateTextPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = null,
                                tint = ShiftRoyalBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = job.businessName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            ShopVerifiedBadge()
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ShiftAmberTint
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "Rating",
                                        tint = ShiftAmberStar,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${job.shopRating}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF92400E)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ShiftRedTint
                            ) {
                                Text(
                                    text = "${job.spotsLeft} ${strings.vacanciesLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ShiftUrgentRed,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = OffWhiteBackground,
                                border = BorderStroke(1.dp, SlateBorder)
                            ) {
                                Text(
                                    text = strings.postedRecentlyLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateTextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "${job.locality.ifBlank { job.landmark }} • $distanceLabel ${strings.awaySuffix}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextSecondary
                        )

                        // Prominent Salaries Strip inside Header
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ShiftGreenTint,
                            border = BorderStroke(1.dp, ShiftEmeraldGreen.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("header_salaries_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.salariesSectionTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ShiftEmeraldGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = PureWhiteCard
                                    ) {
                                        Text(
                                            text = localizedPayout,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ShiftEmeraldGreen,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = salaryDisplay,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ShiftEmeraldGreen
                                )
                                if (job.salaryNotes.isNotBlank()) {
                                    Text(
                                        text = job.salaryNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateTextPrimary
                                    )
                                }
                            }
                        }

                        DirectConnectRow(
                            phone = job.employerPhone,
                            whatsappMessage = whatsappInquiry,
                            context = context,
                            callLabel = strings.callButtonLabel,
                            whatsappLabel = strings.whatsappLabel,
                            noContactPrompt = strings.noContactPromptInCard,
                            callTestTag = "detail_header_call_button",
                            whatsappTestTag = "detail_header_whatsapp_button"
                        )
                    }
                }

                // 3 Tabs: Job Details | About Shop | Reviews
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(PureWhiteCard)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        strings.tabJobDetails to "tab_job_details",
                        strings.tabAboutShop to "tab_about_shop",
                        strings.tabReviews to "tab_reviews"
                    ).forEachIndexed { index, (label, tag) ->
                        val active = selectedTab == index
                        Surface(
                            onClick = { selectedTab = index },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) ShiftRoyalBlue else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag(tag)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (active) Color.White else SlateTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Tab Content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            // Job Details Tab
                            if (job.hasVoiceAudio || job.voiceNoteBase64.isNotBlank() || job.voiceNoteTranscript.isNotBlank()) {
                                EmbeddedVoiceNotePlayerCard(
                                    cacheKey = "job_audio_${job.id}",
                                    title = strings.ownerVoiceNoteTitle,
                                    durationSec = job.voiceNoteDurationSec,
                                    transcript = job.voiceNoteTranscript,
                                    hasAudio = job.hasVoiceAudio || job.voiceNoteBase64.isNotBlank(),
                                    onResolveAudioBase64 = { onResolveVoiceAudio(job) }
                                )
                            }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                                border = BorderStroke(1.dp, SlateBorder)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = strings.jobHighlightsSectionTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = SlateTextPrimary
                                    )
                                    Text(
                                        text = job.jobHighlights.ifBlank {
                                            "Assist customers, organize stock, and help with daily shop operations."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SlateTextSecondary,
                                        lineHeight = 21.sp
                                    )

                                    HorizontalDivider(color = SlateBorder)

                                    DetailInfoRow(label = strings.shiftTimingFieldLabel, value = localizedShiftTiming)
                                    DetailInfoRow(label = strings.weeklyOffFieldLabel, value = localizedWeeklyOff)
                                    DetailInfoRow(label = strings.experienceFieldLabel, value = localizedExperience)
                                    DetailInfoRow(label = strings.vacanciesLabel, value = "${job.spotsLeft}")

                                    if (job.skillsRequired.isNotEmpty()) {
                                        HorizontalDivider(color = SlateBorder)
                                        Text(
                                            text = strings.skillsRequiredLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = SlateTextPrimary
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            job.skillsRequired.forEach { skill ->
                                                Surface(
                                                    shape = RoundedCornerShape(100.dp),
                                                    color = ShiftBlueTint
                                                ) {
                                                    Text(
                                                        text = skill,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = ShiftRoyalBlue,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            // About Shop Tab
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                                border = BorderStroke(1.dp, SlateBorder)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = strings.tabAboutShop,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = SlateTextPrimary
                                    )
                                    Text(
                                        text = job.aboutShop.ifBlank {
                                            "${job.businessName} is a verified local shop in ${job.locality.ifBlank { job.landmark }} offering safe and timely payouts."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SlateTextSecondary,
                                        lineHeight = 21.sp
                                    )

                                    HorizontalDivider(color = SlateBorder)

                                    DetailInfoRow(
                                        label = strings.areaLandmarkLabel,
                                        value = "${job.landmark} (${job.locality.ifBlank { "Mirzapur" }})"
                                    )

                                    OutlinedButton(
                                        onClick = {
                                            val (lat, lng) = LocationHelper.resolveCoordinates(
                                                latitude = job.latitude,
                                                longitude = job.longitude,
                                                fallbackAreaOrLandmark = job.locality.ifBlank { job.landmark }
                                            )
                                            val query = Uri.encode("${job.businessName}, ${job.landmark}, Mirzapur")
                                            val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($query)")
                                            try {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
                                            } catch (_: Exception) {
                                                val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
                                                try {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
                                                } catch (_: Exception) {
                                                    Toast.makeText(context, "Maps app not available", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        border = BorderStroke(1.dp, ShiftRoyalBlue),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("get_directions_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Directions,
                                            contentDescription = null,
                                            tint = ShiftRoyalBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = strings.getDirectionsButton,
                                            color = ShiftRoyalBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    DirectConnectRow(
                                        phone = job.employerPhone,
                                        whatsappMessage = whatsappInquiry,
                                        context = context,
                                        callLabel = strings.callButtonLabel,
                                        whatsappLabel = strings.whatsappLabel,
                                        noContactPrompt = strings.noContactPromptInCard,
                                        callTestTag = "detail_about_call_button",
                                        whatsappTestTag = "detail_about_whatsapp_button"
                                    )
                                }
                            }
                        }

                        else -> {
                            // Reviews Tab
                            ShopReviewsSection(
                                job = job,
                                reviewsState = reviewsState,
                                isBusy = isBusy,
                                onSubmitReview = onSubmitReview
                            )
                        }
                    }
                }

                // Similar Roles Nearby (LazyRow)
                if (similarJobs.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.similarRolesNearbyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SlateTextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(items = similarJobs, key = { it.id }) { simJob ->
                                SimilarRoleCard(
                                    job = simJob,
                                    onClick = { onOpenSimilarJob(simJob) }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ShopReviewsSection(
    job: JobPosting,
    reviewsState: UiState<List<ShopReview>>,
    isBusy: Boolean,
    onSubmitReview: (employerId: String, businessName: String, rating: Int, comment: String, roleWorked: String, onDone: () -> Unit) -> Unit
) {
    val strings = LocalStrings.current
    var selectedRating by remember(job.employerId) { mutableIntStateOf(5) }
    var commentText by remember(job.employerId) { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Inline Review Composer
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.writeReviewTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SlateTextPrimary
                )
                Text(
                    text = strings.yourRatingLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateTextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..5).forEach { star ->
                        IconButton(
                            onClick = { selectedRating = star },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("review_star_$star")
                        ) {
                            Icon(
                                imageVector = if (star <= selectedRating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "$star star",
                                tint = if (star <= selectedRating) ShiftAmberStar else SlateTextSecondary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = commentText,
                    onValueChange = { if (it.length <= 300) commentText = it },
                    placeholder = { Text(strings.reviewCommentHint) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_comment_input")
                )

                Button(
                    onClick = {
                        onSubmitReview(
                            job.employerId,
                            job.businessName,
                            selectedRating,
                            commentText.trim(),
                            job.title
                        ) {
                            commentText = ""
                        }
                    },
                    enabled = !isBusy && commentText.trim().length >= 2,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ShiftRoyalBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("submit_review_button")
                ) {
                    Text(
                        text = strings.submitReviewButton,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Reviews List
        when (reviewsState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ShiftRoyalBlue)
                }
            }
            is UiState.Error -> {
                EmptyStateCard(
                    title = strings.noReviewsYetTitle,
                    subtitle = reviewsState.message
                )
            }
            is UiState.Success -> {
                val reviews = reviewsState.data
                if (reviews.isEmpty()) {
                    EmptyStateCard(
                        title = strings.noReviewsYetTitle,
                        subtitle = strings.noReviewsYetSubtitle
                    )
                } else {
                    reviews.forEach { review ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                            border = BorderStroke(1.dp, SlateBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = review.workerName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SlateTextPrimary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = ShiftAmberTint
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = ShiftAmberStar,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "${review.rating}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF92400E)
                                            )
                                        }
                                    }
                                }
                                if (review.roleWorked.isNotBlank()) {
                                    Text(
                                        text = review.roleWorked,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ShiftRoyalBlue
                                    )
                                }
                                Text(
                                    text = review.comment,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateTextSecondary,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimilarRoleCard(
    job: JobPosting,
    onClick: () -> Unit
) {
    val strings = LocalStrings.current
    val currentLanguage = LocalAppLanguage.current
    val roleLabel = remember(job.title, currentLanguage) {
        TurantChoices.displayForCanonical(TurantChoices.roles(currentLanguage), job.title)
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier
            .width(236.dp)
            .clickable(onClick = onClick)
    ) {
        Column {
            ShopPhotoImage(
                base64 = job.shopPhotoBase64,
                contentDescription = job.businessName,
                cacheKey = "job_${job.id}",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
            )
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = roleLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SlateTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${job.businessName} • ${job.locality.ifBlank { job.landmark }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                RupeePayPill(
                    payAmount = job.payAmount,
                    payUnit = job.payUnit,
                    hireType = job.hireType
                )
            }
        }
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SlateTextSecondary,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = SlateTextPrimary,
            modifier = Modifier.weight(0.55f)
        )
    }
}
