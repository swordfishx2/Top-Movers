package com.example.ui.screener

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalMarketColors
import kotlin.math.abs

private val tokenBadgePalettes = listOf(
  Color(0xFF00ACC1) to Color(0xFF006064),
  Color(0xFF26A69A) to Color(0xFF004D40),
  Color(0xFF42A5F5) to Color(0xFF1565C0),
  Color(0xFF7E57C2) to Color(0xFF4527A0),
  Color(0xFFEC407A) to Color(0xFFAD1457),
  Color(0xFFFF7043) to Color(0xFFD84315),
  Color(0xFFF59E0B) to Color(0xFFB45309),
  Color(0xFF10B981) to Color(0xFF047857),
)

@Composable
fun CoinAvatar(
  baseAsset: String,
  iconUrl: String,
  modifier: Modifier = Modifier,
  size: Dp = 28.dp,
) {
  val marketColors = LocalMarketColors.current
  val context = LocalContext.current
  val request = remember(iconUrl) {
    ImageRequest.Builder(context)
      .data(iconUrl)
      .crossfade(true)
      .build()
  }

  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(size * 0.25f))
      .background(marketColors.textPrimary),
    contentAlignment = Alignment.Center,
  ) {
    SubcomposeAsyncImage(
      model = request,
      contentDescription = stringResource(R.string.cd_coin_icon, baseAsset),
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .fillMaxSize()
        .padding(2.dp)
        .clip(RoundedCornerShape(5.dp)),
      loading = {
        TokenMonogramFallback(baseAsset = baseAsset)
      },
      error = {
        TokenMonogramFallback(baseAsset = baseAsset)
      },
    )
  }
}

@Composable
private fun TokenMonogramFallback(baseAsset: String) {
  val marketColors = LocalMarketColors.current
  val palette = remember(baseAsset) {
    val index = abs(baseAsset.hashCode()) % tokenBadgePalettes.size
    tokenBadgePalettes[index]
  }
  val label = remember(baseAsset) {
    when {
      baseAsset.length <= 3 -> baseAsset
      else -> baseAsset.take(3)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        brush = Brush.linearGradient(
          colors = listOf(palette.first, palette.second),
        ),
        shape = RoundedCornerShape(5.dp),
      ),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      color = marketColors.textPrimary,
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = if (label.length >= 3) 8.5.sp else 10.sp,
      letterSpacing = (-0.3).sp,
      maxLines = 1,
    )
  }
}
