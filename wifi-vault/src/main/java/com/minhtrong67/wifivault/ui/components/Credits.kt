package com.minhtrong67.wifivault.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.ui.theme.CookieShape

const val AUTHOR = "minhtrong67"
const val AI = "Claude Sonnet 5.6"

/** Một dòng gọn ghi công tác giả + AI hỗ trợ (màn hình đăng nhập) */
@Composable
fun CreditsCompact(modifier: Modifier = Modifier) {
    val s = MaterialTheme.colorScheme
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.credits_author), style = MaterialTheme.typography.labelMedium, color = s.onSurfaceVariant)
        Text(
            AUTHOR, style = MaterialTheme.typography.labelMedium, color = s.onPrimaryContainer,
            modifier = Modifier.clip(CircleShape).background(s.primaryContainer).padding(horizontal = 10.dp, vertical = 3.dp),
        )
        Text("·", color = s.onSurfaceVariant)
        Text(stringResource(R.string.credits_built_with), style = MaterialTheme.typography.labelMedium, color = s.onSurfaceVariant)
        Row(
            Modifier.clip(CircleShape).background(s.tertiaryContainer).padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.AutoAwesome, null, tint = s.onTertiaryContainer, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
            Text(AI, style = MaterialTheme.typography.labelMedium, color = s.onTertiaryContainer)
        }
    }
}

/** Mục Giới thiệu trong Cài đặt: logo, tên app, mô tả ngắn, tác giả và AI hỗ trợ */
@Composable
fun AboutCard(modifier: Modifier = Modifier) {
    val s = MaterialTheme.colorScheme
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = s.surfaceContainerLow) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(88.dp).clip(RoundedCornerShape(26.dp))) {
                // Icon adaptive: phóng 1.5 lần để lấy đúng vùng hiển thị như ngoài màn hình chính
                Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.fillMaxSize().scale(1.5f))
                Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize().scale(1.5f))
            }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.about_desc), style = MaterialTheme.typography.bodyMedium, color = s.onSurfaceVariant, textAlign = TextAlign.Center)
            HorizontalDivider(Modifier.padding(vertical = 16.dp), color = s.outlineVariant)
            listOf(R.string.credits_author to AUTHOR, R.string.credits_built_with to AI).forEach { (label, value) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = s.onSurfaceVariant)
                    Text(value, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}
