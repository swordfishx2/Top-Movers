package com.example.ui.screener

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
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
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.RobotoMonoFontFamily

@Composable
fun ScreenerTopMenuBar(
  rankingMode: RankingMode,
  isRefreshing: Boolean,
  favoritesOnly: Boolean,
  lastUpdatedTime: String,
  onSelectRankingMode: (RankingMode) -> Unit,
  onToggleFavoritesOnly: () -> Unit,
  onRefreshClick: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(marketColors.headerBackground)
      .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    // Left: Rounded Ganadores / Perdedores selector pills
    Row(
      modifier = Modifier
        .weight(1f)
        .horizontalScroll(rememberScrollState()),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      val gainersSelected = rankingMode == RankingMode.GAINERS
      Row(
        modifier = Modifier
          .clip(CircleShape)
          .background(
            if (gainersSelected) marketColors.gainPill.copy(alpha = 0.22f) else marketColors.tabSurface,
          )
          .border(
            width = 1.2.dp,
            color = if (gainersSelected) marketColors.gainPill else marketColors.border,
            shape = CircleShape,
          )
          .clickable { onSelectRankingMode(RankingMode.GAINERS) }
          .padding(horizontal = 12.dp, vertical = 7.dp)
          .testTag("ranking_gainers_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
          contentDescription = null,
          tint = if (gainersSelected) marketColors.gainPill else marketColors.textSecondary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = stringResource(R.string.ranking_gainers),
          color = if (gainersSelected) marketColors.textPrimary else marketColors.textSecondary,
          fontFamily = InterFontFamily,
          fontWeight = if (gainersSelected) FontWeight.Bold else FontWeight.Medium,
          fontSize = 12.5.sp,
          maxLines = 1,
        )
      }

      val losersSelected = rankingMode == RankingMode.LOSERS
      Row(
        modifier = Modifier
          .clip(CircleShape)
          .background(
            if (losersSelected) marketColors.lossPill.copy(alpha = 0.22f) else marketColors.tabSurface,
          )
          .border(
            width = 1.2.dp,
            color = if (losersSelected) marketColors.lossPill else marketColors.border,
            shape = CircleShape,
          )
          .clickable { onSelectRankingMode(RankingMode.LOSERS) }
          .padding(horizontal = 12.dp, vertical = 7.dp)
          .testTag("ranking_losers_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.TrendingDown,
          contentDescription = null,
          tint = if (losersSelected) marketColors.lossPill else marketColors.textSecondary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = stringResource(R.string.ranking_losers),
          color = if (losersSelected) marketColors.textPrimary else marketColors.textSecondary,
          fontFamily = InterFontFamily,
          fontWeight = if (losersSelected) FontWeight.Bold else FontWeight.Medium,
          fontSize = 12.5.sp,
          maxLines = 1,
        )
      }

      // Subtle Bitunix live badge
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(start = 2.dp),
      ) {
        Box(
          modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(marketColors.gainPill),
        )
        Text(
          text = if (lastUpdatedTime.isNotEmpty()) lastUpdatedTime else stringResource(R.string.status_live),
          color = marketColors.textSecondary,
          fontFamily = RobotoMonoFontFamily,
          fontSize = 10.sp,
          maxLines = 1,
        )
      }
    }

    Spacer(modifier = Modifier.width(6.dp))

    // Right: Rounded circular icon buttons for Favorites & Refresh
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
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
          modifier = Modifier.size(18.dp),
        )
      }

      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(CircleShape)
          .background(marketColors.tabSurface)
          .border(1.dp, marketColors.border, CircleShape)
          .clickable { onRefreshClick() }
          .testTag("refresh_button"),
        contentAlignment = Alignment.Center,
      ) {
        if (isRefreshing) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = marketColors.accentCyan,
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.cd_refresh),
            tint = marketColors.textSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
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
  onSelectChangeWindow: (ChangeWindow) -> Unit,
) {
  val marketColors = LocalMarketColors.current
  var windowMenuExpanded by remember { mutableStateOf(false) }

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
        .padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(32.dp)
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
          modifier = Modifier.size(16.dp),
        )
      }

      Spacer(modifier = Modifier.width(8.dp))

      val pairActive = sortColumn == SortColumn.PAIR
      val pairSuffix = if (pairActive) (if (pairAscending) " ↑" else " ↓") else ""
      Text(
        text = stringResource(R.string.col_pair) + pairSuffix,
        color = if (pairActive) marketColors.accentCyan else marketColors.textSecondary,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        maxLines = 1,
        modifier = Modifier
          .weight(1.15f)
          .clip(RoundedCornerShape(4.dp))
          .clickable { onSortColumnClick(SortColumn.PAIR) }
          .padding(vertical = 8.dp, horizontal = 2.dp)
          .testTag("sort_pair_header"),
      )

      val volActive = sortColumn == SortColumn.VOLUME
      val volSuffix = if (volActive) (if (volumeDescending) " ↓" else " ↑") else ""
      Text(
        text = stringResource(R.string.col_price_vol) + volSuffix,
        color = if (volActive) marketColors.accentCyan else marketColors.textSecondary,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        textAlign = TextAlign.End,
        maxLines = 1,
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(4.dp))
          .clickable { onSortColumnClick(SortColumn.VOLUME) }
          .padding(vertical = 8.dp, horizontal = 4.dp)
          .testTag("sort_volume_header"),
      )

      Spacer(modifier = Modifier.width(6.dp))

      // Bitunix 1H / 4H / 24H Change Window Pill + Dropdown + Sort Arrows
      Box {
        Row(
          modifier = Modifier
            .clip(CircleShape)
            .background(marketColors.tabSurface)
            .border(1.dp, marketColors.border, CircleShape)
            .clickable { windowMenuExpanded = true }
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("change_window_dropdown_button"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = changeWindow.label,
            color = marketColors.textPrimary,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
            maxLines = 1,
          )
          Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = "Cambiar intervalo",
            tint = marketColors.textSecondary,
            modifier = Modifier.size(14.dp),
          )
        }

        DropdownMenu(
          expanded = windowMenuExpanded,
          onDismissRequest = { windowMenuExpanded = false },
          containerColor = marketColors.headerBackground,
        ) {
          ChangeWindow.entries.forEach { window ->
            val selected = window == changeWindow
            DropdownMenuItem(
              text = {
                Text(
                  text = window.label,
                  color = if (selected) marketColors.accentCyan else marketColors.textPrimary,
                  fontFamily = InterFontFamily,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  fontSize = 13.5.sp,
                )
              },
              onClick = {
                windowMenuExpanded = false
                onSelectChangeWindow(window)
              },
              modifier = Modifier.testTag("change_window_option_${window.label.lowercase()}"),
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(4.dp))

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
          .padding(vertical = 8.dp, horizontal = 3.dp)
          .testTag("sort_change_header"),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.col_change) + changeArrow,
          color = if (changeActive) marketColors.textPrimary else marketColors.textSecondary,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Medium,
          fontSize = 12.sp,
          maxLines = 1,
        )
        if (changeActive && changeSortMode == ChangeSortMode.BIGGEST_MOVE) {
          Icon(
            imageVector = Icons.Rounded.SwapVert,
            contentDescription = stringResource(R.string.cd_sort_indicator),
            tint = marketColors.accentCyan,
            modifier = Modifier
              .padding(start = 2.dp)
              .size(14.dp),
          )
        }
      }
    }

    HorizontalDivider(color = marketColors.divider, thickness = 1.dp)
  }
}

@Composable
fun CoinTickerRow(
  coin: MarketCoin,
  isStarred: Boolean,
  isSelected: Boolean,
  onRowClick: () -> Unit,
  onStarClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val marketColors = LocalMarketColors.current
  val rowBackground = if (isSelected) marketColors.selectedRowBackground else marketColors.background
  val baseColor = if (isSelected) marketColors.accentCyan else marketColors.textPrimary
  val priceColor = if (isSelected) marketColors.accentCyan else marketColors.textPrimary
  val pillColor = if (coin.priceChangePercent >= 0.0) marketColors.gainPill else marketColors.lossPill

  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(rowBackground)
      .clickable { onRowClick() }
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
          .padding(start = 5.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable { onStarClick() }
            .testTag("star_button_${coin.symbol}"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = stringResource(R.string.cd_star_row),
            tint = if (isStarred) marketColors.starGold else marketColors.textSecondary,
            modifier = Modifier.size(18.dp),
          )
        }

        Spacer(modifier = Modifier.width(4.dp))

        CoinAvatar(
          baseAsset = coin.baseAsset,
          iconUrl = coin.iconUrl,
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
          text = buildAnnotatedString {
            withStyle(
              SpanStyle(
                color = baseColor,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
              ),
            ) {
              append(coin.baseAsset)
            }
            withStyle(
              SpanStyle(
                color = marketColors.textSecondary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 11.5.sp,
              ),
            ) {
              append(".${coin.quoteAsset}")
            }
          },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1.1f),
        )

        Column(
          modifier = Modifier.weight(0.95f),
          horizontalAlignment = Alignment.End,
        ) {
          Text(
            text = coin.formattedPrice,
            color = priceColor,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.5.sp,
            maxLines = 1,
            style = TextStyle(fontFeatureSettings = "tnum"),
          )
          Text(
            text = coin.formattedVolume,
            color = marketColors.textSecondary,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 11.sp,
            maxLines = 1,
            style = TextStyle(fontFeatureSettings = "tnum"),
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Box(
          modifier = Modifier
            .width(74.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(pillColor),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = coin.formattedChangePercent,
            color = marketColors.textPrimary,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            maxLines = 1,
            style = TextStyle(fontFeatureSettings = "tnum"),
          )
        }
      }
    }

    HorizontalDivider(color = marketColors.divider, thickness = 0.7.dp)
  }
}
