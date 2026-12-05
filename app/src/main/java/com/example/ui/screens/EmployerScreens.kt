package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.text.style.TextOverflow
import com.example.R
import com.example.localization.LocalStrings
import com.example.model.EmployerProfile
import com.example.model.JobApplication
import com.example.model.JobPosting
import com.example.model.NearbyWorkerListing
import com.example.model.SortedApplicantItem
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.DirectConnectRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IdVerifiedBadge
import com.example.ui.components.RupeePayPill
import com.example.ui.components.ShopPhotoImage
import com.example.ui.components.ShopVerifiedBadge
import com.example.ui.components.formatInr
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
import com.example.util.ImageCompressor
import com.example.util.RewardedAdController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostWorkScreen(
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
        landmark: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var shopPhotoBase64 by remember(employerProfile?.shopPhotoBase64) {
        mutableStateOf(employerProfile?.shopPhotoBase64.orEmpty())
    }
    var businessName by remember(employerProfile?.businessName) {
        mutableStateOf(employerProfile?.businessName ?: "Shree Ganesh Kirana")
    }
    var businessType by remember(employerProfile?.businessType) {
        mutableStateOf(employerProfile?.businessType ?: "Kirana Store")
    }
    var landmark by remember(employerProfile?.landmark, user?.area) {
        mutableStateOf(employerProfile?.landmark?.ifBlank { user?.area } ?: user?.area ?: "Wellesley Ganj")
    }

    val hireTypes = listOf(
        "one_day" to "1-Day Shift",
        "fixed_month" to "Specific Month",
        "full_time" to "Full-Time"
    )
    var selectedHireType by remember { mutableStateOf("one_day") }
    var durationMonths by remember { mutableStateOf(1) }

    val quickRoles = listOf("Shop Helper", "Packing", "Delivery", "Telecaller", "Counter Staff")
    var roleTitle by remember { mutableStateOf("Shop Helper") }

    var payText by remember { mutableStateOf("550") }
    var dateText by remember { mutableStateOf("Tomorrow") }

    val timingOptions = listOf("Morning (8 AM–2 PM)", "Full Day (9 AM–7 PM)", "Evening (3 PM–10 PM)")
    var selectedTiming by remember { mutableStateOf("Full Day (9 AM–7 PM)") }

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

    val hasValidPhoto = shopPhotoBase64.isNotBlank()
    val payUnit = if (selectedHireType == "one_day") "per_day" else "per_month"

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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mandatory Shop Photo Card (* Required)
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
                            text = "Upload Shopfront / Workplace Photo *",
                            style = MaterialTheme.typography.titleMedium,
                            color = SlateTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (hasValidPhoto) {
                            ShopVerifiedBadge()
                        } else {
                            Surface(shape = RoundedCornerShape(6.dp), color = ShiftRedTint) {
                                Text(
                                    text = "* Required",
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
                            contentDescription = "Uploaded shop photo preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(155.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ShiftRedTint.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddAPhoto,
                                    contentDescription = "Add shop photo",
                                    tint = ShiftUrgentRed,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "Workers trust shops with real storefront photos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ShiftUrgentRed,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Camera & Photo Picker buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                try {
                                    cameraLauncher.launch(null)
                                } catch (_: Exception) {
                                    // Fallback to picker if camera intent unavailable
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("camera_photo_button")
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Camera")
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
                                .height(48.dp)
                                .testTag("gallery_photo_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gallery")
                        }
                    }

                    Text(
                        text = "Or tap a verified sample shop photo:",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateTextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DemoPhotoChip(
                            label = "Kirana Store",
                            modifier = Modifier.weight(1f),
                            testTag = "demo_photo_kirana"
                        ) {
                            scope.launch {
                                shopPhotoBase64 = withContext(Dispatchers.IO) {
                                    ImageCompressor.compressDrawableToBase64(context, R.drawable.img_shop_kirana)
                                }
                                businessType = "Kirana Store"
                            }
                        }
                        DemoPhotoChip(
                            label = "Garment Shop",
                            modifier = Modifier.weight(1f),
                            testTag = "demo_photo_garments"
                        ) {
                            scope.launch {
                                shopPhotoBase64 = withContext(Dispatchers.IO) {
                                    ImageCompressor.compressDrawableToBase64(context, R.drawable.img_shop_garments)
                                }
                                businessType = "Bangle & Garment Shop"
                            }
                        }
                        DemoPhotoChip(
                            label = "Warehouse",
                            modifier = Modifier.weight(1f),
                            testTag = "demo_photo_warehouse"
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

            // Job Details Form Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Shift Type & Role",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        hireTypes.forEachIndexed { index, (key, label) ->
                            SegmentedButton(
                                selected = selectedHireType == key,
                                onClick = {
                                    selectedHireType = key
                                    payText = if (key == "one_day") "550" else "12500"
                                    dateText = when (key) {
                                        "one_day" -> "Tomorrow"
                                        "fixed_month" -> "$durationMonths-Month Contract"
                                        else -> "Immediate Joining"
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = hireTypes.size),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = ShiftRoyalBlue,
                                    activeContentColor = Color.White
                                )
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    if (selectedHireType == "fixed_month") {
                        Text(
                            text = "Contract Duration",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 2, 3).forEach { months ->
                                FilterChip(
                                    selected = durationMonths == months,
                                    onClick = {
                                        durationMonths = months
                                        dateText = "$months-Month Contract"
                                    },
                                    label = { Text("$months Month${if (months > 1) "s" else ""}") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ShiftRoyalBlue,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    Text(
                        text = "Quick-Tap Role",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickRoles.forEach { role ->
                            FilterChip(
                                selected = roleTitle == role,
                                onClick = { roleTitle = role },
                                label = { Text(role) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ShiftEmeraldGreen,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = roleTitle,
                        onValueChange = { roleTitle = it },
                        label = { Text("Job Role Title *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it },
                        label = { Text("Shop / Business Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = payText,
                            onValueChange = { payText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Pay (₹) *") },
                            prefix = { Text("₹ ", fontWeight = FontWeight.Bold, color = ShiftEmeraldGreen) },
                            suffix = { Text(if (payUnit == "per_day") "/ day" else "/ month") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("pay_amount_input")
                        )

                        OutlinedTextField(
                            value = dateText,
                            onValueChange = { dateText = it },
                            label = { Text("Start Date") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = "Shift Timing",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        timingOptions.forEach { timing ->
                            FilterChip(
                                selected = selectedTiming == timing,
                                onClick = { selectedTiming = timing },
                                label = { Text(timing, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ShiftRoyalBlue,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = landmark,
                        onValueChange = { landmark = it },
                        label = { Text("Shop Landmark / Market *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (!hasValidPhoto) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ShiftRedTint
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Required warning",
                            tint = ShiftUrgentRed
                        )
                        Text(
                            text = "Shop photo is mandatory — upload a real photo of your shop to post",
                            style = MaterialTheme.typography.bodySmall,
                            color = ShiftUrgentRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val amount = payText.toIntOrNull() ?: if (payUnit == "per_day") 550 else 12500
                    onPostWork(
                        user?.phone.orEmpty(),
                        businessName,
                        businessType,
                        shopPhotoBase64,
                        roleTitle,
                        selectedHireType,
                        if (selectedHireType == "fixed_month") durationMonths else null,
                        amount,
                        payUnit,
                        dateText,
                        selectedTiming,
                        landmark
                    )
                },
                enabled = hasValidPhoto && !isBusy && roleTitle.trim().length >= 2 && businessName.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ShiftRoyalBlue,
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFFCBD5E1),
                    disabledContentColor = SlateTextSecondary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("post_work_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(
                        text = "Post Work for Free",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(92.dp))
        }
    }
}

@Composable
private fun DemoPhotoChip(
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
        border = BorderStroke(1.dp, ShiftRoyalBlue.copy(alpha = 0.4f)),
        modifier = modifier
            .height(44.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ShiftRoyalBlue,
            maxLines = 1
        )
    }
}

@Composable
fun ApplicantsBookingsScreen(
    employerArea: String,
    employerJobsState: UiState<List<JobPosting>>,
    sortedApplicantsState: UiState<List<SortedApplicantItem>>,
    nearbyWorkersState: UiState<List<NearbyWorkerListing>>,
    onOpenLocationPicker: () -> Unit,
    onUnlockContact: (applicationId: String, workerName: String, usedFallback: Boolean) -> Unit,
    onMarkCompleted: (applicationId: String) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val activity = context as? Activity
    var pendingUnlockApp by remember { mutableStateOf<JobApplication?>(null) }
    var isAdLoading by remember { mutableStateOf(false) }
    val safeArea = employerArea.ifBlank { "Wellesley Ganj" }

    pendingUnlockApp?.let { app ->
        AlertDialog(
            onDismissRequest = { if (!isAdLoading) pendingUnlockApp = null },
            title = {
                Text(
                    text = "Unlock Direct Contact (Free)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Watch 1 short video ad to unlock direct Call & WhatsApp with ${app.workerName} forever.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetApp = app
                        pendingUnlockApp = null
                        if (activity != null) {
                            RewardedAdController.loadAndShowRewardedAd(
                                activity = activity,
                                onLoadingChanged = { isAdLoading = it },
                                onRewardUnlocked = { usedFallback ->
                                    onUnlockContact(targetApp.id, targetApp.workerName, usedFallback)
                                }
                            )
                        } else {
                            onUnlockContact(targetApp.id, targetApp.workerName, true)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShiftUrgentRed)
                ) {
                    Text("Watch Ad & Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUnlockApp = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhiteBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        val employerJobs = (employerJobsState as? UiState.Success)?.data.orEmpty()
        val openJobsCount = employerJobs.size
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            item(key = "employer_location_bar", contentType = "location_bar") {
                Surface(
                    onClick = onOpenLocationPicker,
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhiteCard,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("employer_location_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Shop location",
                                tint = ShiftRoyalBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "${strings.cityMirzapurPrefix} $safeArea",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SlateTextPrimary
                                )
                                Text(
                                    text = strings.staffSortedNearestSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateTextSecondary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ShiftBlueTint
                        ) {
                            Text(
                                text = strings.changeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = ShiftRoyalBlue,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            item(key = "guarantee_card", contentType = "guarantee_card") {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ShiftBlueTint),
                    border = BorderStroke(1.dp, ShiftRoyalBlue.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "Guarantee",
                            tint = ShiftRoyalBlue,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = strings.backupGuaranteeTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = ShiftRoyalBlue,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.backupGuaranteeDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateTextSecondary
                            )
                        }
                    }
                }
            }

            if (employerJobs.isNotEmpty()) {
                item(key = "employer_live_jobs_header", contentType = "section_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.yourLivePostedJobs} (${employerJobs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = SlateTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(shape = RoundedCornerShape(8.dp), color = ShiftGreenTint) {
                            Text(
                                text = strings.liveInFeedBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = ShiftEmeraldGreen,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                items(
                    items = employerJobs,
                    key = { "emp_live_job_${it.id}" },
                    contentType = { "emp_live_job_card" }
                ) { job ->
                    EmployerLiveJobCard(job = job)
                }
            }

            item(key = "applicants_header", contentType = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.applicantsHeaderPrefix} ($openJobsCount)",
                        style = MaterialTheme.typography.titleLarge,
                        color = SlateTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(shape = RoundedCornerShape(8.dp), color = ShiftBlueTint) {
                        Text(
                            text = strings.nearestFirstBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = ShiftRoyalBlue,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (isAdLoading) {
                item(key = "ad_loading", contentType = "ad_loading") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Loading short rewarded video...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            when (sortedApplicantsState) {
                is UiState.Loading -> {
                    item(key = "apps_loading", contentType = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ShiftRoyalBlue)
                        }
                    }
                }
                is UiState.Error -> {
                    item(key = "apps_error", contentType = "error") {
                        EmptyStateCard(
                            title = strings.noApplicantsTitle,
                            subtitle = sortedApplicantsState.message
                        )
                    }
                }
                is UiState.Success -> {
                    if (sortedApplicantsState.data.isEmpty()) {
                        item(key = "apps_empty", contentType = "empty") {
                            EmptyStateCard(
                                title = strings.noApplicantsTitle,
                                subtitle = strings.noApplicantsSubtitle
                            )
                        }
                    } else {
                        items(
                            items = sortedApplicantsState.data,
                            key = { "app_${it.application.id}" },
                            contentType = { "applicant_card" }
                        ) { item ->
                            ApplicantCard(
                                app = item.application,
                                distanceLabel = item.distanceLabel,
                                onUnlockClick = { pendingUnlockApp = item.application },
                                onMarkCompleted = { onMarkCompleted(item.application.id) }
                            )
                        }
                    }
                }
            }

            item(key = "nearby_staff_header", contentType = "section_header") {
                val staffCount = (nearbyWorkersState as? UiState.Success)?.data?.size ?: 0
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonSearch,
                                contentDescription = null,
                                tint = ShiftEmeraldGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "${strings.nearbyAvailableStaffPrefix} ($staffCount)",
                                style = MaterialTheme.typography.titleLarge,
                                color = SlateTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "${strings.workersActiveTodayPrefix} $safeArea",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTextSecondary
                    )
                }
            }

            when (nearbyWorkersState) {
                is UiState.Loading -> {
                    item(key = "workers_loading", contentType = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ShiftEmeraldGreen)
                        }
                    }
                }
                is UiState.Error -> {
                    item(key = "workers_error", contentType = "error") {
                        EmptyStateCard(
                            title = strings.noWorkersNearbyTitle,
                            subtitle = nearbyWorkersState.message
                        )
                    }
                }
                is UiState.Success -> {
                    if (nearbyWorkersState.data.isEmpty()) {
                        item(key = "workers_empty", contentType = "empty") {
                            EmptyStateCard(
                                title = strings.noWorkersNearbyTitle,
                                subtitle = strings.noWorkersNearbySubtitle
                            )
                        }
                    } else {
                        items(
                            items = nearbyWorkersState.data,
                            key = { "nearby_worker_${it.worker.uid}" },
                            contentType = { "nearby_worker_card" }
                        ) { workerItem ->
                            NearbyWorkerCard(item = workerItem)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmployerLiveJobCard(job: JobPosting) {
    val photoKey = remember(job.id, job.shopPhotoBase64.length, job.shopPhotoBase64.hashCode()) {
        ImageCompressor.jobPhotoCacheKey(job.id, job.shopPhotoBase64)
    }
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("employer_live_job_${job.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ShopPhotoImage(
                base64 = job.shopPhotoBase64,
                contentDescription = "Shop photo for ${job.businessName}",
                cacheKey = photoKey,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = job.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SlateTextPrimary,
                    maxLines = 1
                )
                Text(
                    text = "${job.businessName} • ${job.locality.ifBlank { job.landmark }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateTextSecondary,
                    maxLines = 1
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NearbyWorkerCard(item: NearbyWorkerListing) {
    val worker = item.worker
    val displayTitle = worker.displayName.ifBlank { "Local Staff" }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("nearby_worker_card_${worker.uid}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = ShiftRoyalBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${worker.locality.ifBlank { "Mirzapur" }} • ${item.distanceLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ShiftRoyalBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(shape = RoundedCornerShape(8.dp), color = ShiftBlueTint) {
                    Text(
                        text = item.distanceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = ShiftRoyalBlue,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (worker.idVerified) {
                    IdVerifiedBadge()
                }
                Surface(shape = RoundedCornerShape(8.dp), color = ShiftAmberTint) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Rating",
                            tint = ShiftAmberStar,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${worker.reliabilityScore}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF92400E)
                        )
                    }
                }
            }

            if (worker.skills.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    worker.skills.forEach { skill ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF1F5F9)
                        ) {
                            Text(
                                text = skill,
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateTextPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ShiftGreenTint
            ) {
                Text(
                    text = "Expected: ${formatInr(worker.expectedDailyPay)} / day • ${formatInr(worker.expectedMonthlyPay)} / month",
                    style = MaterialTheme.typography.labelMedium,
                    color = ShiftEmeraldGreen,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ApplicantCard(
    app: JobApplication,
    distanceLabel: String,
    onUnlockClick: () -> Unit,
    onMarkCompleted: () -> Unit
) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.workerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Applied for ${app.jobTitle} • ${app.workerLocality.ifBlank { app.landmark }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTextSecondary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(8.dp), color = ShiftBlueTint) {
                        Text(
                            text = distanceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = ShiftRoyalBlue,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = ShiftAmberTint) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Rating",
                                tint = ShiftAmberStar,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${app.workerRating}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF92400E)
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (app.workerVerified) {
                    IdVerifiedBadge()
                }
                if (app.status == "confirmed_morning") {
                    Surface(shape = RoundedCornerShape(6.dp), color = ShiftGreenTint) {
                        Text(
                            text = "Confirmed Coming Today ✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = ShiftEmeraldGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else if (app.status == "completed") {
                    Surface(shape = RoundedCornerShape(6.dp), color = ShiftBlueTint) {
                        Text(
                            text = "Shift Completed ✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = ShiftRoyalBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (app.workerSkills.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    app.workerSkills.forEach { skill ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF1F5F9)
                        ) {
                            Text(
                                text = skill,
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateTextPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            RupeePayPill(
                payAmount = app.payAmount,
                payUnit = app.payUnit,
                hireType = app.hireType
            )

            if (!app.contactUnlocked) {
                val strings = LocalStrings.current
                Button(
                    onClick = onUnlockClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ShiftUrgentRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                        .testTag("watch_ad_unlock_${app.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = "Watch ad",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.watchAdUnlockButton,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                val strings = LocalStrings.current
                DirectConnectRow(
                    phone = app.workerPhone,
                    whatsappMessage = "Namaste ${app.workerName}! Your TurantStaff application for ${app.jobTitle} at ${app.businessName} (${app.date}, ${app.shiftTiming}) is accepted. Landmark: ${app.landmark}.",
                    context = context
                )

                if (app.status != "completed") {
                    OutlinedButton(
                        onClick = onMarkCompleted,
                        border = BorderStroke(1.dp, ShiftRoyalBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("mark_completed_${app.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = strings.markShiftCompletedButton,
                            tint = ShiftRoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.markShiftCompletedButton,
                            color = ShiftRoyalBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MyShopScreen(
    user: UserProfile?,
    employerProfile: EmployerProfile?,
    postedJobsCount: Int,
    applicantsCount: Int,
    isBusy: Boolean,
    onSaveShopProfile: (
        ownerName: String,
        area: String,
        phone: String,
        businessName: String,
        businessType: String,
        landmark: String,
        shopPhotoBase64: String
    ) -> Unit,
    onSwitchToWorker: () -> Unit,
    onLogout: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var ownerName by remember(user?.name) { mutableStateOf(user?.name.orEmpty()) }
    var area by remember(user?.area) { mutableStateOf(user?.area ?: "Wellesley Ganj") }
    var phone by remember(user?.phone) { mutableStateOf(user?.phone.orEmpty()) }
    var businessName by remember(employerProfile?.businessName) {
        mutableStateOf(employerProfile?.businessName ?: "Shree Ganesh Kirana")
    }
    var businessType by remember(employerProfile?.businessType) {
        mutableStateOf(employerProfile?.businessType ?: "Kirana Store")
    }
    var landmark by remember(employerProfile?.landmark) {
        mutableStateOf(employerProfile?.landmark ?: "Wellesley Ganj")
    }
    var shopPhotoBase64 by remember(employerProfile?.shopPhotoBase64) {
        mutableStateOf(employerProfile?.shopPhotoBase64.orEmpty())
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    ImageCompressor.compressUriToBase64(context, uri)
                }
                if (!encoded.isNullOrBlank()) shopPhotoBase64 = encoded
            }
        }
    }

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
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhiteCard,
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(strings.activeJobsLabel, style = MaterialTheme.typography.bodySmall, color = SlateTextSecondary)
                        Text(
                            "$postedJobsCount",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ShiftRoyalBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhiteCard,
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(strings.applicantsHeaderPrefix, style = MaterialTheme.typography.bodySmall, color = SlateTextSecondary)
                        Text(
                            "$applicantsCount",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ShiftEmeraldGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Shop Details Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.myShopProfileTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        if (shopPhotoBase64.isNotBlank()) ShopVerifiedBadge()
                    }

                    ShopPhotoImage(
                        base64 = shopPhotoBase64,
                        contentDescription = "Shopfront photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.updateShopPhotoButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it },
                        label = { Text(strings.shopNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = businessType,
                        onValueChange = { businessType = it },
                        label = { Text("Business Type (Kirana, Garments...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = landmark,
                        onValueChange = { landmark = it },
                        label = { Text(strings.landmarkLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = { Text(strings.fullNameRequired) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(strings.mobileInputLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            scope.launch {
                                val photo = shopPhotoBase64.ifBlank {
                                    withContext(Dispatchers.IO) {
                                        ImageCompressor.compressDrawableToBase64(context, R.drawable.img_shop_kirana)
                                    }
                                }
                                shopPhotoBase64 = photo
                                onSaveShopProfile(
                                    ownerName.ifBlank { "Shop Owner" },
                                    area.ifBlank { "Wellesley Ganj" },
                                    phone,
                                    businessName.ifBlank { "Local Shop" },
                                    businessType.ifBlank { "Retail Shop" },
                                    landmark.ifBlank { "Wellesley Ganj" },
                                    photo
                                )
                            }
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = ShiftRoyalBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(strings.saveShopDetailsButton, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            OutlinedButton(
                onClick = onSwitchToWorker,
                border = BorderStroke(1.5.dp, ShiftEmeraldGreen),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("switch_to_worker_button")
            ) {
                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = ShiftEmeraldGreen)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.switchToWorkerButton,
                    color = ShiftEmeraldGreen,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onLogout,
                border = BorderStroke(1.dp, ShiftUrgentRed),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("employer_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = ShiftUrgentRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.logoutLabel, color = ShiftUrgentRed)
            }
        }
    }
}
