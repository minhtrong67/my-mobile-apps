package com.minhtrong67.wallie

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.PI
import kotlin.math.sin

@Composable
private fun Reveal(show: Boolean, i: Int, content: @Composable () -> Unit) {
    AnimatedVisibility(show, enter = fadeIn(tween(500, 100 * i)) + slideInVertically(tween(650, 100 * i, easing = FastOutSlowInEasing)) { it / 3 }) { content() }
}

/** Một "bong bóng" M3E: hình nền lớn + hình nhỏ bên trong quay chậm, nhún nhẹ. */
@Composable
private fun ShapeBubble(
    size: Dp, outer: Shape, outerColor: Color, inner: Shape, innerColor: Color, t: State<Float>,
    phase: Float, spin: Float, modifier: Modifier = Modifier, innerFraction: Float = .56f, content: @Composable BoxScope.() -> Unit = {},
) {
    Box(modifier.size(size).graphicsLayer { translationY = sin((t.value + phase) * 2f * PI.toFloat()) * 8.dp.toPx() }, Alignment.Center) {
        Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = -t.value * 360f * spin * .5f }.clip(outer).background(outerColor))
        Box(Modifier.fillMaxSize(innerFraction).graphicsLayer { rotationZ = t.value * 360f * spin }.clip(inner).background(innerColor))
        content()
    }
}

@Composable
fun LoginScreen(vm: AppViewModel) {
    val s = LocalS.current
    val act = LocalContext.current as Activity
    val cs = MaterialTheme.colorScheme
    val signing by vm.signingIn.collectAsStateWithLifecycle()
    val signInError by vm.signInError.collectAsStateWithLifecycle()
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show = true }
    val t = rememberInfiniteTransition(label = "login").animateFloat(0f, 1f, infiniteRepeatable(tween(30000, easing = LinearEasing)), label = "t")

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(cs.primaryContainer.copy(alpha = .75f), cs.background)))) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
            // Bộ sưu tập hình khối M3E
            val k = (LocalConfiguration.current.screenHeightDp / 800f).coerceIn(.62f, 1f)   // màn hình thấp → thu nhỏ bộ sưu tập
            Reveal(show, 0) {
                Box(Modifier.fillMaxWidth().height(340.dp * k)) {
                    ShapeBubble(200.dp * k, ScallopShape(12, .07f), cs.secondaryContainer, ScallopShape(8, .24f), cs.primary, t, 0f, 1f, Modifier.align(Alignment.TopEnd).offset(x = 16.dp)) {
                        Icon(AppIcons.Wallpaper, null, Modifier.size(52.dp), tint = cs.onPrimary)
                    }
                    ShapeBubble(128.dp * k, CircleShape, cs.primaryContainer, PolyShape(5, .55f), cs.tertiary, t, .3f, -1f, Modifier.align(Alignment.CenterStart).offset(y = 6.dp))
                    ShapeBubble(104.dp * k, ScallopShape(9, .08f), cs.tertiaryContainer, RoundedCornerShape(50), cs.primary, t, .6f, .6f, Modifier.align(Alignment.BottomCenter).offset(x = 28.dp), innerFraction = .5f)
                    ShapeBubble(60.dp * k, ScallopShape(8, .22f), cs.tertiary, CircleShape, cs.tertiaryContainer, t, .15f, 1.4f, Modifier.align(Alignment.TopStart).offset(x = 28.dp, y = 12.dp), innerFraction = .3f)
                    ShapeBubble(44.dp * k, PolyShape(5, .5f), cs.secondary, CircleShape, cs.secondaryContainer, t, .8f, -1f, Modifier.align(Alignment.BottomStart).offset(x = 20.dp, y = (-8).dp), innerFraction = .3f)
                }
            }
            Spacer(Modifier.weight(1f))
            Reveal(show, 1) { Text("Wallie", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.ExtraBold, color = cs.onSurface) }
            Reveal(show, 2) { Text(s.loginTagline, style = MaterialTheme.typography.titleMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)) }
            Reveal(show, 3) {
                Button(
                    onClick = { vm.signInGoogle(act) }, enabled = vm.firebaseAvailable && !signing,
                    modifier = Modifier.fillMaxWidth().height(64.dp), shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                ) {
                    if (signing) { LoadingIndicator(Modifier.size(30.dp)); Spacer(Modifier.width(12.dp)); Text(s.signingIn, style = MaterialTheme.typography.titleMedium) }
                    else {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(Color.White), Alignment.Center) { Text("G", fontWeight = FontWeight.Black, color = Color(0xFF4285F4)) }
                        Spacer(Modifier.width(12.dp)); Text(s.loginGoogle, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            if (signInError) Text(s.signInFailed, style = MaterialTheme.typography.bodyMedium, color = cs.error, modifier = Modifier.padding(top = 12.dp))
            if (!vm.firebaseAvailable) Text(s.noFirebase, style = MaterialTheme.typography.bodySmall, color = cs.error, modifier = Modifier.padding(top = 8.dp))
            Reveal(show, 4) { Box(Modifier.fillMaxWidth(), Alignment.Center) { TextButton({ vm.signInDemo() }, enabled = !signing) { Text(s.guestDemo) } } }
        }
    }
}
