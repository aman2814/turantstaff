package com.example.ui.screens

import android.app.Activity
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.findActivity
import com.example.data.onGoogleSignInClicked
import com.example.data.sendIndianPhoneOtp
import com.example.data.verifyIndianPhoneOtp
import com.example.ui.components.GoogleGIcon
import com.example.ui.components.TurantMascotCharacter
import com.example.ui.components.TurantStaffWordmark
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.ShiftBlueTint
import com.example.ui.theme.ShiftEmeraldGreen
import com.example.ui.theme.ShiftRedTint
import com.example.ui.theme.ShiftRoyalBlue
import com.example.ui.theme.ShiftUrgentRed
import com.example.ui.theme.SlateMuted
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
            TurantStaffWordmark(fontSize = 36.sp)
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = ShiftBlueTint
            ) {
                Text(
                    text = "Kaam aur Staff — Dono Turant.",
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
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) {
        (context as? Activity) ?: context.findActivity()
    }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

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

    fun triggerSendOtp(isResend: Boolean) {
        if (phoneDigits.length != 10) {
            errorMessage = "Please enter a valid 10-digit Indian mobile number."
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
                    "New OTP resent to +91 $phoneDigits"
                } else {
                    "OTP sent to +91 $phoneDigits (Test OTP: 123456)"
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
            errorMessage = "Enter your 10-digit mobile number first."
            return
        }
        if (vId.isNullOrBlank()) {
            triggerSendOtp(isResend = false)
            return
        }
        if (otpCode.length != 6) {
            errorMessage = "Enter the 6-digit OTP sent to +91 $phoneDigits."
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
        // Upper Crimson Section with Centered White Brand Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 28.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhiteCard,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth(0.84f)
                    .height(114.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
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
                        .padding(horizontal = 28.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Bold "Log in" heading over periwinkle-blue organic highlight blob
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .height(62.dp)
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
                            text = "Log in",
                            fontSize = 33.sp,
                            fontWeight = FontWeight.Black,
                            color = TurantInkBlack
                        )
                    }

                    Text(
                        text = "Sign up to continue.",
                        fontSize = 14.sp,
                        color = SlateTextSecondary,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // PHONE NO. Field + Inline Send OTP action
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "PHONE NO.",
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
                                .height(54.dp)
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
                                            text = "10-digit mobile",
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
                                        .height(42.dp)
                                        .testTag("send_otp_button")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val label = when {
                                            verificationId == null -> "Send OTP"
                                            resendCooldownSec > 0 -> "${resendCooldownSec}s"
                                            else -> "Resend"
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

                    Spacer(modifier = Modifier.height(14.dp))

                    // OTP CODE Field
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "OTP CODE",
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
                                .height(54.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (otpCode.isEmpty()) {
                                    Text(
                                        text = "6-digit OTP (123456 for test)",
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

                    if (!infoMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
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
                        Spacer(modifier = Modifier.height(10.dp))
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

                    Spacer(modifier = Modifier.height(18.dp))

                    // Primary "Log in" Button (soft blue when awaiting OTP, royal blue when ready)
                    val isOtpReady = !verificationId.isNullOrBlank() && otpCode.length == 6
                    Button(
                        onClick = { triggerVerifyOtp() },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isOtpReady) ShiftRoyalBlue else TurantSoftBlueBtn,
                            contentColor = if (isOtpReady) Color.White else TurantInkBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("verify_otp_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = if (isOtpReady) Color.White else ShiftRoyalBlue,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Log in",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Outlined "Continue with Google" pill button with crisp black offset shadow
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .height(52.dp)
                    ) {
                        // Offset black drop shadow pill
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
                                    .padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                GoogleGIcon(modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Continue with Google",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TurantInkBlack,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Login or Sign up",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = SlateTextSecondary,
                        textAlign = TextAlign.Center
                    )

                    if (verificationId != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Test phone numbers accept 123456 as OTP",
                            fontSize = 11.5.sp,
                            color = ShiftEmeraldGreen,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
