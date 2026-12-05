package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.findActivity
import com.example.data.onGoogleSignInClicked
import com.example.data.registerWithEmail
import com.example.data.sendIndianPhoneOtp
import com.example.data.signInWithEmail
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.verifyIndianPhoneOtp
import com.example.localization.LocalStrings
import com.example.ui.components.GoogleGIcon
import com.example.ui.components.LanguagePillButton
import com.example.ui.components.TurantMascotCharacter
import com.example.ui.components.TurantStaffWordmark
import com.example.ui.theme.OffWhiteBackground
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.ShiftBlueTint
import com.example.ui.theme.ShiftEmeraldGreen
import com.example.ui.theme.ShiftRedTint
import com.example.ui.theme.ShiftRoyalBlue
import com.example.ui.theme.ShiftUrgentRed
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.TurantCrimson
import com.example.ui.theme.TurantHeroIceBlue
import com.example.ui.theme.TurantInkBlack
import com.example.ui.theme.TurantPeriwinkleBlob
import com.example.ui.theme.TurantSoftBlueBtn
import com.example.ui.theme.TurantSoftFieldTint
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TurantMascotSplash(
    onDismiss: () -> Unit
) {
    var entered by remember { mutableStateOf(false) }
    var exiting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        entered = true
        delay(850L)
        exiting = true
        delay(220L)
        onDismiss()
    }

    val scale by animateFloatAsState(
        targetValue = when {
            exiting -> 1.06f
            entered -> 1f
            else -> 0.84f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "SplashScale"
    )
    val alpha by animateFloatAsState(
        targetValue = when {
            exiting -> 0f
            entered -> 1f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 220),
        label = "SplashAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(TurantHeroIceBlue, PureWhiteCard)
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("turant_splash_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .padding(24.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
        ) {
            TurantMascotCharacter(
                modifier = Modifier.size(144.dp),
                lookAtSearch = false,
                animate = true
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhiteCard,
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TurantStaffWordmark(fontSize = 34.sp)
                }
            }
            val strings = LocalStrings.current
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = ShiftBlueTint
            ) {
                Text(
                    text = strings.tagline,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ShiftRoyalBlue,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onOpenLanguageSwitcher: (() -> Unit)? = null
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val activity = remember(context) {
        (context as? Activity) ?: context.findActivity()
    }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showEmailForm by remember { mutableStateOf(false) }
    var isEmailSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var showPhoneTestMode by remember { mutableStateOf(false) }
    var phoneDigits by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendingToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendCooldownSec by remember { mutableIntStateOf(0) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(resendCooldownSec) {
        if (resendCooldownSec > 0) {
            delay(1000L)
            resendCooldownSec -= 1
        }
    }

    fun triggerEmailAuth() {
        isLoading = true
        errorMessage = null
        infoMessage = null
        scope.launch {
            val result = if (isEmailSignUp) {
                registerWithEmail(email = email, password = password)
            } else {
                signInWithEmail(email = email, password = password)
            }
            isLoading = false
            result.onSuccess { onAuthSuccess() }
                .onFailure { errorMessage = it.message ?: "Email authentication failed." }
        }
    }

    fun triggerSendOtp(isResend: Boolean) {
        if (phoneDigits.length != 10) {
            errorMessage = "Please enter a valid 10-digit Indian test mobile number."
            return
        }
        if (activity == null) {
            errorMessage = "Unable to access Activity for OTP verification."
            return
        }
        isLoading = true
        errorMessage = null
        infoMessage = null
        sendIndianPhoneOtp(
            activity = activity,
            tenDigitPhone = phoneDigits,
            forceResendingToken = if (isResend) resendingToken else null,
            onCodeSent = { verId, token ->
                isLoading = false
                verificationId = verId
                resendingToken = token
                resendCooldownSec = 30
                infoMessage = if (isResend) {
                    "Test OTP resent to +91 $phoneDigits"
                } else {
                    "Test OTP sent to +91 $phoneDigits (Use 123456)"
                }
            },
            onAutoVerified = {
                isLoading = false
                errorMessage = null
                onAuthSuccess()
            },
            onError = { msg ->
                isLoading = false
                errorMessage = msg
            }
        )
    }

    fun triggerVerifyOtp() {
        val vId = verificationId
        if (phoneDigits.length != 10) {
            errorMessage = "Enter your 10-digit test mobile number first."
            return
        }
        if (vId.isNullOrBlank()) {
            triggerSendOtp(isResend = false)
            return
        }
        if (otpCode.length != 6) {
            errorMessage = "Enter the 6-digit test OTP (123456)."
            return
        }
        isLoading = true
        errorMessage = null
        scope.launch {
            val result = verifyIndianPhoneOtp(vId, otpCode)
            isLoading = false
            result.onSuccess { onAuthSuccess() }
                .onFailure {
                    errorMessage = it.message ?: "Invalid OTP. Please try again."
                }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TurantCrimson)
            .imePadding()
    ) {
        // Upper Crimson Section with Centered White Brand Card + Compact Language Switcher
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            if (onOpenLanguageSwitcher != null) {
                LanguagePillButton(
                    onClick = onOpenLanguageSwitcher,
                    modifier = Modifier.align(Alignment.TopEnd)
                )
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhiteCard,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = if (onOpenLanguageSwitcher != null) 28.dp else 0.dp)
                    .widthIn(max = 320.dp)
                    .fillMaxWidth(0.86f)
                    .height(104.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TurantStaffWordmark(fontSize = 31.sp)
                }
            }
        }

        // Pure White Curved Lower Form Sheet
        Surface(
            color = PureWhiteCard,
            shape = RoundedCornerShape(topEnd = 74.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 26.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Bold "Log in" heading over periwinkle-blue organic highlight blob
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .height(60.dp)
                        ) {
                            val w = size.width
                            val h = size.height
                            val blob = Path().apply {
                                moveTo(w * 0.14f, h * 0.28f)
                                cubicTo(
                                    w * 0.28f, -h * 0.08f,
                                    w * 0.56f, h * 0.08f,
                                    w * 0.78f, h * 0.16f
                                )
                                cubicTo(
                                    w * 1.04f, h * 0.22f,
                                    w * 1.02f, h * 0.78f,
                                    w * 0.78f, h * 0.88f
                                )
                                cubicTo(
                                    w * 0.54f, h * 1.02f,
                                    w * 0.22f, h * 0.96f,
                                    w * 0.06f, h * 0.78f
                                )
                                cubicTo(
                                    -w * 0.04f, h * 0.62f,
                                    w * 0.02f, h * 0.42f,
                                    w * 0.14f, h * 0.28f
                                )
                                close()
                            }
                            drawPath(blob, color = TurantPeriwinkleBlob)
                        }
                        Text(
                            text = strings.loginTitle,
                            fontSize = 30.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Black,
                            color = TurantInkBlack
                        )
                    }

                    Text(
                        text = strings.loginSubtitle,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = SlateTextSecondary,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // PRIMARY 1-TAP LOGIN: "Continue with Google" prominently at the top of the card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(TurantInkBlack)
                        )
                        Surface(
                            onClick = {
                                if (!isLoading) {
                                    isLoading = true
                                    errorMessage = null
                                    infoMessage = null
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isLoading = false
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isLoading = false
                                        }
                                    )
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(100.dp),
                            color = PureWhiteCard,
                            border = BorderStroke(1.5.dp, TurantInkBlack),
                            modifier = Modifier
                                .matchParentSize()
                                .testTag("google_sign_in_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isLoading && !showEmailForm && !showPhoneTestMode) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = ShiftRoyalBlue,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = strings.signingIn,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TurantInkBlack
                                    )
                                } else {
                                    GoogleGIcon(modifier = Modifier.size(21.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = strings.continueWithGoogle,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TurantInkBlack,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = SlateBorder)
                        Text(
                            text = strings.orDivider,
                            fontSize = 12.5.sp,
                            color = SlateTextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = SlateBorder)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Clean "Sign in with Email" Toggle Option right below Google
                    OutlinedButton(
                        onClick = {
                            showEmailForm = !showEmailForm
                            if (showEmailForm) showPhoneTestMode = false
                            errorMessage = null
                            infoMessage = null
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (showEmailForm) ShiftRoyalBlue else SlateBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 50.dp)
                            .testTag("toggle_email_auth_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = if (showEmailForm) ShiftRoyalBlue else SlateTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.signInWithEmail,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (showEmailForm) ShiftRoyalBlue else SlateTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = if (showEmailForm) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = SlateTextSecondary
                        )
                    }

                    AnimatedVisibility(visible = showEmailForm) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Sign In vs Create Account Switch
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(OffWhiteBackground)
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        isEmailSignUp = false
                                        errorMessage = null
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (!isEmailSignUp) PureWhiteCard else Color.Transparent,
                                    border = if (!isEmailSignUp) BorderStroke(1.dp, SlateBorder) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("email_mode_sign_in")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = strings.signInTab,
                                            fontSize = 13.5.sp,
                                            fontWeight = if (!isEmailSignUp) FontWeight.Bold else FontWeight.Medium,
                                            color = if (!isEmailSignUp) ShiftRoyalBlue else SlateTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        isEmailSignUp = true
                                        errorMessage = null
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isEmailSignUp) PureWhiteCard else Color.Transparent,
                                    border = if (isEmailSignUp) BorderStroke(1.dp, SlateBorder) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("email_mode_create")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = strings.createAccountTab,
                                            fontSize = 13.5.sp,
                                            fontWeight = if (isEmailSignUp) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isEmailSignUp) ShiftRoyalBlue else SlateTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.emailAddressLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF1E3A8A),
                                    letterSpacing = 0.6.sp
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = TurantSoftFieldTint,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (email.isEmpty()) {
                                            Text(
                                                text = "you@example.com",
                                                fontSize = 14.sp,
                                                color = SlateMuted
                                            )
                                        }
                                        BasicTextField(
                                            value = email,
                                            onValueChange = {
                                                email = it
                                                errorMessage = null
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                            textStyle = TextStyle(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TurantInkBlack
                                            ),
                                            cursorBrush = SolidColor(ShiftRoyalBlue),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("email_input")
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.passwordLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF1E3A8A),
                                    letterSpacing = 0.6.sp
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = TurantSoftFieldTint,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(start = 14.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            if (password.isEmpty()) {
                                                Text(
                                                    text = strings.minCharsPlaceholder,
                                                    fontSize = 14.sp,
                                                    color = SlateMuted
                                                )
                                            }
                                            BasicTextField(
                                                value = password,
                                                onValueChange = {
                                                    password = it
                                                    errorMessage = null
                                                },
                                                singleLine = true,
                                                visualTransformation = if (passwordVisible) {
                                                    VisualTransformation.None
                                                } else {
                                                    PasswordVisualTransformation()
                                                },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                                textStyle = TextStyle(
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TurantInkBlack
                                                ),
                                                cursorBrush = SolidColor(ShiftRoyalBlue),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("password_input")
                                            )
                                        }
                                        IconButton(
                                            onClick = { passwordVisible = !passwordVisible },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (passwordVisible) {
                                                    Icons.Default.VisibilityOff
                                                } else {
                                                    Icons.Default.Visibility
                                                },
                                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                                tint = SlateTextSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { triggerEmailAuth() },
                                enabled = !isLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ShiftRoyalBlue,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 50.dp)
                                    .testTag("email_submit_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = if (isEmailSignUp) strings.createAccountWithEmail else strings.signInWithEmail,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (!infoMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ShiftBlueTint,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = infoMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = ShiftRoyalBlue,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ShiftRedTint,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = ShiftUrgentRed,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Subtle "Phone OTP (Test Mode)" option only for whitelisted test numbers (123456)
                    TextButton(
                        onClick = {
                            showPhoneTestMode = !showPhoneTestMode
                            if (showPhoneTestMode) showEmailForm = false
                            errorMessage = null
                            infoMessage = null
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("toggle_phone_otp_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = SlateTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.phoneOtpTestMode,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = SlateTextSecondary
                        )
                    }

                    AnimatedVisibility(visible = showPhoneTestMode) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = OffWhiteBackground,
                                border = BorderStroke(1.dp, SlateBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings.phoneOtpTestHint,
                                    fontSize = 11.5.sp,
                                    color = SlateTextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.testPhoneLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF1E3A8A),
                                    letterSpacing = 0.6.sp
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = TurantSoftFieldTint,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(start = 14.dp, end = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "+91",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TurantInkBlack
                                        )
                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            if (phoneDigits.isEmpty()) {
                                                Text(
                                                    text = strings.tenDigitTestHint,
                                                    fontSize = 14.sp,
                                                    color = SlateMuted
                                                )
                                            }
                                            BasicTextField(
                                                value = phoneDigits,
                                                onValueChange = { input ->
                                                    phoneDigits = input.filter { it.isDigit() }.take(10)
                                                    errorMessage = null
                                                },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                textStyle = TextStyle(
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TurantInkBlack
                                                ),
                                                cursorBrush = SolidColor(ShiftRoyalBlue),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("phone_input")
                                            )
                                        }

                                        val canSend = !isLoading && (verificationId == null || resendCooldownSec == 0)
                                        Surface(
                                            onClick = {
                                                if (canSend) {
                                                    triggerSendOtp(isResend = verificationId != null)
                                                }
                                            },
                                            enabled = canSend,
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (canSend) ShiftRoyalBlue else Color(0xFFE2E8F0),
                                            modifier = Modifier
                                                .height(40.dp)
                                                .testTag("send_otp_button")
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val label = when {
                                                    verificationId == null -> strings.sendOtp
                                                    resendCooldownSec > 0 -> "${resendCooldownSec}s"
                                                    else -> strings.resend
                                                }
                                                Text(
                                                    text = label,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (canSend) Color.White else SlateTextSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.testOtpCodeLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF1E3A8A),
                                    letterSpacing = 0.6.sp
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = TurantSoftFieldTint,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (otpCode.isEmpty()) {
                                            Text(
                                                text = strings.enterTestOtpHint,
                                                fontSize = 14.sp,
                                                color = SlateMuted
                                            )
                                        }
                                        BasicTextField(
                                            value = otpCode,
                                            onValueChange = { input ->
                                                otpCode = input.filter { it.isDigit() }.take(6)
                                                errorMessage = null
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            textStyle = TextStyle(
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TurantInkBlack,
                                                letterSpacing = 2.sp
                                            ),
                                            cursorBrush = SolidColor(ShiftRoyalBlue),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("otp_input")
                                        )
                                    }
                                }
                            }

                            val isOtpReady = !verificationId.isNullOrBlank() && otpCode.length == 6
                            Button(
                                onClick = { triggerVerifyOtp() },
                                enabled = !isLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isOtpReady) ShiftRoyalBlue else TurantSoftBlueBtn,
                                    contentColor = if (isOtpReady) Color.White else TurantInkBlack
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("verify_otp_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = if (isOtpReady) Color.White else ShiftRoyalBlue,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = strings.verifyTestOtp,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            if (verificationId != null) {
                                Text(
                                    text = "Test phone numbers accept 123456 as OTP",
                                    fontSize = 11.5.sp,
                                    color = ShiftEmeraldGreen,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
