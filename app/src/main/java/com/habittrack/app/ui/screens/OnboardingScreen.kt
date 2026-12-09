package com.habittrack.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habittrack.app.R
import com.habittrack.app.data.GraphStyle
import com.habittrack.app.ui.components.AppleEmoji
import com.habittrack.app.ui.components.DayPoint
import com.habittrack.app.ui.components.HorizonScene
import com.habittrack.app.ui.components.LocalLumenHaptics
import com.habittrack.app.ui.components.WaveBand
import com.habittrack.app.ui.components.pressBounce
import com.habittrack.app.ui.theme.GlassShapes
import com.habittrack.app.ui.theme.glassRim
import com.habittrack.app.ui.theme.liquidGlassSurface
import com.habittrack.app.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val PAGES = 4
private val Sapphire = Color(0xFF38BDF8)
private val Emerald = Color(0xFF34D399)
private val Indigo = Color(0xFF6366F1)

/**
 * Clean, high-contrast minimal App Guide / Onboarding walkthrough aligned with Lumen's
 * unified design system.
 */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pager = rememberPagerState { PAGES }
    val scope = rememberCoroutineScope()
    val haptics = LocalLumenHaptics.current
    val scheme = MaterialTheme.colorScheme
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onFinish() }

    fun go(page: Int) {
        haptics.tap()
        scope.launch { pager.animateScrollToPage(page, animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f)) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout)),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: subtle Skip button on the right
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 16.dp),
            ) {
                val skipPress = remember { MutableInteractionSource() }
                Text(
                    text = "Skip",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .pressBounce(skipPress, 0.92f)
                        .clip(CircleShape)
                        .clickable(skipPress, null) {
                            haptics.tap()
                            onFinish()
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            // Center Pager
            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { page ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 28.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (page) {
                            0 -> WelcomeEmblem()
                            1 -> LiveTimerGoalPreview()
                            2 -> GenerativeGraphsPreview()
                            else -> MilestonesMotivationPreview()
                        }
                    }

                    Spacer(Modifier.height(34.dp))

                    val (headline, subtitle) = GuidePages[page]
                    Text(
                        text = headline,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        textAlign = TextAlign.Center,
                        letterSpacing = (-0.2).sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = subtitle,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 360.dp),
                    )
                }
            }

            // Animated Pill-Dot Page Indicator
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(PAGES) { i ->
                    val active = pager.currentPage == i
                    val w by animateDpAsState(
                        targetValue = if (active) 24.dp else 8.dp,
                        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
                        label = "dotWidth",
                    )
                    val c by animateColorAsState(
                        targetValue = if (active) scheme.primary else scheme.onSurface.copy(alpha = 0.20f),
                        label = "dotColor",
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(width = w, height = 8.dp)
                            .clip(CircleShape)
                            .background(c)
                            .clickable(remember { MutableInteractionSource() }, null) { go(i) },
                    )
                }
            }

            // Full-width 50.dp Pill CTA Button with navigationBarsPadding
            val isLast = pager.currentPage == PAGES - 1
            val ctaPress = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, bottom = 20.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .pressBounce(ctaPress, 0.96f)
                        .clip(CircleShape)
                        .background(scheme.primary)
                        .clickable(
                            interactionSource = ctaPress,
                            indication = ripple(color = Color.White),
                        ) {
                            haptics.tap()
                            if (!isLast) {
                                go(pager.currentPage + 1)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onFinish()
                            }
                        },
                ) {
                    Text(
                        text = if (isLast) "Get Started" else "Continue",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onPrimary,
                    )
                }
            }
        }
    }
}

private val GuidePages = listOf(
    "Welcome to Lumen" to "Track your habits with second-level precision, calm visual momentum, and zero clutter.",
    "Live Timers & Goals" to "Every habit counts up continuously from its exact start time toward your personal day goal in a crisp 270° arc gauge.",
    "Living Fine-Line Art" to "Swipe across Wave Mesh, Silk Helix, Contour Rings, and Aurora Field — luminous generative graphs shaped by your progress.",
    "Milestones & Motivation" to "Celebrate automatic milestone and goal alerts, and wake up to your own daily quote of the day.",
)

@Composable
private fun WelcomeEmblem() {
    val t = rememberInfiniteTransition(label = "breath")
    val b = t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b",
    )
    Box(Modifier.size(210.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(190.dp).drawBehind {
                val r = size.minDimension / 2 * (0.82f + 0.18f * b.value)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Sapphire.copy(alpha = 0.30f), Emerald.copy(alpha = 0.10f), Color.Transparent),
                        center, r,
                    ),
                    r,
                )
            },
        )
        Image(
            painter = painterResource(R.drawable.ic_splash_logo),
            contentDescription = "Lumen",
            modifier = Modifier
                .size(210.dp)
                .graphicsLayer {
                    val s = 1.38f * (1f + 0.03f * b.value)
                    scaleX = s
                    scaleY = s
                },
        )
    }
}

@Composable
private fun LiveTimerGoalPreview() {
    var sec by remember { mutableIntStateOf(3) }
    LaunchedEffect(Unit) { while (true) { delay(1000); sec = (sec + 1) % 60 } }
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(RoundedCornerShape(22.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppleEmoji("runner", size = 24.dp)
                Text("Morning Run", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            }
            Spacer(Modifier.height(12.dp))
            Text("Elapsed Time", fontSize = 11.5.sp, color = scheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(
                text = "4d 19h 12m ${sec}s",
                style = MaterialTheme.typography.titleMedium.tabular(),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
            )
        }
        Box(Modifier.size(78.dp), contentAlignment = Alignment.Center) {
            val track = scheme.onSurface.copy(alpha = 0.10f)
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 7.dp.toPx()
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val tl = Offset(stroke / 2f, stroke / 2f)
                drawArc(track, 135f, 270f, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                drawArc(Emerald, 135f, 270f * 0.686f, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Text("68.6%", style = MaterialTheme.typography.labelLarge.tabular(), fontWeight = FontWeight.Bold, color = Emerald)
            Text(
                "7 DAYS",
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp),
            )
        }
    }
}

@Composable
private fun GenerativeGraphsPreview() {
    var styleIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(2800); styleIndex = (styleIndex + 1) % GraphStyle.entries.size } }
    val style = GraphStyle.entries[styleIndex]
    val today = remember { LocalDate.now() }
    val colors = listOf(Sapphire, Emerald, Color(0xFFD946EF))
    val history = remember {
        val pattern = listOf(1, 2, 3, 2, 3, 1, 2, 3, 3, 2, 1, 3, 2, 3)
        (0 until 42).map { i ->
            val done = pattern[i % pattern.size]
            DayPoint(today.minusDays((41 - i).toLong()), done, 3, colors.take(done), false, List(done) { 1f / 3 })
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(RoundedCornerShape(24.dp))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizonScene(
            background = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth().height(168.dp),
            bands = colors.map { WaveBand(it, 0.8f, 1f / 3) },
            graphStyle = style,
            history = history,
            ink = MaterialTheme.colorScheme.onSurface,
            accent = Sapphire,
        )
        Text(
            text = style.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MilestonesMotivationPreview() {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(RoundedCornerShape(20.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(Emerald.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.EventAvailable, contentDescription = null, tint = Emerald, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("1 Week Milestone Reached!", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                Text("Progress notifications celebrate every milestone.", fontSize = 12.5.sp, color = scheme.onSurfaceVariant)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(RoundedCornerShape(20.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(Sapphire.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = Sapphire, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Daily Motivation", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                Text("Small daily steps build quiet, lasting strength.", fontSize = 12.5.sp, color = scheme.onSurfaceVariant)
            }
        }
    }
}
