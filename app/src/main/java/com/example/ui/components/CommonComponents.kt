package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import com.example.R
import com.example.localization.LocalStrings
import com.example.model.WorkerFeedFilter
import com.example.ui.theme.OffWhiteBackground
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.ShiftBlueTint
import com.example.ui.theme.ShiftEmeraldGreen
import com.example.ui.theme.ShiftGreenTint
import com.example.ui.theme.ShiftRoyalBlue
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.TurantInkBlack
import com.example.ui.theme.TurantNavBlack
import com.example.ui.theme.TurantStaffRed
import com.example.util.ImageCompressor
import com.example.util.LocationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

fun formatInr(amount: Int): String {
    val formatter = NumberFormat.getNumberInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
    return "₹${formatter.format(amount)}"
}

fun hasValidContactNumber(rawPhone: String): Boolean {
    return rawPhone.filter { it.isDigit() }.length >= 10
}

fun formatWhatsAppDigits(rawPhone: String): String {
    val digits = rawPhone.filter { it.isDigit() }
    if (digits.length < 10) return ""
    return "91${digits.takeLast(10)}"
}

fun formatDialNumber(rawPhone: String): String {
    val trimmed = rawPhone.trim()
    val digits = trimmed.filter { it.isDigit() }
    if (digits.length < 10) return ""
    return if (trimmed.startsWith("+") && digits.length > 10) {
        "+$digits"
    } else {
        "+91${digits.takeLast(10)}"
    }
}

fun openWhatsAppChat(
    context: Context,
    rawPhone: String,
    message: String,
    unavailableMessage: String = "WhatsApp is not installed on this phone. Please use Call or Apply Free."
) {
    val waDigits = formatWhatsAppDigits(rawPhone)
    if (waDigits.isBlank()) {
        Toast.makeText(context, unavailableMessage, Toast.LENGTH_SHORT).show()
        return
    }
    val uri = Uri.parse("https://wa.me/$waDigits?text=${Uri.encode(message)}")
    val whatsappPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
    for (pkg in whatsappPackages) {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(pkg)
        }
        try {
            context.startActivity(intent)
            return
        } catch (_: Exception) {
            // Try next WhatsApp package before showing friendly fallback
        }
    }
    Toast.makeText(context, unavailableMessage, Toast.LENGTH_LONG).show()
}

fun openPhoneDialer(
    context: Context,
    rawPhone: String,
    unavailableMessage: String = "Unable to open phone dialer on this device."
) {
    val dialNumber = formatDialNumber(rawPhone)
    if (dialNumber.isBlank()) {
        Toast.makeText(context, unavailableMessage, Toast.LENGTH_SHORT).show()
        return
    }
    val uri = Uri.parse("tel:$dialNumber")
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, uri))
    } catch (_: Exception) {
        Toast.makeText(context, unavailableMessage, Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun TurantStaffWordmark(
    fontSize: TextUnit = 26.sp,
    modifier: Modifier = Modifier
) {
    val logoHeight = (fontSize.value * 1.15f).dp
    val logoMaxWidth = logoHeight * 6.38f
    Image(
        painter = androidx.compose.ui.res.painterResource(id = R.drawable.turantstaff_logo),
        contentDescription = "TurantStaff",
        contentScale = ContentScale.Fit,
        modifier = modifier
            .padding(horizontal = 4.dp)
            .height(logoHeight)
            .widthIn(max = logoMaxWidth)
    )
}

@Composable
fun LanguagePillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = ShiftBlueTint,
        border = BorderStroke(1.dp, ShiftRoyalBlue.copy(alpha = 0.35f)),
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
            .testTag("header_language_button")
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = strings.languageBadgeLabel,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                color = ShiftRoyalBlue,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TurantStaffTopHeader(
    areaLabel: String? = null,
    subtitleLabel: String? = null,
    centeredWordmark: Boolean = false,
    onOpenLanguageSwitcher: (() -> Unit)? = null
) {
    Surface(
        color = PureWhiteCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (centeredWordmark) {
                    TurantStaffWordmark(
                        fontSize = 23.sp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 56.dp)
                    )
                    if (onOpenLanguageSwitcher != null) {
                        LanguagePillButton(
                            onClick = onOpenLanguageSwitcher,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TurantStaffWordmark(
                            fontSize = 22.sp,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            if (!areaLabel.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = "Location",
                                        tint = TurantInkBlack,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = areaLabel,
                                        fontSize = 11.5.sp,
                                        lineHeight = 14.sp,
                                        color = SlateTextSecondary,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else if (!subtitleLabel.isNullOrBlank()) {
                                Text(
                                    text = subtitleLabel,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SlateTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (onOpenLanguageSwitcher != null) {
                                LanguagePillButton(onClick = onOpenLanguageSwitcher)
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = SlateBorder)
        }
    }
}

@Composable
fun AnimatedHomeMascot(
    modifier: Modifier = Modifier,
    lookAtSearch: Boolean = true
) {
    var entered by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        entered = true
    }

    val entryScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.78f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "HomeMascotEntryScale"
    )
    val entryAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "HomeMascotEntryAlpha"
    )
    val entryOffsetY by animateFloatAsState(
        targetValue = if (entered) 0f else 24f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "HomeMascotEntryOffset"
    )

    TurantMascotCharacter(
        lookAtSearch = lookAtSearch,
        animate = true,
        modifier = modifier.graphicsLayer {
            scaleX = entryScale
            scaleY = entryScale
            alpha = entryAlpha
            translationY = entryOffsetY
        }
    )
}

@Composable
fun TurantMascotCharacter(
    modifier: Modifier = Modifier,
    lookAtSearch: Boolean = true,
    animate: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "TurantMascot")
    val bounceY by infiniteTransition.animateFloat(
        initialValue = if (animate) -2.5f else 0f,
        targetValue = if (animate) 2.5f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "MascotFloat"
    )
    val eyeBreathScale by infiniteTransition.animateFloat(
        initialValue = if (animate) 0.94f else 1f,
        targetValue = if (animate) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "MascotEyeBreath"
    )
    val pupilBreathScale by infiniteTransition.animateFloat(
        initialValue = if (animate) 1.06f else 1f,
        targetValue = if (animate) 0.92f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "MascotPupilBreath"
    )

    Canvas(
        modifier = modifier.graphicsLayer {
            translationY = bounceY
        }
    ) {
        val w = size.width
        val h = size.height
        val outlineColor = Color(0xFF1F1617)
        val bodyRed = Color(0xFFF64249)
        val bodyHighlight = Color(0xFFFF686E)
        val strokeWidth = (w * 0.028f).coerceIn(2.5f, 6f)

        val bodyRadius = w * 0.34f
        val bodyCenter = Offset(w * 0.50f, h * 0.42f)

        // Left arm (hand on hip)
        val leftArmPath = Path().apply {
            moveTo(bodyCenter.x - bodyRadius * 0.88f, bodyCenter.y + bodyRadius * 0.06f)
            cubicTo(
                bodyCenter.x - bodyRadius * 1.48f, bodyCenter.y + bodyRadius * 0.25f,
                bodyCenter.x - bodyRadius * 1.42f, bodyCenter.y + bodyRadius * 0.72f,
                bodyCenter.x - bodyRadius * 0.90f, bodyCenter.y + bodyRadius * 0.82f
            )
            lineTo(bodyCenter.x - bodyRadius * 0.72f, bodyCenter.y + bodyRadius * 0.66f)
            cubicTo(
                bodyCenter.x - bodyRadius * 1.15f, bodyCenter.y + bodyRadius * 0.58f,
                bodyCenter.x - bodyRadius * 1.20f, bodyCenter.y + bodyRadius * 0.30f,
                bodyCenter.x - bodyRadius * 0.78f, bodyCenter.y + bodyRadius * 0.22f
            )
            close()
        }
        drawPath(leftArmPath, color = bodyRed)
        drawPath(
            leftArmPath,
            color = outlineColor,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Right arm (raised playfully toward search pill)
        val rightArmPath = Path().apply {
            moveTo(bodyCenter.x + bodyRadius * 0.86f, bodyCenter.y + bodyRadius * 0.05f)
            cubicTo(
                bodyCenter.x + bodyRadius * 1.32f, bodyCenter.y + bodyRadius * 0.14f,
                bodyCenter.x + bodyRadius * 1.26f, bodyCenter.y + bodyRadius * 0.46f,
                bodyCenter.x + bodyRadius * 0.90f, bodyCenter.y + bodyRadius * 0.48f
            )
            lineTo(bodyCenter.x + bodyRadius * 0.82f, bodyCenter.y + bodyRadius * 0.32f)
            cubicTo(
                bodyCenter.x + bodyRadius * 1.04f, bodyCenter.y + bodyRadius * 0.32f,
                bodyCenter.x + bodyRadius * 1.06f, bodyCenter.y + bodyRadius * 0.20f,
                bodyCenter.x + bodyRadius * 0.82f, bodyCenter.y + bodyRadius * 0.19f
            )
            close()
        }
        drawPath(rightArmPath, color = bodyRed)
        drawPath(
            rightArmPath,
            color = outlineColor,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Left leg + foot
        val leftLegPath = Path().apply {
            moveTo(bodyCenter.x - bodyRadius * 0.46f, bodyCenter.y + bodyRadius * 0.82f)
            lineTo(bodyCenter.x - bodyRadius * 0.48f, h * 0.86f)
            cubicTo(
                bodyCenter.x - bodyRadius * 0.48f, h * 0.95f,
                bodyCenter.x - bodyRadius * 0.02f, h * 0.95f,
                bodyCenter.x - bodyRadius * 0.04f, h * 0.86f
            )
            lineTo(bodyCenter.x - bodyRadius * 0.22f, h * 0.84f)
            lineTo(bodyCenter.x - bodyRadius * 0.24f, bodyCenter.y + bodyRadius * 0.84f)
            close()
        }
        drawPath(leftLegPath, color = bodyRed)
        drawPath(
            leftLegPath,
            color = outlineColor,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Right leg + foot
        val rightLegPath = Path().apply {
            moveTo(bodyCenter.x + bodyRadius * 0.22f, bodyCenter.y + bodyRadius * 0.84f)
            lineTo(bodyCenter.x + bodyRadius * 0.22f, h * 0.82f)
            cubicTo(
                bodyCenter.x + bodyRadius * 0.22f, h * 0.91f,
                bodyCenter.x + bodyRadius * 0.66f, h * 0.91f,
                bodyCenter.x + bodyRadius * 0.64f, h * 0.82f
            )
            lineTo(bodyCenter.x + bodyRadius * 0.44f, h * 0.80f)
            lineTo(bodyCenter.x + bodyRadius * 0.42f, bodyCenter.y + bodyRadius * 0.82f)
            close()
        }
        drawPath(rightLegPath, color = bodyRed)
        drawPath(
            rightLegPath,
            color = outlineColor,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Main round mascot body
        drawCircle(
            color = bodyRed,
            radius = bodyRadius,
            center = bodyCenter
        )
        drawCircle(
            color = bodyHighlight.copy(alpha = 0.35f),
            radius = bodyRadius * 0.62f,
            center = Offset(bodyCenter.x - bodyRadius * 0.22f, bodyCenter.y - bodyRadius * 0.25f)
        )
        drawCircle(
            color = outlineColor,
            radius = bodyRadius,
            center = bodyCenter,
            style = Stroke(width = strokeWidth)
        )

        // Expressive cartoon eyes with subtle breathing animation
        val eyeRadius = bodyRadius * 0.26f * eyeBreathScale
        val leftEyeCenter = Offset(bodyCenter.x - bodyRadius * 0.24f, bodyCenter.y - bodyRadius * 0.06f)
        val rightEyeCenter = Offset(bodyCenter.x + bodyRadius * 0.32f, bodyCenter.y - bodyRadius * 0.06f)

        drawCircle(color = Color.White, radius = eyeRadius, center = leftEyeCenter)
        drawCircle(color = outlineColor, radius = eyeRadius, center = leftEyeCenter, style = Stroke(width = strokeWidth * 0.85f))

        drawCircle(color = Color.White, radius = eyeRadius, center = rightEyeCenter)
        drawCircle(color = outlineColor, radius = eyeRadius, center = rightEyeCenter, style = Stroke(width = strokeWidth * 0.85f))

        // Pupils looking right toward "Search your job"
        val pupilOffsetX = if (lookAtSearch) eyeRadius * 0.24f else 0f
        val pupilOffsetY = if (lookAtSearch) eyeRadius * 0.14f else 0f
        val pupilRadius = (bodyRadius * 0.26f) * 0.36f * pupilBreathScale
        drawCircle(
            color = outlineColor,
            radius = pupilRadius,
            center = Offset(leftEyeCenter.x + pupilOffsetX, leftEyeCenter.y + pupilOffsetY)
        )
        drawCircle(
            color = outlineColor,
            radius = pupilRadius,
            center = Offset(rightEyeCenter.x + pupilOffsetX, rightEyeCenter.y + pupilOffsetY)
        )
        // Tiny sparkle inside pupils
        drawCircle(
            color = Color.White,
            radius = pupilRadius * 0.30f,
            center = Offset(leftEyeCenter.x + pupilOffsetX - pupilRadius * 0.3f, leftEyeCenter.y + pupilOffsetY - pupilRadius * 0.3f)
        )
        drawCircle(
            color = Color.White,
            radius = pupilRadius * 0.30f,
            center = Offset(rightEyeCenter.x + pupilOffsetX - pupilRadius * 0.3f, rightEyeCenter.y + pupilOffsetY - pupilRadius * 0.3f)
        )
    }
}

@Composable
fun GoogleGIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val stroke = s * 0.21f
        val inset = stroke / 2f
        val arcRect = Rect(inset, inset, s - inset, s - inset)
        val arcSize = Size(arcRect.width, arcRect.height)
        val arcTopLeft = Offset(arcRect.left, arcRect.top)

        // Blue bottom-right + crossbar
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -8f,
            sweepAngle = 56f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(s * 0.50f, s * 0.50f),
            end = Offset(s - inset * 0.45f, s * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Butt
        )
        // Green bottom
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 46f,
            sweepAngle = 98f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Yellow left
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 142f,
            sweepAngle = 76f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Red top
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 216f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
    }
}

data class CurvedNavItem(
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun TurantCurvedBottomNavBar(
    items: List<CurvedNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeSelected = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val animatedIndex by animateFloatAsState(
        targetValue = safeSelected.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "CurvedNavIndex"
    )
    val density = LocalDensity.current
    val circleDiameter = 52.dp
    val barHeight = 62.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }
        val count = items.size.coerceAtLeast(1)
        val tabWidthPx = totalWidthPx / count
        val activeCenterX = tabWidthPx * (animatedIndex + 0.5f)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Transparent)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight + 14.dp)
            ) {
                    // Pure White bar with soft top shadow, liquid curved cradle cutout, and 1.dp #E2E8F0 contour border
                    val topContourPath = remember { Path() }
                    val fillPath = remember { Path() }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(barHeight)
                            .align(Alignment.BottomCenter)
                    ) {
                        val w = size.width
                        val h = size.height
                        val cornerR = 22.dp.toPx()
                        val cutoutHalfWidth = 42.dp.toPx()
                        val cutoutDepth = 30.dp.toPx()
                        val cx = activeCenterX.coerceIn(cutoutHalfWidth + cornerR, w - cutoutHalfWidth - cornerR)
                        val leftEdge = (cx - cutoutHalfWidth).coerceAtLeast(cornerR)
                        val rightEdge = (cx + cutoutHalfWidth).coerceAtMost(w - cornerR)

                        topContourPath.reset()
                        topContourPath.apply {
                            moveTo(0f, cornerR)
                            quadraticTo(0f, 0f, cornerR, 0f)
                            lineTo(leftEdge, 0f)
                            cubicTo(
                                leftEdge + cutoutHalfWidth * 0.40f, 0f,
                                cx - cutoutHalfWidth * 0.48f, cutoutDepth,
                                cx, cutoutDepth
                            )
                            cubicTo(
                                cx + cutoutHalfWidth * 0.48f, cutoutDepth,
                                rightEdge - cutoutHalfWidth * 0.40f, 0f,
                                rightEdge, 0f
                            )
                            lineTo(w - cornerR, 0f)
                            quadraticTo(w, 0f, w, cornerR)
                        }

                        fillPath.reset()
                        fillPath.apply {
                            addPath(topContourPath)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }

                        // Soft ambient shadow along top edge & curved notch
                        drawPath(
                            path = topContourPath,
                            color = Color(0x140F172A),
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )

                        // Pure White surface fill
                        drawPath(path = fillPath, color = PureWhiteCard)

                        // Crisp 1.dp #E2E8F0 border along top & liquid notch contour
                        drawPath(
                            path = topContourPath,
                            color = SlateBorder,
                            style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    // Floating Primary Blue circle cradling the crisp White active tab icon
                    val circleSizePx = with(density) { circleDiameter.toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (activeCenterX - circleSizePx / 2f).roundToInt(),
                                    y = 0
                                )
                            }
                            .size(circleDiameter)
                            .shadow(
                                elevation = 8.dp,
                                shape = CircleShape,
                                ambientColor = ShiftRoyalBlue.copy(alpha = 0.35f),
                                spotColor = ShiftRoyalBlue.copy(alpha = 0.45f),
                                clip = false
                            )
                            .clip(CircleShape)
                            .background(ShiftRoyalBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        val activeItem = items.getOrNull(safeSelected)
                        if (activeItem != null) {
                            Icon(
                                imageVector = activeItem.icon,
                                contentDescription = activeItem.label,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // 3 Interactive Tab Slots (>= 48.dp touch targets)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(barHeight)
                            .align(Alignment.BottomCenter),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items.forEachIndexed { index, item ->
                            val isSelected = index == safeSelected
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(barHeight)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onSelect(index) }
                                    )
                                    .testTag(item.testTag),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!isSelected) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = Color(0xFF64748B),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }

            // Pure white extension behind system navigation bar so there's zero bottom gap
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PureWhiteCard)
                    .navigationBarsPadding()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterWorkBottomSheet(
    currentWorkType: WorkerFeedFilter,
    currentSkills: Set<String>,
    onApply: (WorkerFeedFilter, Set<String>) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tempWorkType by remember(currentWorkType) { mutableStateOf(currentWorkType) }
    var tempSkills by remember(currentSkills) { mutableStateOf(currentSkills) }
    val skillOptions = remember { listOf("Packing", "Counter", "Delivery", "Telecaller", "Shop Helper") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhiteCard,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.filterWorkTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SlateTextPrimary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close filter sheet",
                        tint = SlateTextSecondary
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.workTypeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SlateTextPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WorkerFeedFilter.entries.forEach { filter ->
                        val selected = tempWorkType == filter
                        FilterChip(
                            selected = selected,
                            onClick = { tempWorkType = filter },
                            label = {
                                Text(
                                    text = strings.workTypeFilterLabel(filter),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ShiftRoyalBlue,
                                selectedLabelColor = Color.White,
                                containerColor = OffWhiteBackground,
                                labelColor = SlateTextPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = SlateBorder
                            ),
                            modifier = Modifier.testTag("sheet_work_type_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.roleSkillLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SlateTextPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    skillOptions.forEach { skill ->
                        val selected = tempSkills.contains(skill)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                tempSkills = if (selected) tempSkills - skill else tempSkills + skill
                            },
                            label = { Text(skill) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ShiftGreenTint,
                                selectedLabelColor = ShiftEmeraldGreen,
                                containerColor = OffWhiteBackground,
                                labelColor = SlateTextPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = SlateBorder,
                                selectedBorderColor = ShiftEmeraldGreen.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.testTag("sheet_skill_${skill.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            HorizontalDivider(color = SlateBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        tempWorkType = WorkerFeedFilter.ALL
                        tempSkills = emptySet()
                        onReset()
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, SlateBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("reset_filters_button")
                ) {
                    Text(
                        text = strings.resetButton,
                        style = MaterialTheme.typography.labelLarge,
                        color = SlateTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = {
                        onApply(tempWorkType, tempSkills)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ShiftRoyalBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("apply_filters_button")
                ) {
                    Text(
                        text = strings.applyFiltersButton,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortWorkBottomSheet(
    currentSort: com.example.model.WorkerSortOption,
    onSelectSort: (com.example.model.WorkerSortOption) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhiteCard,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.sortWorkByTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SlateTextPrimary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close sort options",
                        tint = SlateTextSecondary
                    )
                }
            }

            com.example.model.WorkerSortOption.entries.forEach { option ->
                val selected = option == currentSort
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) ShiftBlueTint else OffWhiteBackground,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) ShiftRoyalBlue else SlateBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onSelectSort(option)
                            onDismiss()
                        }
                        .testTag("sort_option_${option.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.sortOptionLabel(option),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) ShiftRoyalBlue else SlateTextPrimary
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Selected",
                                tint = ShiftRoyalBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShopPhotoImage(
    base64: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cacheKey: String = ""
) {
    val context = LocalContext.current
    val isBlankPhoto = base64.isBlank()
    val resolvedKey = remember(cacheKey, isBlankPhoto, base64.length, base64.hashCode()) {
        when {
            isBlankPhoto -> "drawable_${R.drawable.img_shop_kirana}_960"
            cacheKey.isNotBlank() -> cacheKey
            else -> "b64_${base64.length}_${base64.hashCode()}"
        }
    }
    val cachedBitmap = remember(resolvedKey) {
        ImageCompressor.initDiskCache(context)
        ImageCompressor.getCachedImageBitmap(resolvedKey)
    }
    val imageBitmap by produceState(initialValue = cachedBitmap, key1 = resolvedKey) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                if (!isBlankPhoto) {
                    ImageCompressor.decodeBase64ToSampledImageBitmapCached(
                        cacheKey = resolvedKey,
                        base64 = base64,
                        maxWidthPx = ImageCompressor.HERO_BANNER_MAX_WIDTH_PX,
                        context = context
                    ) ?: ImageCompressor.decodeDrawableToSampledImageBitmapCached(
                        context = context,
                        resId = R.drawable.img_shop_kirana,
                        maxWidthPx = ImageCompressor.HERO_BANNER_MAX_WIDTH_PX
                    )
                } else {
                    ImageCompressor.decodeDrawableToSampledImageBitmapCached(
                        context = context,
                        resId = R.drawable.img_shop_kirana,
                        maxWidthPx = ImageCompressor.HERO_BANNER_MAX_WIDTH_PX
                    )
                }
            }
        }
    }

    val readyBitmap = imageBitmap
    if (readyBitmap != null) {
        Image(
            bitmap = readyBitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(OffWhiteBackground)
        )
    }
}

@Composable
fun ShopVerifiedBadge(modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = ShiftGreenTint
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = strings.shopPhotoVerifiedLabel,
                tint = ShiftEmeraldGreen,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = strings.shopPhotoVerifiedLabel,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = ShiftEmeraldGreen,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun IdVerifiedBadge(modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = ShiftGreenTint
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = strings.idVerifiedLabel,
                tint = ShiftEmeraldGreen,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = strings.idVerifiedLabel,
                style = MaterialTheme.typography.labelSmall,
                color = ShiftEmeraldGreen
            )
        }
    }
}

@Composable
fun RupeePayPill(
    payAmount: Int,
    payUnit: String,
    hireType: String,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val unitText = if (payUnit == "per_day") strings.perDayLabel else strings.perMonthLabel
    val extraTag = when (hireType) {
        "one_day" -> strings.sameDayUpiTag
        "fixed_month" -> strings.fixedContractTag
        else -> strings.fullTimeTag
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = ShiftGreenTint
    ) {
        Text(
            text = "${formatInr(payAmount)} $unitText$extraTag",
            style = MaterialTheme.typography.titleSmall,
            color = ShiftEmeraldGreen,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun DirectConnectRow(
    phone: String,
    whatsappMessage: String,
    context: Context,
    modifier: Modifier = Modifier,
    callLabel: String? = null,
    whatsappLabel: String? = null,
    noContactPrompt: String? = null,
    callTestTag: String = "call_now_button",
    whatsappTestTag: String = "whatsapp_button"
) {
    val strings = LocalStrings.current
    if (!hasValidContactNumber(phone)) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = OffWhiteBackground,
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Text(
                text = noContactPrompt ?: strings.noContactPromptInCard,
                style = MaterialTheme.typography.bodySmall,
                color = SlateTextSecondary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
        return
    }

    val resolvedCallLabel = callLabel ?: strings.callNowLabel
    val resolvedWhatsappLabel = whatsappLabel ?: strings.whatsappLabel

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = { openPhoneDialer(context, phone, strings.dialerUnavailableFallback) },
            border = BorderStroke(1.2.dp, ShiftRoyalBlue),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = ShiftBlueTint,
                contentColor = ShiftRoyalBlue
            ),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag(callTestTag)
        ) {
            Icon(
                imageVector = Icons.Default.Call,
                contentDescription = resolvedCallLabel,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = resolvedCallLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Button(
            onClick = {
                openWhatsAppChat(
                    context = context,
                    rawPhone = phone,
                    message = whatsappMessage,
                    unavailableMessage = strings.whatsappNotInstalledFallback
                )
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = ShiftEmeraldGreen,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag(whatsappTestTag)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Chat,
                contentDescription = resolvedWhatsappLabel,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = resolvedWhatsappLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ShiftBlueTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Work,
                    contentDescription = null,
                    tint = ShiftRoyalBlue,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SlateTextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateTextSecondary,
                textAlign = TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(modifier = Modifier.height(2.dp))
                OutlinedButton(
                    onClick = onAction,
                    border = BorderStroke(1.dp, ShiftRoyalBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("empty_state_action_button")
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = ShiftRoyalBlue
                    )
                }
            }
        }
    }
}

@Composable
fun LocationPromptDialog(
    currentLocality: String,
    initialManualMode: Boolean = false,
    isResolvingLocation: Boolean = false,
    onAllowLocation: () -> Unit,
    onSelectManualArea: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    var showManualPicker by remember(initialManualMode) { mutableStateOf(initialManualMode) }
    var selectedArea by remember(currentLocality) {
        mutableStateOf(
            LocationHelper.MANUAL_LOCALITY_OPTIONS.firstOrNull {
                it.equals(currentLocality, ignoreCase = true)
            } ?: "Wellesley Ganj"
        )
    }

    Dialog(onDismissRequest = { if (!isResolvingLocation) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("location_prompt_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ShiftBlueTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Location",
                            tint = ShiftRoyalBlue,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(
                        onClick = { if (!isResolvingLocation) onDismiss() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_location_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close location dialog",
                            tint = SlateTextSecondary
                        )
                    }
                }

                if (!showManualPicker) {
                    Text(
                        text = strings.findNearestWorkTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = strings.allowLocationBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onAllowLocation,
                        enabled = !isResolvingLocation,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShiftRoyalBlue,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 50.dp)
                            .testTag("allow_location_button")
                    ) {
                        if (isResolvingLocation) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.detectingGps, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        } else {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.allowLocationButton,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showManualPicker = true },
                        enabled = !isResolvingLocation,
                        border = BorderStroke(1.dp, SlateBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("select_area_manually_button")
                    ) {
                        Text(
                            text = strings.selectAreaManually,
                            style = MaterialTheme.typography.labelLarge,
                            color = SlateTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = strings.selectMirzapurAreaTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = strings.selectMirzapurAreaSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LocationHelper.MANUAL_LOCALITY_OPTIONS.forEach { area ->
                            val isSelected = selectedArea == area
                            Surface(
                                onClick = { selectedArea = area },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) ShiftBlueTint else OffWhiteBackground,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) ShiftRoyalBlue else SlateBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("manual_area_${area.lowercase().replace(" ", "_")}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = area,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) ShiftRoyalBlue else SlateTextPrimary
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = ShiftRoyalBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { onSelectManualArea(selectedArea) },
                        enabled = !isResolvingLocation,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShiftRoyalBlue,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("confirm_manual_area_button")
                    ) {
                        Text(
                            text = strings.confirmArea,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    TextButton(
                        onClick = onAllowLocation,
                        enabled = !isResolvingLocation,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("use_gps_instead_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = ShiftRoyalBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isResolvingLocation) strings.detectingGps else strings.useGpsInstead,
                            color = ShiftRoyalBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

