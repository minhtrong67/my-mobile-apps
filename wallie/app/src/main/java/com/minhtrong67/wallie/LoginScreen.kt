package com.minhtrong67.wallie

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.PI
import kotlin.math.sin

@Composable
private fun Reveal(show: Boolean, i: Int, content: @Composable () -> Unit) {
    AnimatedVisibility(show, enter = fadeIn(tween(500, 110 * i)) + slideInVertically(tween(650, 110 * i, easing = FastOutSlowInEasing)) { it / 3 }) { content() }
}

/** Nền cực quang chuyển động: 3 vệt màu lấy từ theme, trôi chậm. */
@Composable
private fun Aurora() {
    val cs = MaterialTheme.colorScheme
    val t by rememberInfiniteTransition(label = "aurora").animateFloat(0f, 1f, infiniteRepeatable(tween(16000, easing = LinearEasing)), label = "t")
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(cs.primaryContainer.copy(alpha = .55f), cs.background)))
        fun blob(color: Color, cx: Float, cy: Float, r: Float, ph: Float) {
            val a = (t + ph) * 2f * PI.toFloat()
            val c = Offset(size.width * (cx + .14f * sin(a)), size.height * (cy + .07f * sin(a * 2f + ph)))
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = .50f), Color.Transparent), c, r), r, c)
        }
        val big = size.maxDimension
        blob(cs.primary, .2f, .12f, big * .5f, 0f)
        blob(cs.tertiary, .9f, .35f, big * .45f, .4f)
        blob(cs.secondary, .25f, .8f, big * .5f, .7f)
    }
}

@Composable
private fun PhoneCard(x: Dp, rot: Float, phase: Float, colors: List<Color>, t: State<Float>, w: Dp, h: Dp) {
    Surface(
        Modifier.size(w, h).graphicsLayer {
            translationX = x.toPx(); translationY = sin((t.value + phase) * 2f * PI.toFloat()) * 9.dp.toPx(); rotationZ = rot
        },
        shape = RoundedCornerShape(26.dp), shadowElevation = 12.dp, color = Color.Transparent,
    ) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(colors))) {
            Canvas(Modifier.fillMaxSize()) {
                val wd = size.width; val ht = size.height
                drawCircle(Color.White.copy(alpha = .92f), wd * .11f, Offset(wd * .72f, ht * .2f))
                val back = Path().apply { moveTo(0f, ht); lineTo(0f, ht * .62f); lineTo(wd * .28f, ht * .46f); lineTo(wd * .6f, ht * .7f); lineTo(wd, ht * .55f); lineTo(wd, ht); close() }
                drawPath(back, Color.White.copy(alpha = .35f))
                val front = Path().apply { moveTo(0f, ht); lineTo(0f, ht * .76f); lineTo(wd * .34f, ht * .58f); lineTo(wd * .62f, ht * .78f); lineTo(wd * .78f, ht * .68f); lineTo(wd, ht * .82f); lineTo(wd, ht); close() }
                drawPath(front, Color.White.copy(alpha = .85f))
            }
        }
    }
}

@Composable
private fun FloatingCards() {
    val cs = MaterialTheme.colorScheme
    val t = rememberInfiniteTransition(label = "cards").animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "t")
    Box(Modifier.fillMaxWidth().height(250.dp), Alignment.Center) {
        PhoneCard((-92).dp, -12f, 0f, listOf(cs.tertiary, cs.primary), t, 104.dp, 190.dp)
        PhoneCard(92.dp, 12f, .33f, listOf(cs.secondary, cs.tertiary), t, 104.dp, 190.dp)
        PhoneCard(0.dp, 0f, .66f, listOf(cs.primary, cs.tertiary), t, 124.dp, 226.dp)
    }
}

@Composable
private fun Pill(icon: ImageVector, text: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .85f), border = glassBorder()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(text, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(vm: AppViewModel) {
    val s = LocalS.current
    val act = LocalContext.current as Activity
    val cs = MaterialTheme.colorScheme
    val signing by vm.signingIn.collectAsStateWithLifecycle()
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show = true }

    Box(Modifier.fillMaxSize()) {
        Aurora()
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(.5f))
            Reveal(show, 0) { FloatingCards() }
            Spacer(Modifier.height(16.dp))
            Reveal(show, 1) {
                Text("Wallie", style = MaterialTheme.typography.displayLarge.copy(brush = Brush.linearGradient(listOf(cs.primary, cs.tertiary)), fontWeight = FontWeight.ExtraBold))
            }
            Reveal(show, 2) { Text(s.loginTagline, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp)) }
            Spacer(Modifier.height(18.dp))
            Reveal(show, 3) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(Icons.Rounded.PhoneAndroid, s.loginFeature1); Pill(Icons.Rounded.FlashOn, s.loginFeature2); Pill(Icons.Rounded.Verified, s.loginFeature3)
                }
            }
            Spacer(Modifier.weight(1f))
            Reveal(show, 4) {
                Button(
                    onClick = { vm.signInGoogle(act) }, enabled = vm.firebaseAvailable && !signing,
                    modifier = Modifier.fillMaxWidth().height(60.dp), shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF1F1F1F), disabledContainerColor = Color.White.copy(alpha = .7f), disabledContentColor = Color(0xFF1F1F1F)),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                ) {
                    if (signing) { LoadingIndicator(Modifier.size(28.dp)); Spacer(Modifier.width(12.dp)); Text(s.signingIn, style = MaterialTheme.typography.titleMedium) }
                    else {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFF1F3F4)), Alignment.Center) { Text("G", fontWeight = FontWeight.Black, color = Color(0xFF4285F4)) }
                        Spacer(Modifier.width(12.dp)); Text(s.loginGoogle, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            if (!vm.firebaseAvailable) Text(s.noFirebase, style = MaterialTheme.typography.bodySmall, color = cs.error, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            Reveal(show, 5) { TextButton({ vm.signInDemo() }, enabled = !signing) { Text(s.guestDemo) } }
            Reveal(show, 6) { Text(s.loginFooter, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant) }
        }
    }
}
