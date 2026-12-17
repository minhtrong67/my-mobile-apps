package com.minhtrong67.wallie

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

/** Một lựa chọn tỉ lệ khung cắt. [ratio] = cao / rộng (ảnh dọc nên luôn > 1); [note] = dùng cho loại máy nào. */
data class CropRatio(val label: String, val ratio: Float, val note: String)

/** Chỉ số tỉ lệ mặc định: 9:19.5 – tỉ lệ smartphone phổ biến nhất; lệch vài % với máy khác thì hệ thống tự cắt mép khi đặt hình nền. */
const val DEFAULT_CROP = 2

/** Bảng tỉ lệ wallpaper phổ biến (độ phân giải tham khảo ở phần ghi chú). */
fun cropRatios(s: S): List<CropRatio> = listOf(
    CropRatio("9:16", 16f / 9, if (s.vi) "1080 × 1920 · Điện thoại đời cũ" else "1080 × 1920 · Older phones"),
    CropRatio("9:18", 18f / 9, if (s.vi) "1080 × 2160 · Điện thoại" else "1080 × 2160 · Phones"),
    CropRatio("9:19.5", 19.5f / 9, if (s.vi) "1080 × 2340 · Smartphone phổ biến" else "1080 × 2340 · Most common smartphones"),
    CropRatio("9:20", 20f / 9, if (s.vi) "1080 × 2400 · Màn hình dài" else "1080 × 2400 · Tall screens"),
    CropRatio("9:21", 21f / 9, if (s.vi) "1080 × 2520 · Một số điện thoại mới" else "1080 × 2520 · Some newer phones"),
)

/** Khung cắt đặt giữa vùng hiển thị, đúng tỉ lệ [ratio], chừa lề [pad]. */
private fun frameRect(size: Size, ratio: Float, pad: Float): Rect {
    val aw = size.width - 2 * pad
    val ah = size.height - 2 * pad
    var fw = aw
    var fh = fw * ratio
    if (fh > ah) { fh = ah; fw = fh / ratio }
    val l = (size.width - fw) / 2
    val t = (size.height - fh) / 2
    return Rect(l, t, l + fw, t + fh)
}

/** Tỉ lệ phóng nhỏ nhất để ảnh luôn phủ kín khung. */
private fun minScale(frame: Rect, bw: Int, bh: Int) = max(frame.width / bw, frame.height / bh)

/** Giữ ảnh luôn phủ kín khung cắt (không lộ khoảng trống). [o] là độ lệch tâm ảnh so với tâm khung. */
private fun clampOffset(o: Offset, frame: Rect, bw: Int, bh: Int, zoom: Float): Offset {
    val scale = minScale(frame, bw, bh) * zoom
    val mx = ((bw * scale - frame.width) / 2).coerceAtLeast(0f)
    val my = ((bh * scale - frame.height) / 2).coerceAtLeast(0f)
    return Offset(o.x.coerceIn(-mx, mx), o.y.coerceIn(-my, my))
}

private const val MAX_ZOOM = 6f
private const val OUT_MAX_SIDE = 2560   // đủ giữ nguyên 1080 × 2520 (9:21)

/**
 * Màn hình cắt ảnh toàn màn hình: khung cố định đúng tỉ lệ đã chọn, kéo / chụm để chọn vùng.
 * Kết quả là một file JPEG trong cache (đã đúng tỉ lệ, cạnh dài tối đa 2400px) → gửi thẳng lên mà không phải nén lại.
 */
@Composable
fun CropScreen(source: Uri, onCancel: () -> Unit, onDone: (Uri) -> Unit) {
    val s = LocalS.current
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val ratios: List<CropRatio> = remember(s) { cropRatios(s) }
    var ri by remember { mutableIntStateOf(DEFAULT_CROP) }
    var bmp by remember(source) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(source) { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var off by remember { mutableStateOf(Offset.Zero) }
    var area by remember { mutableStateOf(Size.Zero) }
    val padPx = with(density) { 20.dp.toPx() }

    LaunchedEffect(source) {
        bmp = withContext(Dispatchers.IO) { runCatching { Img.decode(ctx, source, 2560) }.getOrNull() }
        if (bmp == null) failed = true
    }
    val image = remember(bmp) { bmp?.asImageBitmap() }
    BackHandler(enabled = !saving, onBack = onCancel)

    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onCancel, enabled = !saving) { Icon(AppIcons.Close, s.close, tint = Color.White) }
            Text(s.cropTitle, style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.weight(1f))
        }

        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            if (failed) Text(s.cropFailed, color = Color.White)
            else if (image == null) LoadingIndicator(Modifier.size(56.dp))
            else Canvas(
                Modifier.fillMaxSize().onSizeChanged { area = it.toSize() }
                    .pointerInput(ri, image) {
                        detectTransformGestures { centroid, pan, gestureZoom, _ ->
                            val frame = frameRect(Size(size.width.toFloat(), size.height.toFloat()), ratios[ri].ratio, padPx)
                            val nz = (zoom * gestureZoom).coerceIn(1f, MAX_ZOOM)
                            val k = nz / zoom
                            // phóng to quanh điểm giữa hai ngón tay: điểm dưới ngón tay đứng yên
                            val newCenter = centroid + (frame.center + off - centroid) * k + pan
                            zoom = nz
                            off = clampOffset(newCenter - frame.center, frame, image.width, image.height, nz)
                        }
                    },
            ) {
                val frame = frameRect(size, ratios[ri].ratio, padPx)
                val scale = minScale(frame, image.width, image.height) * zoom
                val dw = image.width * scale
                val dh = image.height * scale
                val left = frame.center.x + off.x - dw / 2
                val top = frame.center.y + off.y - dh / 2
                drawImage(image, dstOffset = IntOffset(left.roundToInt(), top.roundToInt()), dstSize = IntSize(dw.roundToInt(), dh.roundToInt()), filterQuality = FilterQuality.Medium)

                // làm tối phần nằm ngoài khung cắt
                val dim = Color.Black.copy(alpha = .62f)
                drawRect(dim, Offset.Zero, Size(size.width, frame.top))
                drawRect(dim, Offset(0f, frame.bottom), Size(size.width, size.height - frame.bottom))
                drawRect(dim, Offset(0f, frame.top), Size(frame.left, frame.height))
                drawRect(dim, Offset(frame.right, frame.top), Size(size.width - frame.right, frame.height))
                // lưới 1/3 + viền khung
                val grid = Color.White.copy(alpha = .35f)
                val sw = 1.dp.toPx()
                for (i in 1..2) {
                    val x = frame.left + frame.width * i / 3
                    val y = frame.top + frame.height * i / 3
                    drawLine(grid, Offset(x, frame.top), Offset(x, frame.bottom), sw)
                    drawLine(grid, Offset(frame.left, y), Offset(frame.right, y), sw)
                }
                drawRect(Color.White, frame.topLeft, frame.size, style = Stroke(2.dp.toPx()))
            }
        }

        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(s.cropHint, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = .7f), modifier = Modifier.align(Alignment.CenterHorizontally))
            Text(ratios[ri].note, style = MaterialTheme.typography.labelLarge, color = Color.White, modifier = Modifier.align(Alignment.CenterHorizontally))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ratios.forEachIndexed { i, r ->
                    FilterChip(ri == i, { ri = i; zoom = 1f; off = Offset.Zero }, { Text(r.label) }, enabled = !saving)
                }
            }
            if (saving) Box(Modifier.fillMaxWidth().height(56.dp), Alignment.Center) { LoadingIndicator(Modifier.size(40.dp)) }
            else Button(
                onClick = {
                    val b = bmp ?: return@Button
                    // chốt trạng thái hiện tại rồi cắt ở luồng nền (ảnh lớn, không làm đơ giao diện)
                    val frame = frameRect(area, ratios[ri].ratio, padPx)
                    val z = zoom
                    val o = off
                    saving = true
                    scope.launch {
                        val out = withContext(Dispatchers.Default) {
                            runCatching {
                                val scale = minScale(frame, b.width, b.height) * z
                                val left = frame.center.x + o.x - b.width * scale / 2
                                val top = frame.center.y + o.y - b.height * scale / 2
                                val sx = ((frame.left - left) / scale).roundToInt().coerceIn(0, b.width - 1)
                                val sy = ((frame.top - top) / scale).roundToInt().coerceIn(0, b.height - 1)
                                val sw = (frame.width / scale).roundToInt().coerceIn(1, b.width - sx)
                                val sh = (frame.height / scale).roundToInt().coerceIn(1, b.height - sy)
                                var cropped = Bitmap.createBitmap(b, sx, sy, sw, sh)
                                val longest = max(sw, sh)
                                if (longest > OUT_MAX_SIDE) {
                                    val k = OUT_MAX_SIDE.toFloat() / longest
                                    cropped = Bitmap.createScaledBitmap(cropped, (sw * k).roundToInt().coerceAtLeast(1), (sh * k).roundToInt().coerceAtLeast(1), true)
                                }
                                Img.saveCrop(ctx, cropped)
                            }.getOrNull()
                        }
                        saving = false
                        if (out != null) onDone(out) else failed = true
                    }
                },
                enabled = image != null && !failed, modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Icon(AppIcons.Check, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text(s.cropDone)
            }
        }
    }
}
