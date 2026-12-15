package com.gnort67.calendarpro.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * Công tắc kiểu kính (frosted): track bán trong suốt có viền sáng và vệt sáng phía trên, núm nảy theo lò xo.
 * Nằm trên thẻ đặc nên chỉ mô phỏng vẻ ngoài của kính; blur thật chỉ có ở phần tử nổi phía trên nội dung cuộn.
 */
@Composable
fun GlassSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val x by animateDpAsState(
        if (checked) 24.dp else 0.dp, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "thumb"
    )
    val track by animateColorAsState(if (checked) cs.primary.copy(alpha = 0.88f) else cs.onSurface.copy(alpha = 0.14f), label = "track")
    val thumb by animateColorAsState(if (checked) cs.onPrimary else cs.onSurfaceVariant, label = "thumb-color")
    val edge = if (checked) Color.White.copy(alpha = 0.28f) else cs.outline.copy(alpha = 0.55f)
    Box(
        modifier.size(width = 56.dp, height = 32.dp).clip(CircleShape).background(track)
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.Transparent)))
            .border(1.dp, edge, CircleShape)
            .toggleable(value = checked, role = Role.Switch, onValueChange = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            }),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(Modifier.padding(start = 4.dp).offset(x = x).size(24.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(thumb))
    }
}
