package com.example.ui.screener

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ChangeSortMode
import com.example.data.model.ChangeWindow
import com.example.data.model.MarketCoin
import com.example.data.model.RankingMode
import com.example.data.model.SortColumn
import com.example.data.model.VolumeFilterMode
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.RobotoMonoFontFamily

@Composable
fun ScreenerTopMenuBar(
  rankingMode: RankingMode,
  volumeFilter: VolumeFilterMode,
  isRefreshing: Boolean,
  favoritesOnly: Boolean,
  lastUpdatedTime: String,
  onSelectRankingMode: (RankingMode) -> Unit,
  onSelectVolumeFilter: (VolumeFilterMode) -> Unit,
  onToggleFavoritesOnly: () -> Unit,
  onRefreshClick: () -> Unit,
  onRotateToLandscape: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(marketColors.headerBackground),
  ) {
    // Row 1: Live Status + Relocated Clock Badge on Left | Circular Favorites & Refresh on Right
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier
          .clip(CircleShape)
          .background(marketColors.tabSurface)
          .border(1.dp, marketColors.border, CircleShape)
          .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(marketColors.gainPill),
        )
        Text(
          text = stringResource(R.string.header_title_bitunix),
          color = marketColors.textPrimary,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp,
          maxLines = 1,
        )
        Box(
          modifier = Modifier
            .width(1.dp)
            .height(11.dp)
            .background(marketColors.border),
        )
        Icon(
          imageVector = Icons.Rounded.Schedule,
          contentDescription = null,
          tint = marketColors.accentCyan,
          modifier = Modifier.size(13.dp),
        )
        Text(
          text = if (lastUpdatedTime.isNotEmpty()) lastUpdatedTime else stringResource(R.string.status_live),
          color = marketColors.textPrimary,
          fontFamily = RobotoMonoFontFamily,
          fontWeight = FontWeight.Medium,
          fontSize = 11.sp,
          maxLines = 1,
          modifier = Modifier.testTag("header_clock_text"),
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (favoritesOnly) marketColors.starGold.copy(alpha = 0.18f) else marketColors.tabSurface)
            .border(
              1.dp,
              if (favoritesOnly) marketColors.starGold else marketColors.border,
              CircleShape,
            )
            .clickable { onToggleFavoritesOnly() }
            .testTag("top_favorites_filter_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (favoritesOnly) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = stringResource(R.string.cd_toggle_favorites),
            tint = if (favoritesOnly) marketColors.starGold else marketColors.textSecondary,
            modifier = Modifier.size(17.dp),
          )
        }

        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(marketColors.tabSurface)
            .border(1.dp, marketColors.border, CircleShape)
            .clickable { onRotateToLandscape() }
            .testTag("rotate_to_landscape_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.ScreenRotation,
            contentDescription = stringResource(R.string.cd_rotate_landscape),
            tint = marketColors.accentCyan,
            modifier = Modifier.size(16.dp),
          )
        }

        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(marketColors.tabSurface)
            .border(1.dp, marketColors.border, CircleShape)
            .clickable { onRefreshClick() }
            .testTag("refresh_button"),
          contentAlignment = Alignment.Center,
        ) {
          if (isRefreshing) {
            CircularProgressIndicator(
              modifier = Modifier.size(15.dp),
              strokeWidth = 2.dp,
              color = marketColors.accentCyan,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.cd_refresh),
              tint = marketColors.textSecondary,
              modifier = Modifier.size(17.dp),
            )
          }
        }
      }
    }

    // Row 2: Pro Exchange 2-way Segmented Control — [Ganadores | Perdedores]
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      RankingModeSegmentedBar(
        rankingMode = rankingMode,
        onSelectRankingMode = onSelectRankingMode,
        compact = false,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    // Row 3: Pro Exchange 3-way Volume Filter Bar — [Vol. 1M+ | Bajo 1M | Todas]
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 10.dp, end = 10.dp, top = 0.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      VolumeFilterSegmentedBar(
        volumeFilter = volumeFilter,
        onSelectVolumeFilter = onSelectVolumeFilter,
        compact = false,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    HorizontalDivider(color = marketColors.divider, thickness = 0.8.dp)
  }
}

@Composable
fun CompactLandscapeScreenerHeader(
  rankingMode: RankingMode,
  volumeFilter: VolumeFilterMode,
  isRefreshing: Boolean,
  favoritesOnly: Boolean,
  onSelectRankingMode: (RankingMode) -> Unit,
  onSelectVolumeFilter: (VolumeFilterMode) -> Unit,
  onToggleFavoritesOnly: () -> Unit,
  onRefreshClick: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(marketColors.headerBackground),
  ) {
    // Row 1: [Ganadores | Perdedores] + Star & Refresh
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 6.dp, end = 6.dp, top = 5.dp, bottom = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      RankingModeSegmentedBar(
        rankingMode = rankingMode,
        onSelectRankingMode = onSelectRankingMode,
        compact = true,
        modifier = Modifier.weight(1f),
      )

      Spacer(modifier = Modifier.width(6.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Box(
          modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(if (favoritesOnly) marketColors.starGold.copy(alpha = 0.18f) else marketColors.tabSurface)
            .border(
              1.dp,
              if (favoritesOnly) marketColors.starGold else marketColors.border,
              CircleShape,
            )
            .clickable { onToggleFavoritesOnly() }
            .testTag("top_favorites_filter_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (favoritesOnly) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = stringResource(R.string.cd_toggle_favorites),
            tint = if (favoritesOnly) marketColors.starGold else marketColors.textSecondary,
            modifier = Modifier.size(14.dp),
          )
        }

        Box(
          modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(marketColors.tabSurface)
            .border(1.dp, marketColors.border, CircleShape)
            .clickable { onRefreshClick() }
            .testTag("refresh_button"),
          contentAlignment = Alignment.Center,
        ) {
          if (isRefreshing) {
            CircularProgressIndicator(
              modifier = Modifier.size(12.dp),
              strokeWidth = 1.8.dp,
              color = marketColors.accentCyan,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.cd_refresh),
              tint = marketColors.textSecondary,
              modifier = Modifier.size(14.dp),
            )
          }
        }
      }
    }

    // Row 2: Compact 3-way Volume Filter Pill — [Todas | > 1M | < 1M]
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 6.dp, end = 6.dp, top = 1.dp, bottom = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      VolumeFilterSegmentedBar(
        volumeFilter = volumeFilter,
        onSelectVolumeFilter = onSelectVolumeFilter,
        compact = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    HorizontalDivider(color = marketColors.divider, thickness = 0.8.dp)
  }
}

@Composable
private fun RankingModeSegmentedBar(
  rankingMode: RankingMode,
  onSelectRankingMode: (RankingMode) -> Unit,
  compact: Boolean,
  modifier: Modifier = Modifier,
) {
  val marketColors = LocalMarketColors.current
  val outerShape = RoundedCornerShape(if (compact) 8.dp else 10.dp)
  val innerShape = RoundedCornerShape(if (compact) 6.dp else 8.dp)
  val options = listOf(
    Triple(RankingMode.GAINERS, stringResource(R.string.ranking_gainers), Icons.AutoMirrored.Rounded.TrendingUp),
    Triple(RankingMode.LOSERS, stringResource(R.string.ranking_losers), Icons.AutoMirrored.Rounded.TrendingDown),
  )

  Row(
    modifier = modifier
      .clip(outerShape)
      .background(marketColors.background.copy(alpha = 0.72f))
      .border(1.dp, marketColors.border.copy(alpha = 0.9f), outerShape)
      .padding(if (compact) 2.dp else 3.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp),
  ) {
    options.forEach { (mode, label, icon) ->
      val selected = rankingMode == mode
      val accentColor = if (mode == RankingMode.GAINERS) marketColors.gainPill else marketColors.lossPill
      val tag = if (mode == RankingMode.GAINERS) "ranking_gainers_pill" else "ranking_losers_pill"

      val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.88f) else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "rank_border_$tag",
      )
      val iconColor by animateColorAsState(
        targetValue = if (selected) accentColor else marketColors.textSecondary,
        animationSpec = tween(durationMillis = 180),
        label = "rank_icon_$tag",
      )
      val activeBrush = Brush.verticalGradient(
        colors = listOf(
          accentColor.copy(alpha = 0.25f),
          accentColor.copy(alpha = 0.09f),
        ),
      )

      Box(
        modifier = Modifier
          .weight(1f)
          .clip(innerShape)
          .then(
            if (selected) {
              Modifier.background(activeBrush, innerShape)
            } else {
              Modifier.background(Color.Transparent, innerShape)
            },
          )
          .border(1.dp, borderColor, innerShape)
          .clickable { onSelectRankingMode(mode) }
          .padding(
            horizontal = if (compact) 4.dp else 10.dp,
            vertical = if (compact) 4.dp else 7.dp,
          )
          .testTag(tag),
        contentAlignment = Alignment.Center,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp),
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(if (compact) 12.dp else 15.dp),
          )
          Text(
            text = label,
            color = if (selected) marketColors.textPrimary else marketColors.textSecondary,
            fontFamily = InterFontFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = if (compact) 10.5.sp else 13.sp,
            letterSpacing = 0.2.sp,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun VolumeFilterSegmentedBar(
  volumeFilter: VolumeFilterMode,
  onSelectVolumeFilter: (VolumeFilterMode) -> Unit,
  compact: Boolean,
  modifier: Modifier = Modifier,
) {
  val marketColors = LocalMarketColors.current
  val options = listOf(
    Triple(VolumeFilterMode.OVER_1M, stringResource(R.string.volume_filter_over_1m), Icons.Rounded.Equalizer),
    Triple(VolumeFilterMode.UNDER_1M, stringResource(R.string.volume_filter_under_1m), Icons.Rounded.BubbleChart),
    Triple(VolumeFilterMode.ALL, stringResource(R.string.volume_filter_all), Icons.Rounded.GridView),
  )
  val outerShape = RoundedCornerShape(if (compact) 8.dp else 10.dp)
  val innerShape = RoundedCornerShape(if (compact) 6.dp else 8.dp)

  Row(
    modifier = modifier
      .clip(outerShape)
      .background(marketColors.background.copy(alpha = 0.72f))
      .border(1.dp, marketColors.border.copy(alpha = 0.9f), outerShape)
      .padding(if (compact) 2.dp else 3.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    options.forEachIndexed { index, (mode, label, icon) ->
      val selected = volumeFilter == mode
      val nextSelected = options.getOrNull(index + 1)?.first == volumeFilter
      val tag = when (mode) {
        VolumeFilterMode.ALL -> "volume_filter_all"
        VolumeFilterMode.OVER_1M -> "volume_filter_over_1m"
        VolumeFilterMode.UNDER_1M -> "volume_filter_under_1m"
      }

      val borderColor by animateColorAsState(
        targetValue = if (selected) marketColors.accentCyan.copy(alpha = 0.85f) else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "vol_border_$tag",
      )
      val textColor by animateColorAsState(
        targetValue = if (selected) marketColors.accentCyan else marketColors.textSecondary,
        animationSpec = tween(durationMillis = 180),
        label = "vol_text_$tag",
      )
      val activeBrush = Brush.verticalGradient(
        colors = listOf(
          marketColors.accentCyan.copy(alpha = 0.22f),
          marketColors.accentCyan.copy(alpha = 0.09f),
        ),
      )

      Box(
        modifier = Modifier
          .weight(1f)
          .clip(innerShape)
          .then(
            if (selected) {
              Modifier.background(activeBrush, innerShape)
            } else {
              Modifier.background(Color.Transparent, innerShape)
            },
          )
          .border(1.dp, borderColor, innerShape)
          .clickable { onSelectVolumeFilter(mode) }
          .padding(
            horizontal = if (compact) 4.dp else 8.dp,
            vertical = if (compact) 5.dp else 7.dp,
          )
          .testTag(tag),
        contentAlignment = Alignment.Center,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp),
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(if (compact) 12.dp else 14.dp),
          )
          Text(
            text = label,
            color = if (selected) marketColors.textPrimary else textColor,
            fontFamily = InterFontFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = if (compact) 10.5.sp else 12.5.sp,
            letterSpacing = 0.2.sp,
            maxLines = 1,
          )
        }
      }

      if (index < options.lastIndex) {
        Box(
          modifier = Modifier
            .padding(horizontal = 2.dp)
            .width(1.dp)
            .height(if (compact) 12.dp else 16.dp)
            .background(
              if (!selected && !nextSelected) marketColors.divider else Color.Transparent,
            ),
        )
      }
    }
  }
}

@Composable
fun SearchAndColumnHeaderBar(
  searchExpanded: Boolean,
  searchQuery: String,
  sortColumn: SortColumn,
  changeSortMode: ChangeSortMode,
  changeWindow: ChangeWindow,
  pairAscending: Boolean,
  volumeDescending: Boolean,
  onToggleSearch: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSortColumnClick: (SortColumn) -> Unit,
  onOpenChangeWindowMenu: () -> Unit,
  onChangeWindowAnchorBounds: (Rect) -> Unit,
  compact: Boolean = false,
) {
  val marketColors = LocalMarketColors.current

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(marketColors.background),
  ) {
    AnimatedVisibility(
      visible = searchExpanded,
      enter = expandVertically() + fadeIn(),
      exit = shrinkVertically() + fadeOut(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 4.dp)
          .height(38.dp)
          .clip(CircleShape)
          .background(marketColors.tabSurface)
          .border(1.dp, marketColors.accentCyan, CircleShape)
          .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Search,
          contentDescription = null,
          tint = marketColors.accentCyan,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
          if (searchQuery.isEmpty()) {
            Text(
              text = stringResource(R.string.search_placeholder),
              color = marketColors.textMuted,
              fontFamily = InterFontFamily,
              fontSize = 13.sp,
              maxLines = 1,
            )
          }
          BasicTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            singleLine = true,
            textStyle = TextStyle(
              color = marketColors.textPrimary,
              fontFamily = InterFontFamily,
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
            ),
            cursorBrush = SolidColor(marketColors.accentCyan),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("search_input"),
          )
        }
        IconButton(
          onClick = onToggleSearch,
          modifier = Modifier
            .size(30.dp)
            .testTag("clear_search_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_clear_search),
            tint = marketColors.textSecondary,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          horizontal = if (compact) 6.dp else 8.dp,
          vertical = if (compact) 3.dp else 4.dp,
        ),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(if (compact) 26.dp else 32.dp)
          .clip(CircleShape)
          .background(if (searchExpanded) marketColors.accentCyanTint else marketColors.tabSurface)
          .border(
            width = 1.dp,
            color = if (searchExpanded) marketColors.accentCyan else marketColors.border,
            shape = CircleShape,
          )
          .clickable { onToggleSearch() }
          .testTag("search_toggle_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Search,
          contentDescription = stringResource(R.string.cd_search),
          tint = if (searchExpanded) marketColors.accentCyan else marketColors.textSecondary,
          modifier = Modifier.size(if (compact) 14.dp else 16.dp),
        )
      }

      Spacer(modifier = Modifier.width(if (compact) 5.dp else 8.dp))

      val pairActive = sortColumn == SortColumn.PAIR
      val pairSuffix = if (pairActive) (if (pairAscending) " ↑" else " ↓") else ""
      Text(
        text = (if (compact) "Par" else stringResource(R.string.col_pair)) + pairSuffix,
        color = if (pairActive) marketColors.accentCyan else marketColors.textSecondary,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = if (compact) 10.5.sp else 12.sp,
        maxLines = 1,
        modifier = Modifier
          .weight(if (compact) 1.0f else 1.15f)
          .clip(RoundedCornerShape(4.dp))
          .clickable { onSortColumnClick(SortColumn.PAIR) }
          .padding(vertical = if (compact) 5.dp else 8.dp, horizontal = 2.dp)
          .testTag("sort_pair_header"),
      )

      val volActive = sortColumn == SortColumn.VOLUME
      val volSuffix = if (volActive) (if (volumeDescending) " ↓" else " ↑") else ""
      Text(
        text = (if (compact) "Precio/Vol" else stringResource(R.string.col_price_vol)) + volSuffix,
        color = if (volActive) marketColors.accentCyan else marketColors.textSecondary,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = if (compact) 10.5.sp else 12.sp,
        textAlign = TextAlign.End,
        maxLines = 1,
        modifier = Modifier
          .weight(if (compact) 0.9f else 1f)
          .clip(RoundedCornerShape(4.dp))
          .clickable { onSortColumnClick(SortColumn.VOLUME) }
          .padding(vertical = if (compact) 5.dp else 8.dp, horizontal = if (compact) 2.dp else 4.dp)
          .testTag("sort_volume_header"),
      )

      Spacer(modifier = Modifier.width(if (compact) 4.dp else 6.dp))

      // Bitunix 1H / 4H / 24H Change Window Pill (anchored in-window overlay menu)
      Row(
        modifier = Modifier
          .onGloballyPositioned { coords ->
            onChangeWindowAnchorBounds(coords.boundsInWindow())
          }
          .clip(CircleShape)
          .background(marketColors.tabSurface)
          .border(1.dp, marketColors.border, CircleShape)
          .clickable { onOpenChangeWindowMenu() }
          .padding(
            horizontal = if (compact) 6.dp else 8.dp,
            vertical = if (compact) 3.dp else 4.dp,
          )
          .testTag("change_window_dropdown_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = changeWindow.label,
          color = marketColors.textPrimary,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = if (compact) 10.5.sp else 11.5.sp,
          maxLines = 1,
        )
        Icon(
          imageVector = Icons.Rounded.KeyboardArrowDown,
          contentDescription = "Cambiar intervalo",
          tint = marketColors.textSecondary,
          modifier = Modifier.size(if (compact) 12.dp else 14.dp),
        )
      }

      Spacer(modifier = Modifier.width(if (compact) 3.dp else 4.dp))

      val changeActive = sortColumn == SortColumn.CHANGE
      val changeArrow = when {
        !changeActive -> ""
        changeSortMode == ChangeSortMode.GAINERS_FIRST -> " ↑"
        changeSortMode == ChangeSortMode.LOSERS_FIRST -> " ↓"
        else -> ""
      }
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(4.dp))
          .clickable { onSortColumnClick(SortColumn.CHANGE) }
          .padding(vertical = if (compact) 5.dp else 8.dp, horizontal = 2.dp)
          .testTag("sort_change_header"),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.col_change) + changeArrow,
          color = if (changeActive) marketColors.textPrimary else marketColors.textSecondary,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Medium,
          fontSize = if (compact) 10.5.sp else 12.sp,
          maxLines = 1,
        )
        if (changeActive && changeSortMode == ChangeSortMode.BIGGEST_MOVE) {
          Icon(
            imageVector = Icons.Rounded.SwapVert,
            contentDescription = stringResource(R.string.cd_sort_indicator),
            tint = marketColors.accentCyan,
            modifier = Modifier
              .padding(start = 2.dp)
              .size(if (compact) 12.dp else 14.dp),
          )
        }
      }
    }

    HorizontalDivider(color = marketColors.divider, thickness = 1.dp)
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CoinTickerRow(
  coin: MarketCoin,
  isStarred: Boolean,
  isSelected: Boolean,
  onRowClick: () -> Unit,
  onStarClick: () -> Unit,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
  onRowLongClick: () -> Unit = {},
) {
  val marketColors = LocalMarketColors.current
  val haptic = LocalHapticFeedback.current
  val rowBackground = if (isSelected) marketColors.selectedRowBackground else marketColors.background
  val baseColor = if (isSelected) marketColors.accentCyan else marketColors.textPrimary
  val priceColor = if (isSelected) marketColors.accentCyan else marketColors.textPrimary
  val pillColor = if (coin.priceChangePercent >= 0.0) marketColors.gainPill else marketColors.lossPill

  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(rowBackground)
      .combinedClickable(
        onClick = onRowClick,
        onLongClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onRowLongClick()
        },
      )
      .testTag("coin_row_${coin.symbol}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(IntrinsicSize.Min),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .width(3.dp)
          .fillMaxHeight()
          .background(if (isSelected) marketColors.accentCyan else rowBackground),
      )

      Row(
        modifier = Modifier
          .weight(1f)
          .padding(
            start = if (compact) 3.dp else 5.dp,
            end = if (compact) 6.dp else 10.dp,
            top = if (compact) 5.dp else 7.dp,
            bottom = if (compact) 5.dp else 7.dp,
          ),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(if (compact) 25.dp else 34.dp)
            .clip(CircleShape)
            .clickable { onStarClick() }
            .testTag("star_button_${coin.symbol}"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = stringResource(R.string.cd_star_row),
            tint = if (isStarred) marketColors.starGold else marketColors.textSecondary,
            modifier = Modifier.size(if (compact) 15.dp else 18.dp),
          )
        }

        Spacer(modifier = Modifier.width(if (compact) 3.dp else 4.dp))

        CoinAvatar(
          baseAsset = coin.baseAsset,
          iconUrl = coin.iconUrl,
          size = if (compact) 22.dp else 28.dp,
        )

        Spacer(modifier = Modifier.width(if (compact) 5.dp else 8.dp))

        Text(
          text = buildAnnotatedString {
            withStyle(
              SpanStyle(
                color = baseColor,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 12.5.sp else 15.sp,
              ),
            ) {
              append(coin.baseAsset)
            }
            withStyle(
              SpanStyle(
                color = marketColors.textSecondary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = if (compact) 9.5.sp else 11.5.sp,
              ),
            ) {
              append(".${coin.quoteAsset}")
            }
          },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(if (compact) 1.05f else 1.1f),
        )

        Column(
          modifier = Modifier.weight(if (compact) 0.9f else 0.95f),
          horizontalAlignment = Alignment.End,
        ) {
          Text(
            text = coin.formattedPrice,
            color = priceColor,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 12.sp else 14.5.sp,
            maxLines = 1,
            style = TextStyle(fontFeatureSettings = "tnum"),
          )
          Text(
            text = coin.formattedVolume,
            color = if (coin.quoteVolume >= 1_000_000.0) marketColors.textSecondary else marketColors.textMuted,
            fontFamily = InterFontFamily,
            fontWeight = if (coin.quoteVolume >= 1_000_000.0) FontWeight.Medium else FontWeight.Normal,
            fontSize = if (compact) 9.5.sp else 11.sp,
            maxLines = 1,
            style = TextStyle(fontFeatureSettings = "tnum"),
          )
        }

        Spacer(modifier = Modifier.width(if (compact) 6.dp else 12.dp))

        Box(
          modifier = Modifier
            .width(if (compact) 56.dp else 74.dp)
            .height(if (compact) 24.dp else 28.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(pillColor),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = coin.formattedChangePercent,
            color = marketColors.textPrimary,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 11.sp else 13.5.sp,
            maxLines = 1,
            style = TextStyle(fontFeatureSettings = "tnum"),
          )
        }
      }
    }

    HorizontalDivider(color = marketColors.divider, thickness = 0.7.dp)
  }
}
