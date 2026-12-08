package com.habittrack.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habittrack.app.R
import com.habittrack.app.data.GraphStyle
import com.habittrack.app.ui.components.AnimatedHabitIcon
import com.habittrack.app.ui.components.DayPoint
import com.habittrack.app.ui.components.HorizonScene
import com.habittrack.app.ui.components.WaveBand
import com.habittrack.app.ui.components.pressBounce
import com.habittrack.app.ui.theme.GlassShapes
import com.habittrack.app.ui.theme.liquidGlassSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val PAGES = 4
private val Sapphire = Color(0xFF38BDF8)
private val Emerald = Color(0xFF34D399)
private val Indigo = Color(0xFF6366F1)

/** First-launch walkthrough; [onFinish] is called once, after the last step's choice. */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pager = rememberPagerState { PAGES }
    val scope = rememberCoroutineScope()
    val haptics = com.habittrack.app.ui.components.LocalLumenHaptics.current
    val scheme = MaterialTheme.colorScheme
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onFinish() }
    fun go(page: Int) {
        haptics.tap()
        scope.launch { pager.animateScrollToPage(page, animationSpec = spring(dampingRatio = 0.85f, stiffness = 300f)) }
    }

    val glow = rememberInfiniteTransition(label = "aurora")
    val drift = glow.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "drift")
    Box(
        Modifier
            .fillMaxSize()
            .background(scheme.background)
            .drawBehind {
                val d = drift.value
                val r = size.minDimension * 0.75f
                drawCircle(Brush.radialGradient(listOf(Sapphire.copy(alpha = 0.16f), Color.Transparent),
                    Offset(size.width * (0.2f + 0.3f * d), size.height * 0.28f), r), r,
                    Offset(size.width * (0.2f + 0.3f * d), size.height * 0.28f))
                drawCircle(Brush.radialGradient(listOf(Indigo.copy(alpha = 0.13f), Color.Transparent),
                    Offset(size.width * (0.85f - 0.25f * d), size.height * 0.62f), r), r,
                    Offset(size.width * (0.85f - 0.25f * d), size.height * 0.62f))
            }
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars).union(WindowInsets.displayCutout)),
    ) {
        Column(Modifier.fillMaxSize()) {
            // Skip on steps 1–3 jumps to the reminder step.
            Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 12.dp)) {
                if (pager.currentPage < PAGES - 1) {
                    val press = remember { MutableInteractionSource() }
                    Text("Skip", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterEnd).pressBounce(press, 0.9f)
                            .clip(GlassShapes.Capsule).clickable(press, null) { go(PAGES - 1) }
                            .padding(horizontal = 14.dp, vertical = 8.dp))
                }
            }
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { page ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(Modifier.widthIn(max = 420.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        when (page) {
                            0 -> WelcomeArt()
                            1 -> CheckInArt()
                            2 -> GraphArt()
                            else -> NotificationArt()
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                    val (title, body) = Copy[page]
                    Text(title, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium,
                        fontSize = 28.sp, letterSpacing = 0.3.sp, color = scheme.onSurface, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    Text(body, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 420.dp))
                }
            }
            // Pill indicators
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.Center) {
                repeat(PAGES) { i ->
                    val active = pager.currentPage == i
                    val w by animateDpAsState(if (active) 24.dp else 8.dp, spring(dampingRatio = 0.6f, stiffness = 400f), label = "dot")
                    val c by animateColorAsState(if (active) Sapphire else scheme.onSurface.copy(alpha = 0.22f), label = "dotC")
                    Box(Modifier.padding(horizontal = 4.dp).size(w, 8.dp).clip(GlassShapes.Capsule).background(c)
                        .clickable(remember { MutableInteractionSource() }, null) { go(i) })
                }
            }
            AnimatedContent(pager.currentPage == PAGES - 1, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "cta") { last ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    PrimaryButton(if (last) "Enable Reminders" else "Continue") {
                        haptics.tap()
                        if (!last) go(pager.currentPage + 1)
                        else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else onFinish()
                    }
                    val press = remember { MutableInteractionSource() }
                    Text(if (last) "Maybe Later" else " ", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp).pressBounce(press, 0.92f).clip(GlassShapes.Capsule)
                            .clickable(press, null, enabled = last) { onFinish() }.padding(horizontal = 16.dp, vertical = 10.dp))
                }
            }
        }
    }
}

private val Copy = listOf(
    "Welcome to Lumen" to "Lumen turns your daily routines into calm, visual momentum: one gentle check-in at a time.",
    "Effortless check-ins" to "Tap + to create a habit with its own icon, colour and goal. Tap a day pill to fill the card with liquid progress, and drag the date lens to look back at any day.",
    "Living progress" to "Your habits' colours flow into waves, glass tubes, trend lines and layered areas. Swipe left or right on the graph to switch styles, and tune Graph Motion Speed in Settings.",
    "Stay on track" to "Get a gentle nudge at the time you choose, and mark a habit done right from the notification.",
)

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit) {
    val press = remember { MutableInteractionSource() }
    Box(
        Modifier.fillMaxWidth().height(52.dp).pressBounce(press, 0.96f).clip(GlassShapes.Capsule)
            .background(Brush.horizontalGradient(listOf(Color(0xFF2563EB), Sapphire)))
            .clickable(press, null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall) }
}

@Composable
private fun WelcomeArt() {
    val t = rememberInfiniteTransition(label = "breath")
    val b = t.animateFloat(0f, 1f, infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b")
    Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(200.dp).drawBehind {
            val r = size.minDimension / 2 * (0.8f + 0.2f * b.value)
            drawCircle(Brush.radialGradient(listOf(Sapphire.copy(alpha = 0.35f), Emerald.copy(alpha = 0.12f), Color.Transparent), center, r), r)
        })
        // Splash mark keeps its bird in the inner ~38% of the canvas; scale it up to the hero size.
        Image(painterResource(R.drawable.ic_splash_logo), contentDescription = "Lumen",
            modifier = Modifier.size(220.dp).graphicsLayer { val s = 1.4f * (1f + 0.03f * b.value); scaleX = s; scaleY = s })
    }
}

@Composable
private fun CheckInArt() {
    var filled by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(900); filled = (filled + 1) % 6 } }
    val shape = RoundedCornerShape(20.dp)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().liquidGlassSurface(shape).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).liquidGlassSurface(RoundedCornerShape(12.dp), tint = Emerald, shadow = false), Alignment.Center) {
                AnimatedHabitIcon("DirectionsRun", tint = Emerald, glow = Emerald, celebrate = filled)
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text("Morning run", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(if (filled >= 5) "Achieved" else "Daily · 30-day goal", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(Modifier.size(30.dp).clip(GlassShapes.Capsule).background(Sapphire), Alignment.Center) {
                Text("+", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Row(Modifier.fillMaxWidth().liquidGlassSurface(shape).padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("M", "T", "W", "T", "F").forEachIndexed { i, d ->
                val on = i < filled
                val c by animateColorAsState(if (on) Emerald else Color.Transparent, label = "pill$i")
                Box(Modifier.size(34.dp, 42.dp).clip(GlassShapes.Capsule).background(c)
                    .then(if (on) Modifier else Modifier.liquidGlassSurface(GlassShapes.Capsule, shadow = false)), Alignment.Center) {
                    Text(d, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        color = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun GraphArt() {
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
    Column(Modifier.fillMaxWidth().liquidGlassSurface(RoundedCornerShape(24.dp)).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        HorizonScene(
            background = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth().height(170.dp),
            bands = colors.map { WaveBand(it, 0.8f, 1f / 3) },
            graphStyle = style,
            history = history,
            ink = MaterialTheme.colorScheme.onSurface,
            accent = Sapphire,
        )
        Text(style.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun NotificationArt() {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().liquidGlassSurface(RoundedCornerShape(22.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0E1522)), contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.ic_splash_logo), null, Modifier.requiredSize(64.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text("Lumen · now", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
        Text("08:00 AM · Workout", fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
        Text("Have you finished Workout yet? Keep your streak alive.", style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Text("Mark Done", fontWeight = FontWeight.SemiBold, color = Sapphire, style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.clip(GlassShapes.Capsule).background(Sapphire.copy(alpha = 0.14f)).padding(horizontal = 14.dp, vertical = 7.dp))
    }
}
