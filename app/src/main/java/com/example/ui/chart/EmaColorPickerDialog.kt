package com.example.ui.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.EmaSlotConfig
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.RobotoMonoFontFamily
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun EmaColorPickerDialog(
  emaLabel: String,
  period: Int,
  initialColorHex: Long,
  onConfirmColor: (Long) -> Unit,
  onDismiss: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  val initialHsv = remember(initialColorHex) { argbLongToHsv(initialColorHex) }
  var hue by remember(initialColorHex) { mutableFloatStateOf(initialHsv[0]) }
  var saturation by remember(initialColorHex) { mutableFloatStateOf(initialHsv[1]) }
  var brightness by remember(initialColorHex) { mutableFloatStateOf(initialHsv[2]) }
  var hexText by remember(initialColorHex) { mutableStateOf(formatRgbHex(initialColorHex)) }

  val currentColorHex = hsvToArgbLong(hue, saturation, brightness)
  val currentColor = Color(currentColorHex)

  fun applyColorHex(newHex: Long) {
    val normalized = EmaSlotConfig.normalizeOpaqueColorHex(newHex)
    val hsv = argbLongToHsv(normalized)
    hue = hsv[0]
    saturation = hsv[1]
    brightness = hsv[2]
    hexText = formatRgbHex(normalized)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = marketColors.headerBackground,
    titleContentColor = marketColors.textPrimary,
    textContentColor = marketColors.textPrimary,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Color de $emaLabel ($period)",
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = marketColors.textPrimary,
          )
          Text(
            text = "Elige cualquier tono o escribe el código HEX",
            fontFamily = InterFontFamily,
            fontSize = 11.5.sp,
            color = marketColors.textSecondary,
          )
        }
        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(currentColor)
            .border(2.dp, marketColors.textPrimary.copy(alpha = 0.85f), CircleShape),
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Live mini EMA preview strip on dark chart canvas
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(marketColors.background)
            .border(1.dp, marketColors.border, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp),
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val gridColor = Color(0xFF1F2D3A)
            drawLine(
              color = gridColor,
              start = Offset(0f, size.height * 0.5f),
              end = Offset(size.width, size.height * 0.5f),
              strokeWidth = 1f,
            )
            val points = listOf(0.72f, 0.62f, 0.68f, 0.45f, 0.52f, 0.30f, 0.36f, 0.20f)
            val path = Path()
            points.forEachIndexed { idx, frac ->
              val x = size.width * (idx.toFloat() / (points.size - 1))
              val y = size.height * frac
              if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
              path = path,
              color = currentColor,
              style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
          }
          Text(
            text = "EMA $period",
            color = currentColor,
            fontFamily = RobotoMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(top = 4.dp),
          )
        }

        // 2D Saturation × Brightness panel
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, marketColors.border, RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
              detectTapGestures { offset ->
                val s = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                val v = (1f - offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                saturation = s
                brightness = v
                hexText = formatRgbHex(hsvToArgbLong(hue, s, v))
              }
            }
            .pointerInput(Unit) {
              detectDragGestures { change, _ ->
                change.consume()
                val s = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                val v = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                saturation = s
                brightness = v
                hexText = formatRgbHex(hsvToArgbLong(hue, s, v))
              }
            }
            .testTag("ema_color_sv_panel"),
        ) {
          val pureHueColor = Color(hsvToArgbLong(hue, 1f, 1f))
          Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
              brush = Brush.horizontalGradient(
                colors = listOf(Color.White, pureHueColor),
              ),
            )
            drawRect(
              brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black),
              ),
            )
            val thumbCenter = Offset(
              x = (saturation * size.width).coerceIn(0f, size.width),
              y = ((1f - brightness) * size.height).coerceIn(0f, size.height),
            )
            drawCircle(
              color = Color.Black.copy(alpha = 0.65f),
              radius = 10.dp.toPx(),
              center = thumbCenter,
              style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
              color = Color.White,
              radius = 8.dp.toPx(),
              center = thumbCenter,
              style = Stroke(width = 2.2.dp.toPx()),
            )
            drawCircle(
              color = currentColor,
              radius = 6.dp.toPx(),
              center = thumbCenter,
            )
          }
        }

        // Full-spectrum 360° Hue bar
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .clip(RoundedCornerShape(13.dp))
            .border(1.dp, marketColors.border, RoundedCornerShape(13.dp))
            .pointerInput(Unit) {
              detectTapGestures { offset ->
                val h = ((offset.x / size.width.toFloat()).coerceIn(0f, 1f)) * 360f
                hue = h.coerceIn(0f, 359.9f)
                hexText = formatRgbHex(hsvToArgbLong(hue, saturation, brightness))
              }
            }
            .pointerInput(Unit) {
              detectDragGestures { change, _ ->
                change.consume()
                val h = ((change.position.x / size.width.toFloat()).coerceIn(0f, 1f)) * 360f
                hue = h.coerceIn(0f, 359.9f)
                hexText = formatRgbHex(hsvToArgbLong(hue, saturation, brightness))
              }
            }
            .testTag("ema_color_hue_bar"),
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
              brush = Brush.horizontalGradient(
                colors = listOf(
                  Color(0xFFFF0000),
                  Color(0xFFFFFF00),
                  Color(0xFF00FF00),
                  Color(0xFF00FFFF),
                  Color(0xFF0000FF),
                  Color(0xFFFF00FF),
                  Color(0xFFFF0000),
                ),
              ),
            )
            val thumbX = ((hue / 360f) * size.width).coerceIn(9.dp.toPx(), size.width - 9.dp.toPx())
            val center = Offset(thumbX, size.height * 0.5f)
            drawCircle(
              color = Color.Black.copy(alpha = 0.55f),
              radius = 10.dp.toPx(),
              center = center,
            )
            drawCircle(
              color = Color.White,
              radius = 8.5.dp.toPx(),
              center = center,
            )
            drawCircle(
              color = Color(hsvToArgbLong(hue, 1f, 1f)),
              radius = 6.dp.toPx(),
              center = center,
            )
          }
        }

        // Editable HEX field
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "HEX",
            color = marketColors.textSecondary,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
          )
          Row(
            modifier = Modifier
              .weight(1f)
              .height(36.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(marketColors.tabSurface)
              .border(1.dp, currentColor.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
              .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "#",
              color = marketColors.textMuted,
              fontFamily = RobotoMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 13.5.sp,
            )
            Spacer(modifier = Modifier.width(4.dp))
            BasicTextField(
              value = hexText,
              onValueChange = { raw ->
                val clean = raw
                  .uppercase(Locale.US)
                  .filter { it in '0'..'9' || it in 'A'..'F' }
                  .take(6)
                hexText = clean
                if (clean.length == 6) {
                  val parsedRgb = clean.toLongOrNull(16)
                  if (parsedRgb != null) {
                    val hsv = argbLongToHsv(0xFF000000L or parsedRgb)
                    hue = hsv[0]
                    saturation = hsv[1]
                    brightness = hsv[2]
                  }
                }
              },
              singleLine = true,
              cursorBrush = SolidColor(currentColor),
              textStyle = TextStyle(
                color = marketColors.textPrimary,
                fontFamily = RobotoMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                letterSpacing = 1.sp,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("ema_color_hex_input"),
            )
          }
        }

        // Quick 2-row palette (14 vibrant trading colors)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Colores rápidos",
            color = marketColors.textSecondary,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
          )
          EmaSlotConfig.quickColorSwatches.chunked(7).forEach { rowSwatches ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              rowSwatches.forEach { swatchHex ->
                val isSelected = currentColorHex == swatchHex
                val swatchColor = Color(swatchHex)
                Box(
                  modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(
                      width = if (isSelected) 2.5.dp else 1.dp,
                      color = if (isSelected) Color.White else marketColors.border,
                      shape = CircleShape,
                    )
                    .clickable { applyColorHex(swatchHex) }
                    .testTag("ema_quick_swatch_${formatRgbHex(swatchHex)}"),
                  contentAlignment = Alignment.Center,
                ) {
                  if (isSelected) {
                    val luminance = relativeLuminance(swatchHex)
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = "Color seleccionado",
                      tint = if (luminance > 0.6f) Color(0xFF071318) else Color.White,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirmColor(currentColorHex) },
        colors = ButtonDefaults.buttonColors(
          containerColor = currentColor,
          contentColor = if (relativeLuminance(currentColorHex) > 0.58f) Color(0xFF071318) else Color.White,
        ),
        modifier = Modifier.testTag("ema_color_confirm_button"),
      ) {
        Text(
          text = "Aplicar",
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(
          text = stringResource(R.string.cancel),
          color = marketColors.textSecondary,
          fontFamily = InterFontFamily,
        )
      }
    },
  )
}

internal fun hsvToArgbLong(hueDeg: Float, saturation: Float, value: Float): Long {
  val h = ((hueDeg % 360f) + 360f) % 360f
  val s = saturation.coerceIn(0f, 1f)
  val v = value.coerceIn(0f, 1f)
  val c = v * s
  val x = c * (1f - abs((h / 60f) % 2f - 1f))
  val m = v - c
  val (r1, g1, b1) = when {
    h < 60f -> Triple(c, x, 0f)
    h < 120f -> Triple(x, c, 0f)
    h < 180f -> Triple(0f, c, x)
    h < 240f -> Triple(0f, x, c)
    h < 300f -> Triple(x, 0f, c)
    else -> Triple(c, 0f, x)
  }
  val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
  val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
  val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
  return 0xFF000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
}

internal fun argbLongToHsv(colorHex: Long): FloatArray {
  val r = ((colorHex shr 16) and 0xFFL).toFloat() / 255f
  val g = ((colorHex shr 8) and 0xFFL).toFloat() / 255f
  val b = (colorHex and 0xFFL).toFloat() / 255f
  val max = maxOf(r, g, b)
  val min = minOf(r, g, b)
  val delta = max - min
  val h = when {
    delta < 1e-6f -> 0f
    max == r -> 60f * (((g - b) / delta) % 6f)
    max == g -> 60f * (((b - r) / delta) + 2f)
    else -> 60f * (((r - g) / delta) + 4f)
  }.let { if (it < 0f) it + 360f else it }
  val s = if (max < 1e-6f) 0f else delta / max
  return floatArrayOf(h, s, max)
}

internal fun formatRgbHex(colorHex: Long): String {
  val rgb = colorHex and 0x00FFFFFFL
  return String.format(Locale.US, "%06X", rgb)
}

private fun relativeLuminance(colorHex: Long): Float {
  val r = ((colorHex shr 16) and 0xFFL).toFloat() / 255f
  val g = ((colorHex shr 8) and 0xFFL).toFloat() / 255f
  val b = (colorHex and 0xFFL).toFloat() / 255f
  return 0.299f * r + 0.587f * g + 0.114f * b
}
