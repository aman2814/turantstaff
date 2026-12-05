package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.defaultMinSize
import com.example.R
import com.example.localization.LocalStrings
import com.example.ui.components.LanguagePillButton
import com.example.ui.components.TurantStaffWordmark
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.ShiftBlueTint
import com.example.ui.theme.ShiftEmeraldGreen
import com.example.ui.theme.ShiftGreenTint
import com.example.ui.theme.ShiftRedTint
import com.example.ui.theme.ShiftRoyalBlue
import com.example.ui.theme.ShiftUrgentRed
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

fun hasSavedMobileNumber(phone: String?): Boolean {
    val trimmed = phone.orEmpty().trim()
    if (trimmed.isBlank() || trimmed == "+919800000000") return false
    return trimmed.filter { it.isDigit() }.length >= 10
}

@Composable
fun MobileNumberOnboardingScreen(
    isBusy: Boolean,
    onSaveMobile: (String) -> Unit,
    onLogout: () -> Unit,
    onOpenLanguageSwitcher: (() -> Unit)? = null
) {
    val strings = LocalStrings.current
    var digits by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhiteCard)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        if (onOpenLanguageSwitcher != null) {
            LanguagePillButton(
                onClick = onOpenLanguageSwitcher,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            )
        }
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TurantStaffWordmark(fontSize = 30.sp)

            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(ShiftBlueTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = "Mobile and WhatsApp",
                    tint = ShiftRoyalBlue,
                    modifier = Modifier.size(30.dp)
                )
            }

            Text(
                text = strings.mobileOnboardingTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = SlateTextPrimary,
                textAlign = TextAlign.Center
            )

            Text(
                text = strings.mobileOnboardingSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateTextSecondary,
                textAlign = TextAlign.Center
            )

            OutlinedTextField(
                value = digits,
                onValueChange = { input ->
                    digits = input.filter { it.isDigit() }.take(10)
                    errorText = null
                },
                label = { Text(strings.mobileInputLabel) },
                placeholder = { Text("9876543210") },
                prefix = {
                    Text(
                        text = "+91 ",
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary
                    )
                },
                supportingText = {
                    Text(
                        text = "${digits.length}/10 ${strings.digitsSuffix}",
                        color = if (digits.length == 10) ShiftEmeraldGreen else SlateTextSecondary
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_mobile_input")
            )

            if (!errorText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ShiftRedTint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ShiftUrgentRed,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Button(
                onClick = {
                    if (digits.length != 10) {
                        errorText = strings.mobileOnboardingTitle
                    } else {
                        onSaveMobile("+91$digits")
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ShiftRoyalBlue,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("save_mobile_number_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = strings.saveAndContinue,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            TextButton(
                onClick = onLogout,
                enabled = !isBusy,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("mobile_onboarding_logout_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = SlateTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.useDifferentAccount,
                    color = SlateTextSecondary
                )
            }
        }
    }
}

@Composable
fun RoleSelectionScreen(
    isBusy: Boolean,
    initialPhone: String = "",
    onCreateProfile: (name: String, phone: String, role: String, area: String) -> Unit,
    onOpenLanguageSwitcher: (() -> Unit)? = null
) {
    val strings = LocalStrings.current
    val authUser = Firebase.auth.currentUser
    var name by remember { mutableStateOf(authUser?.displayName.orEmpty()) }
    var area by remember { mutableStateOf("Wellesley Ganj") }
    val phone = remember(initialPhone, authUser?.phoneNumber) {
        initialPhone.ifBlank { authUser?.phoneNumber.orEmpty() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhiteCard)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TurantStaffWordmark(fontSize = 28.sp)
                if (onOpenLanguageSwitcher != null) {
                    LanguagePillButton(onClick = onOpenLanguageSwitcher)
                }
            }
            Text(
                text = strings.welcomeToTurantStaff,
                style = MaterialTheme.typography.headlineMedium,
                color = ShiftRoyalBlue,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = strings.roleIntroSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateTextSecondary
            )

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.fullNameRequired) },
                        placeholder = { Text("e.g. Ramesh Gupta") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_name_input")
                    )
                    OutlinedTextField(
                        value = area,
                        onValueChange = { area = it },
                        label = { Text(strings.neighborhoodArea) },
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_area_input")
                    )
                }
            }

            Text(
                text = strings.chooseYourMode,
                style = MaterialTheme.typography.titleLarge,
                color = SlateTextPrimary
            )

            if (isBusy) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ShiftRoyalBlue)
                }
            } else {
                RoleOptionCard(
                    title = strings.hireStaffTitle,
                    subtitle = strings.hireStaffSubtitle,
                    badge = strings.hireStaffBadge,
                    imageRes = R.drawable.img_shop_kirana,
                    icon = Icons.Default.Storefront,
                    accentColor = ShiftRoyalBlue,
                    badgeBg = ShiftBlueTint,
                    testTag = "choose_hire_staff_card",
                    onClick = {
                        onCreateProfile(
                            name.ifBlank { "Shop Owner" },
                            phone,
                            "employer",
                            area.ifBlank { "Wellesley Ganj" }
                        )
                    }
                )

                RoleOptionCard(
                    title = strings.findWorkTitle,
                    subtitle = strings.findWorkSubtitle,
                    badge = strings.findWorkBadge,
                    imageRes = R.drawable.img_shop_warehouse,
                    icon = Icons.Default.Work,
                    accentColor = ShiftEmeraldGreen,
                    badgeBg = ShiftGreenTint,
                    testTag = "choose_find_work_card",
                    onClick = {
                        onCreateProfile(
                            name.ifBlank { "TurantStaff Worker" },
                            phone,
                            "worker",
                            area.ifBlank { "Wellesley Ganj" }
                        )
                    }
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun RoleOptionCard(
    title: String,
    subtitle: String,
    badge: String,
    imageRes: Int,
    icon: ImageVector,
    accentColor: Color,
    badgeBg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = badgeBg,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTextSecondary
                    )
                }
            }
        }
    }
}
