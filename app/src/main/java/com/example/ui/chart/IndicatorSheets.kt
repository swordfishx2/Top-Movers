package com.example.ui.chart

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ChartTimeframe
import com.example.data.model.EmaSlotConfig
import com.example.data.model.IndicatorCategory
import com.example.data.model.IndicatorConfig
import com.example.data.model.IndicatorPlacement
import com.example.data.model.IndicatorType
import com.example.data.model.TimeframeUnit
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.RobotoMonoFontFamily
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IndicatorsManagerSheet(
  activeIndicators: List<IndicatorConfig>,
  emaSlots: List<EmaSlotConfig> = emptyList(),
  onAddEmaSlot: () -> Unit = {},
  onUpdateEmaSlotPeriod: (String, Int) -> Unit = { _, _ -> },
  onUpdateEmaSlotColor: (String, Long) -> Unit = { _, _ -> },
  onRemoveEmaSlot: (String) -> Unit = {},
  onClearAllAddedIndicators: () -> Unit = {},
  onAddIndicator: (IndicatorType) -> Unit,
  onAddAoAdxCombined: () -> Unit,
  onToggleVisibility: (String) -> Unit,
  onChangePlacement: (String, IndicatorPlacement) -> Unit,
  onMountIndicatorOn: (String, String) -> Unit,
  onUnmountIndicator: (String) -> Unit,
  onMoveIndicator: (String, Int) -> Unit,
  onEditIndicator: (IndicatorConfig) -> Unit,
  onRemoveIndicator: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember { mutableIntStateOf(0) }
  var query by remember { mutableStateOf("") }
  var mountingTargetSource by remember { mutableStateOf<IndicatorConfig?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = marketColors.headerBackground,
    contentColor = marketColors.textPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 560.dp)
        .padding(horizontal = 14.dp, vertical = 4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.indicators_sheet_title),
          color = marketColors.textPrimary,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 17.sp,
        )
        TextButton(onClick = onDismiss) {
          Text(
            text = stringResource(R.string.done),
            color = marketColors.accentCyan,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SheetTabPill(
          text = stringResource(R.string.indicators_active_tab, activeIndicators.size + emaSlots.size),
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          modifier = Modifier.weight(1f).testTag("tab_active_indicators"),
        )
        SheetTabPill(
          text = stringResource(R.string.indicators_catalog_tab),
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          modifier = Modifier.weight(1f).testTag("tab_add_indicators"),
        )
      }

      if (selectedTab == 0) {
        val addedCount = emaSlots.size + activeIndicators.count { it.id != "default_ao" && it.id != "default_adx" }
        LazyColumn(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item(key = "clear_all_added_indicators_btn") {
            ClearAllIndicatorsButton(
              addedCount = addedCount,
              onClick = onClearAllAddedIndicators,
              testTagName = "clear_all_indicators_button",
            )
          }

          item(key = "shared_ema_manager_active") {
            EmaManagerSection(
              emaSlots = emaSlots,
              onAddEmaSlot = onAddEmaSlot,
              onUpdateEmaSlotPeriod = onUpdateEmaSlotPeriod,
              onUpdateEmaSlotColor = onUpdateEmaSlotColor,
              onRemoveEmaSlot = onRemoveEmaSlot,
            )
          }

          if (activeIndicators.isEmpty()) {
            item(key = "empty_indicators_hint") {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 20.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Toca \"Agregar\" para añadir AO, ADX, Koncorde, Cipher B, BBWP y más.",
                  color = marketColors.textSecondary,
                  fontFamily = InterFontFamily,
                  fontSize = 12.5.sp,
                )
              }
            }
          } else {
            item(key = "other_active_header") {
              Text(
                text = "OTROS INDICADORES ACTIVOS",
                color = marketColors.textMuted,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                letterSpacing = 0.6.sp,
                modifier = Modifier.padding(top = 4.dp),
              )
            }
            items(activeIndicators, key = { it.id }) { config ->
              val peersInPane = activeIndicators.filter {
                it.id != config.id &&
                  it.placement != IndicatorPlacement.OVERLAY &&
                  it.placement == config.placement &&
                  it.paneGroup == config.paneGroup
              }
              ActiveIndicatorCard(
                config = config,
                stackedWith = peersInPane,
                canMountOnAnother = activeIndicators.size > 1,
                onToggleVisibility = { onToggleVisibility(config.id) },
                onChangePlacement = { placement -> onChangePlacement(config.id, placement) },
                onRequestMount = { mountingTargetSource = config },
                onUnmount = { onUnmountIndicator(config.id) },
                onMoveUp = { onMoveIndicator(config.id, -1) },
                onMoveDown = { onMoveIndicator(config.id, 1) },
                onEdit = { onEditIndicator(config) },
                onRemove = { onRemoveIndicator(config.id) },
              )
            }
          }
          item { Spacer(modifier = Modifier.height(16.dp)) }
        }
      } else {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          singleLine = true,
          placeholder = {
            Text(
              text = stringResource(R.string.indicators_search_hint),
              fontSize = 13.sp,
              color = marketColors.textMuted,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = marketColors.accentCyan,
            )
          },
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = marketColors.accentCyan,
            unfocusedBorderColor = marketColors.border,
            focusedTextColor = marketColors.textPrimary,
            unfocusedTextColor = marketColors.textPrimary,
            focusedContainerColor = marketColors.tabSurface,
            unfocusedContainerColor = marketColors.tabSurface,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .testTag("indicator_search_input"),
        )

        val cleanQuery = query.trim().lowercase(Locale.getDefault())
        val matchingTypes = remember(cleanQuery) {
          IndicatorType.entries.filter { type ->
            cleanQuery.isEmpty() ||
              type.displayNameEs.lowercase(Locale.getDefault()).contains(cleanQuery) ||
              type.shortName.lowercase(Locale.getDefault()).contains(cleanQuery) ||
              type.descriptionEs.lowercase(Locale.getDefault()).contains(cleanQuery)
          }
        }

        LazyColumn(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (cleanQuery.isEmpty() || "ema".contains(cleanQuery) || "media".contains(cleanQuery) || "movil".contains(cleanQuery) || "exponencial".contains(cleanQuery)) {
            item(key = "preset_shared_ema_manager") {
              EmaManagerSection(
                emaSlots = emaSlots,
                onAddEmaSlot = onAddEmaSlot,
                onUpdateEmaSlotPeriod = onUpdateEmaSlotPeriod,
                onUpdateEmaSlotColor = onUpdateEmaSlotColor,
                onRemoveEmaSlot = onRemoveEmaSlot,
              )
            }
          }

          if (cleanQuery.isEmpty() || "ao".contains(cleanQuery) || "adx".contains(cleanQuery)) {
            item(key = "preset_ao_adx_combo") {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(marketColors.accentCyanTint)
                  .border(1.dp, marketColors.accentCyan, RoundedCornerShape(8.dp))
                  .clickable {
                    onAddAoAdxCombined()
                    selectedTab = 0
                  }
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("add_preset_ao_adx"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "AO + ADX (Juntos en un panel)",
                    color = marketColors.accentCyan,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = "Oscilador Asombroso y ADX montados en el mismo panel",
                    color = marketColors.textSecondary,
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(marketColors.accentCyan)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                  Text(
                    text = "+ Agregar",
                    color = marketColors.headerBackground,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                  )
                }
              }
            }
          }

          if (cleanQuery.isEmpty() || "koncorde".contains(cleanQuery) || "manos".contains(cleanQuery)) {
            item(key = "preset_koncorde_2_0") {
              val existingKoncorde = activeIndicators.firstOrNull { it.type == IndicatorType.KONCORDE }
              val isAdded = existingKoncorde != null
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(if (isAdded) marketColors.lossPill.copy(alpha = 0.12f) else Color(0xFF39B54A).copy(alpha = 0.12f))
                  .border(
                    1.dp,
                    if (isAdded) marketColors.lossPill.copy(alpha = 0.7f) else Color(0xFF00DDF5).copy(alpha = 0.75f),
                    RoundedCornerShape(8.dp),
                  )
                  .clickable {
                    if (existingKoncorde != null) {
                      onRemoveIndicator(existingKoncorde.id)
                    } else {
                      onAddIndicator(IndicatorType.KONCORDE)
                      selectedTab = 0
                    }
                  }
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("toggle_preset_koncorde"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Koncorde 2.0 (TradingView)",
                    color = Color(0xFF00DDF5),
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = "Tendencia marrón, media roja, manos débiles (verde) y manos fuertes (azul)",
                    color = marketColors.textSecondary,
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isAdded) marketColors.lossPill else Color(0xFF39B54A))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                  Text(
                    text = if (isAdded) "Quitar" else "+ Agregar",
                    color = if (isAdded) marketColors.textPrimary else Color(0xFF071318),
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                  )
                }
              }
            }
          }

          if (cleanQuery.isEmpty() || "vumanchu".contains(cleanQuery) || "cipher".contains(cleanQuery) || "diverg".contains(cleanQuery) || "vmc".contains(cleanQuery)) {
            item(key = "preset_vmc_cipher_b") {
              val existingCipher = activeIndicators.firstOrNull { it.type == IndicatorType.VMC_CIPHER_B }
              val isAdded = existingCipher != null
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(if (isAdded) marketColors.lossPill.copy(alpha = 0.12f) else Color(0xFF2563D8).copy(alpha = 0.15f))
                  .border(
                    1.dp,
                    if (isAdded) marketColors.lossPill.copy(alpha = 0.7f) else Color(0xFF6EA8FE).copy(alpha = 0.8f),
                    RoundedCornerShape(8.dp),
                  )
                  .clickable {
                    if (existingCipher != null) {
                      onRemoveIndicator(existingCipher.id)
                    } else {
                      onAddIndicator(IndicatorType.VMC_CIPHER_B)
                      selectedTab = 0
                    }
                  }
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("toggle_preset_vmc_cipher_b"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "VuManChu Cipher B + Divergences",
                    color = Color(0xFF6EA8FE),
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = "WaveTrend azul, flujo MFI verde/rojo, Stoch RSI, cruces y divergencias",
                    color = marketColors.textSecondary,
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isAdded) marketColors.lossPill else Color(0xFF2563D8))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                  Text(
                    text = if (isAdded) "Quitar" else "+ Agregar",
                    color = Color.White,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                  )
                }
              }
            }
          }

          if (cleanQuery.isEmpty() || "bbwp".contains(cleanQuery) || "bollinger".contains(cleanQuery) || "width".contains(cleanQuery) || "percent".contains(cleanQuery)) {
            item(key = "preset_bbwp") {
              val existingBbwp = activeIndicators.firstOrNull { it.type == IndicatorType.BBWP }
              val isAdded = existingBbwp != null
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(if (isAdded) marketColors.lossPill.copy(alpha = 0.12f) else Color(0xFFFF8C00).copy(alpha = 0.14f))
                  .border(
                    1.dp,
                    if (isAdded) marketColors.lossPill.copy(alpha = 0.7f) else Color(0xFFFF9100).copy(alpha = 0.85f),
                    RoundedCornerShape(8.dp),
                  )
                  .clickable {
                    if (existingBbwp != null) {
                      onRemoveIndicator(existingBbwp.id)
                    } else {
                      onAddIndicator(IndicatorType.BBWP)
                      selectedTab = 0
                    }
                  }
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("toggle_preset_bbwp"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Bollinger Band Width Percentile (BBWP)",
                    color = Color(0xFFFF9100),
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = "Percentil de volatilidad (0–100) con espectro de color y barras extremas rojas/azules",
                    color = marketColors.textSecondary,
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isAdded) marketColors.lossPill else Color(0xFFFF8C00))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                  Text(
                    text = if (isAdded) "Quitar" else "+ Agregar",
                    color = if (isAdded) marketColors.textPrimary else Color(0xFF071318),
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                  )
                }
              }
            }
          }

          IndicatorCategory.entries.forEach { category ->
            val itemsInCat = matchingTypes.filter { it.category == category }
            if (itemsInCat.isNotEmpty()) {
              item(key = "cat_${category.name}") {
                Text(
                  text = category.labelEs,
                  color = marketColors.accentCyan,
                  fontFamily = InterFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 12.sp,
                  modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                )
              }
              items(itemsInCat, key = { it.name }) { type ->
                val countActive = activeIndicators.count { it.type == type }
                CatalogIndicatorRow(
                  type = type,
                  activeCount = countActive,
                  onAddClick = { onAddIndicator(type) },
                )
              }
            }
          }
          item { Spacer(modifier = Modifier.height(16.dp)) }
        }
      }
    }
  }

  mountingTargetSource?.let { source ->
    MountIndicatorDialog(
      sourceIndicator = source,
      candidates = activeIndicators.filter { it.id != source.id },
      titleText = "Montar ${source.titleLabel()} encima de:",
      onSelectTarget = { target ->
        onMountIndicatorOn(source.id, target.id)
        mountingTargetSource = null
      },
      onDismiss = { mountingTargetSource = null },
    )
  }
}

@Composable
private fun ActiveIndicatorCard(
  config: IndicatorConfig,
  stackedWith: List<IndicatorConfig>,
  canMountOnAnother: Boolean,
  onToggleVisibility: () -> Unit,
  onChangePlacement: (IndicatorPlacement) -> Unit,
  onRequestMount: () -> Unit,
  onUnmount: () -> Unit,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onEdit: () -> Unit,
  onRemove: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .background(marketColors.tabSurface)
      .border(1.dp, marketColors.border, RoundedCornerShape(8.dp))
      .clickable { onEdit() }
      .padding(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(config.color),
        )
        Column {
          Text(
            text = config.titleLabel(),
            color = if (config.visible) marketColors.textPrimary else marketColors.textMuted,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
          )
          Text(
            text = if (stackedWith.isNotEmpty()) {
              "Montado con: ${stackedWith.joinToString(", ") { it.titleLabel() }}"
            } else {
              config.type.displayNameEs
            },
            color = if (stackedWith.isNotEmpty()) marketColors.accentCyan else marketColors.textSecondary,
            fontFamily = InterFontFamily,
            fontSize = 11.sp,
          )
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onMoveUp, modifier = Modifier.size(30.dp)) {
          Icon(
            imageVector = Icons.Rounded.ArrowUpward,
            contentDescription = "Subir",
            tint = marketColors.textSecondary,
            modifier = Modifier.size(16.dp),
          )
        }
        IconButton(onClick = onMoveDown, modifier = Modifier.size(30.dp)) {
          Icon(
            imageVector = Icons.Rounded.ArrowDownward,
            contentDescription = "Bajar",
            tint = marketColors.textSecondary,
            modifier = Modifier.size(16.dp),
          )
        }
        IconButton(onClick = onToggleVisibility, modifier = Modifier.size(30.dp)) {
          Icon(
            imageVector = if (config.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
            contentDescription = "Visibilidad",
            tint = if (config.visible) marketColors.accentCyan else marketColors.textMuted,
            modifier = Modifier.size(16.dp),
          )
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
          Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = "Configurar",
            tint = marketColors.textSecondary,
            modifier = Modifier.size(16.dp),
          )
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
          Icon(
            imageVector = Icons.Rounded.Delete,
            contentDescription = "Eliminar",
            tint = marketColors.lossPill,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Placement selector: Arriba | Sobre gráfico | Abajo
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      IndicatorPlacement.entries.forEach { placement ->
        val selected = config.placement == placement
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) marketColors.accentCyanTint else marketColors.background)
            .border(
              1.dp,
              if (selected) marketColors.accentCyan else marketColors.border,
              RoundedCornerShape(4.dp),
            )
            .clickable { onChangePlacement(placement) }
            .padding(vertical = 5.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = placement.labelEs,
            color = if (selected) marketColors.accentCyan else marketColors.textSecondary,
            fontFamily = InterFontFamily,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 11.5.sp,
          )
        }
      }
    }

    // Mount / Unmount / Parameters row
    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(4.dp))
          .background(marketColors.accentCyanTint)
          .border(1.dp, marketColors.accentCyan, RoundedCornerShape(4.dp))
          .clickable { onEdit() }
          .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Tune,
          contentDescription = null,
          tint = marketColors.accentCyan,
          modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "Parámetros",
          color = marketColors.accentCyan,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 11.5.sp,
        )
      }
      if (canMountOnAnother) {
        Row(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(4.dp))
            .background(marketColors.background)
            .border(1.dp, marketColors.accentCyan.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
            .clickable { onRequestMount() }
            .padding(horizontal = 8.dp, vertical = 5.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Layers,
            contentDescription = null,
            tint = marketColors.accentCyan,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = stringResource(R.string.mount_indicator),
            color = marketColors.accentCyan,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
          )
        }
      }
      if (stackedWith.isNotEmpty()) {
        Row(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(4.dp))
            .background(marketColors.background)
            .border(1.dp, marketColors.starGold.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
            .clickable { onUnmount() }
            .padding(horizontal = 8.dp, vertical = 5.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.CallSplit,
            contentDescription = null,
            tint = marketColors.starGold,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = stringResource(R.string.unmount_indicator),
            color = marketColors.starGold,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
          )
        }
      }
    }
  }
}

@Composable
fun MountIndicatorDialog(
  sourceIndicator: IndicatorConfig,
  candidates: List<IndicatorConfig>,
  titleText: String,
  onSelectTarget: (IndicatorConfig) -> Unit,
  onDismiss: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = marketColors.headerBackground,
    titleContentColor = marketColors.textPrimary,
    textContentColor = marketColors.textPrimary,
    title = {
      Text(
        text = titleText,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.5.sp,
      )
    },
    text = {
      if (candidates.isEmpty()) {
        Text(
          text = "Agrega otro indicador primero para poder montarlos juntos.",
          color = marketColors.textSecondary,
          fontFamily = InterFontFamily,
          fontSize = 13.sp,
        )
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 300.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(candidates, key = { it.id }) { candidate ->
            val alreadyTogether = candidate.placement != IndicatorPlacement.OVERLAY &&
              candidate.placement == sourceIndicator.placement &&
              candidate.paneGroup == sourceIndicator.paneGroup
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(if (alreadyTogether) marketColors.accentCyanTint else marketColors.tabSurface)
                .border(
                  1.dp,
                  if (alreadyTogether) marketColors.accentCyan else marketColors.border,
                  RoundedCornerShape(6.dp),
                )
                .clickable { onSelectTarget(candidate) }
                .padding(horizontal = 10.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(candidate.color),
                )
                Column {
                  Text(
                    text = candidate.titleLabel(),
                    color = marketColors.textPrimary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                  )
                  Text(
                    text = candidate.placement.labelEs,
                    color = marketColors.textSecondary,
                    fontFamily = InterFontFamily,
                    fontSize = 11.sp,
                  )
                }
              }
              if (alreadyTogether) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = null,
                  tint = marketColors.accentCyan,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(
          text = stringResource(R.string.cancel),
          color = marketColors.textSecondary,
        )
      }
    },
  )
}

@Composable
private fun CatalogIndicatorRow(
  type: IndicatorType,
  activeCount: Int,
  onAddClick: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(6.dp))
      .background(marketColors.tabSurface)
      .border(1.dp, marketColors.border, RoundedCornerShape(6.dp))
      .clickable { onAddClick() }
      .padding(horizontal = 12.dp, vertical = 10.dp)
      .testTag("add_indicator_${type.name.lowercase()}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = type.displayNameEs,
          color = marketColors.textPrimary,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.5.sp,
        )
        if (activeCount > 0) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(3.dp))
              .background(marketColors.accentCyanTint)
              .padding(horizontal = 5.dp, vertical = 1.dp),
          ) {
            Text(
              text = "×$activeCount",
              color = marketColors.accentCyan,
              fontFamily = InterFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp,
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = type.descriptionEs,
        color = marketColors.textSecondary,
        fontFamily = InterFontFamily,
        fontSize = 11.5.sp,
      )
    }

    Spacer(modifier = Modifier.width(8.dp))

    Box(
      modifier = Modifier
        .clip(RoundedCornerShape(4.dp))
        .background(marketColors.accentCyan)
        .padding(horizontal = 10.dp, vertical = 6.dp),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = null,
          tint = marketColors.headerBackground,
          modifier = Modifier.size(15.dp),
        )
        Text(
          text = stringResource(R.string.add),
          color = marketColors.headerBackground,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp,
        )
      }
    }
  }
}

@Composable
fun EditIndicatorDialog(
  config: IndicatorConfig,
  otherIndicators: List<IndicatorConfig>,
  onSave: (IndicatorConfig) -> Unit,
  onMountOn: (String) -> Unit,
  onRemove: () -> Unit,
  onDismiss: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  var p1Text by remember(config.id) { mutableStateOf(fmtEditable(config.param1)) }
  var p2Text by remember(config.id) { mutableStateOf(fmtEditable(config.param2)) }
  var p3Text by remember(config.id) { mutableStateOf(fmtEditable(config.param3)) }
  var placement by remember(config.id) { mutableStateOf(config.placement) }
  var colorHex by remember(config.id) { mutableStateOf(config.colorHex) }
  var showMountPicker by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = marketColors.headerBackground,
    titleContentColor = marketColors.textPrimary,
    textContentColor = marketColors.textPrimary,
    title = {
      Text(
        text = config.type.displayNameEs,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (config.type.param1Label != null) {
          Text(
            text = "Parámetros de cálculo",
            color = marketColors.accentCyan,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
          )
        } else {
          Text(
            text = "Este indicador se calcula automáticamente con los precios y volumen de cada vela.",
            color = marketColors.textSecondary,
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
          )
        }

        config.type.param1Label?.let { label ->
          ParamInputField(label = label, value = p1Text, onValueChange = { p1Text = it })
        }
        config.type.param2Label?.let { label ->
          ParamInputField(label = label, value = p2Text, onValueChange = { p2Text = it })
        }
        config.type.param3Label?.let { label ->
          ParamInputField(label = label, value = p3Text, onValueChange = { p3Text = it })
        }

        Text(
          text = "Ubicación en el gráfico",
          color = marketColors.textSecondary,
          fontFamily = InterFontFamily,
          fontSize = 12.sp,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          IndicatorPlacement.entries.forEach { option ->
            val selected = placement == option
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(4.dp))
                .background(if (selected) marketColors.accentCyanTint else marketColors.tabSurface)
                .border(
                  1.dp,
                  if (selected) marketColors.accentCyan else marketColors.border,
                  RoundedCornerShape(4.dp),
                )
                .clickable { placement = option }
                .padding(vertical = 6.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = option.labelEs,
                color = if (selected) marketColors.accentCyan else marketColors.textSecondary,
                fontFamily = InterFontFamily,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
              )
            }
          }
        }

        if (otherIndicators.isNotEmpty()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(4.dp))
              .background(marketColors.tabSurface)
              .border(1.dp, marketColors.accentCyan.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
              .clickable { showMountPicker = true }
              .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Layers,
              contentDescription = null,
              tint = marketColors.accentCyan,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Montar encima de otro indicador",
              color = marketColors.accentCyan,
              fontFamily = InterFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 12.sp,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Color principal",
            color = marketColors.textSecondary,
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
          )
          if (config.type.param1Label != null) {
            Text(
              text = "Restablecer valores",
              color = marketColors.accentCyan,
              fontFamily = InterFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 11.5.sp,
              modifier = Modifier.clickable {
                p1Text = fmtEditable(config.type.defaultParam1)
                p2Text = fmtEditable(config.type.defaultParam2)
                p3Text = fmtEditable(config.type.defaultParam3)
                colorHex = config.type.defaultColorHex
              },
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IndicatorConfig.paletteOptions.forEach { hex ->
            val isSelected = colorHex == hex
            Box(
              modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(Color(hex))
                .border(
                  width = if (isSelected) 2.5.dp else 1.dp,
                  color = if (isSelected) marketColors.textPrimary else marketColors.border,
                  shape = CircleShape,
                )
                .clickable { colorHex = hex },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val nextPaneGroup = if (placement != config.placement) config.id else config.paneGroup
          onSave(
            config.copy(
              placement = placement,
              paneGroup = nextPaneGroup,
              colorHex = colorHex,
              param1 = (p1Text.toDoubleOrNull() ?: config.param1).coerceAtLeast(0.001),
              param2 = (p2Text.toDoubleOrNull() ?: config.param2).coerceAtLeast(0.0),
              param3 = (p3Text.toDoubleOrNull() ?: config.param3).coerceAtLeast(0.0),
            ),
          )
        },
        colors = ButtonDefaults.buttonColors(
          containerColor = marketColors.accentCyan,
          contentColor = marketColors.headerBackground,
        ),
      ) {
        Text(text = stringResource(R.string.save), fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = onRemove) {
          Text(text = "Eliminar", color = marketColors.lossPill)
        }
        TextButton(onClick = onDismiss) {
          Text(text = stringResource(R.string.cancel), color = marketColors.textSecondary)
        }
      }
    },
  )

  if (showMountPicker) {
    MountIndicatorDialog(
      sourceIndicator = config,
      candidates = otherIndicators,
      titleText = "Montar ${config.titleLabel()} encima de:",
      onSelectTarget = { target ->
        showMountPicker = false
        onMountOn(target.id)
      },
      onDismiss = { showMountPicker = false },
    )
  }
}

@Composable
fun PaneIndicatorChooserDialog(
  indicatorsInPane: List<IndicatorConfig>,
  onSelectIndicator: (IndicatorConfig) -> Unit,
  onDismiss: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = marketColors.headerBackground,
    titleContentColor = marketColors.textPrimary,
    textContentColor = marketColors.textPrimary,
    title = {
      Text(
        text = "Configurar indicador del panel",
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.5.sp,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        indicatorsInPane.forEach { cfg ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(6.dp))
              .background(marketColors.tabSurface)
              .border(1.dp, marketColors.border, RoundedCornerShape(6.dp))
              .clickable { onSelectIndicator(cfg) }
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(9.dp)
                  .clip(CircleShape)
                  .background(cfg.color),
              )
              Column {
                Text(
                  text = cfg.titleLabel(),
                  color = marketColors.textPrimary,
                  fontFamily = InterFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 13.5.sp,
                )
                Text(
                  text = cfg.type.displayNameEs,
                  color = marketColors.textSecondary,
                  fontFamily = InterFontFamily,
                  fontSize = 11.sp,
                )
              }
            }
            Icon(
              imageVector = Icons.Rounded.Settings,
              contentDescription = null,
              tint = marketColors.accentCyan,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.cancel), color = marketColors.textSecondary)
      }
    },
  )
}

@Composable
private fun ParamInputField(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
) {
  val marketColors = LocalMarketColors.current
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label, fontSize = 12.sp) },
    singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = marketColors.accentCyan,
      unfocusedBorderColor = marketColors.border,
      focusedTextColor = marketColors.textPrimary,
      unfocusedTextColor = marketColors.textPrimary,
      focusedLabelColor = marketColors.accentCyan,
      unfocusedLabelColor = marketColors.textSecondary,
    ),
    modifier = Modifier.fillMaxWidth(),
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeframeCustomizerSheet(
  currentTimeframe: ChartTimeframe,
  quickTimeframes: List<ChartTimeframe>,
  customTimeframes: List<ChartTimeframe>,
  onSelectTimeframeNow: (ChartTimeframe) -> Unit,
  onAddCustomTimeframe: (Int, TimeframeUnit) -> ChartTimeframe,
  onRemoveCustomTimeframe: (ChartTimeframe) -> Unit,
  onToggleQuickTimeframe: (ChartTimeframe) -> Unit,
  onDismiss: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var customAmountText by remember { mutableStateOf("2") }
  var selectedUnit by remember { mutableStateOf(TimeframeUnit.SECONDS) }

  val allKnownTimeframes = remember(customTimeframes) {
    (ChartTimeframe.presets + customTimeframes)
      .distinctBy { it.apiValue }
      .sortedWith(compareBy<ChartTimeframe> { it.secondsPerCandle }.thenBy { it.apiValue })
  }
  val sortedQuickTimeframes = remember(quickTimeframes) {
    quickTimeframes
      .distinctBy { it.apiValue }
      .sortedWith(compareBy<ChartTimeframe> { it.secondsPerCandle }.thenBy { it.apiValue })
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = marketColors.headerBackground,
    contentColor = marketColors.textPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 590.dp)
        .padding(horizontal = 14.dp, vertical = 4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.timeframes_sheet_title),
            color = marketColors.textPrimary,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.5.sp,
          )
          Text(
            text = stringResource(R.string.timeframes_sheet_subtitle),
            color = marketColors.textSecondary,
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
          )
        }
        TextButton(onClick = onDismiss) {
          Text(
            text = stringResource(R.string.done),
            color = marketColors.accentCyan,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Custom Any-Timeframe Creator ("añadir las temporalidades que yo quiera cualquiera")
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(8.dp))
          .background(marketColors.tabSurface)
          .border(1.dp, marketColors.accentCyan.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
          .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Crear temporalidad personalizada (cualquiera)",
          color = marketColors.accentCyan,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 12.5.sp,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = customAmountText,
            onValueChange = { input ->
              customAmountText = input.filter { it.isDigit() }.take(3)
            },
            singleLine = true,
            label = { Text("Cant.", fontSize = 11.sp) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = marketColors.accentCyan,
              unfocusedBorderColor = marketColors.border,
              focusedTextColor = marketColors.textPrimary,
              unfocusedTextColor = marketColors.textPrimary,
            ),
            modifier = Modifier
              .width(86.dp)
              .testTag("custom_tf_amount_input"),
          )

          Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            val units = listOf(
              TimeframeUnit.SECONDS to "Seg",
              TimeframeUnit.MINUTES to "Min",
              TimeframeUnit.HOURS to "Hrs",
              TimeframeUnit.DAYS to "D",
              TimeframeUnit.WEEKS to "S",
            )
            units.forEach { (unit, label) ->
              val isSelected = selectedUnit == unit
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(5.dp))
                  .background(if (isSelected) marketColors.accentCyanTint else marketColors.background)
                  .border(
                    1.dp,
                    if (isSelected) marketColors.accentCyan else marketColors.border,
                    RoundedCornerShape(5.dp),
                  )
                  .clickable { selectedUnit = unit }
                  .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = label,
                  color = if (isSelected) marketColors.accentCyan else marketColors.textSecondary,
                  fontFamily = InterFontFamily,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  fontSize = 11.sp,
                )
              }
            }
          }
        }

        val parsedAmt = customAmountText.toIntOrNull()?.coerceIn(1, 999) ?: 0
        Button(
          onClick = {
            if (parsedAmt > 0) {
              val created = onAddCustomTimeframe(parsedAmt, selectedUnit)
              onSelectTimeframeNow(created)
              onDismiss()
            }
          },
          enabled = parsedAmt > 0,
          colors = ButtonDefaults.buttonColors(
            containerColor = marketColors.accentCyan,
            contentColor = marketColors.headerBackground,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("create_custom_tf_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (parsedAmt > 0) {
              "Añadir ${parsedAmt}${selectedUnit.displaySuffix} y abrir gráfico"
            } else {
              "Ingresa un número válido"
            },
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        item {
          Text(
            text = "En acceso directo (${sortedQuickTimeframes.size}) — ordenadas por duración",
            color = marketColors.accentCyan,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
          )
        }

        items(sortedQuickTimeframes, key = { "pinned_${it.apiValue}" }) { tf ->
          val isCurrent = tf.apiValue == currentTimeframe.apiValue
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(6.dp))
              .background(if (isCurrent) marketColors.accentCyanTint else marketColors.tabSurface)
              .border(
                1.dp,
                if (isCurrent) marketColors.accentCyan else marketColors.border,
                RoundedCornerShape(6.dp),
              )
              .clickable {
                onSelectTimeframeNow(tf)
                onDismiss()
              }
              .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = tf.displayLabel,
                color = if (isCurrent) marketColors.accentCyan else marketColors.textPrimary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
              )
              if (tf.isSeconds) {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(marketColors.gainPill.copy(alpha = 0.22f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                  Text(
                    text = "Segundos · En vivo",
                    color = marketColors.gainPill,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp,
                  )
                }
              }
              if (tf.isCustom) {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(marketColors.accentCyanTint)
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                  Text(
                    text = "Personalizada",
                    color = marketColors.accentCyan,
                    fontFamily = InterFontFamily,
                    fontSize = 10.sp,
                  )
                }
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              if (tf.isCustom) {
                IconButton(
                  onClick = { onRemoveCustomTimeframe(tf) },
                  modifier = Modifier.size(30.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Eliminar temporalidad",
                    tint = marketColors.lossPill,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
              IconButton(
                onClick = { onToggleQuickTimeframe(tf) },
                modifier = Modifier.size(30.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = "Quitar de acceso directo",
                  tint = marketColors.accentCyan,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        val unpinned = allKnownTimeframes.filter { candidate ->
          quickTimeframes.none { it.apiValue == candidate.apiValue }
        }
        if (unpinned.isNotEmpty()) {
          item {
            HorizontalDivider(
              color = marketColors.divider,
              modifier = Modifier.padding(vertical = 6.dp),
            )
            Text(
              text = "Más temporalidades disponibles",
              color = marketColors.textSecondary,
              fontFamily = InterFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 12.sp,
            )
          }

          items(unpinned, key = { "unpinned_${it.apiValue}" }) { tf ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(marketColors.tabSurface)
                .border(1.dp, marketColors.border, RoundedCornerShape(6.dp))
                .clickable {
                  onSelectTimeframeNow(tf)
                  onDismiss()
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = tf.displayLabel,
                  color = marketColors.textPrimary,
                  fontFamily = InterFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 14.sp,
                )
                if (tf.isSeconds) {
                  Text(
                    text = "Segundos",
                    color = marketColors.gainPill,
                    fontFamily = InterFontFamily,
                    fontSize = 11.sp,
                  )
                }
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                if (tf.isCustom) {
                  IconButton(
                    onClick = { onRemoveCustomTimeframe(tf) },
                    modifier = Modifier.size(28.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Delete,
                      contentDescription = "Eliminar temporalidad",
                      tint = marketColors.lossPill,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(marketColors.accentCyanTint)
                    .border(1.dp, marketColors.accentCyan, RoundedCornerShape(4.dp))
                    .clickable { onToggleQuickTimeframe(tf) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                  Text(
                    text = "+ Acceso directo",
                    color = marketColors.accentCyan,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                  )
                }
              }
            }
          }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun SheetTabPill(
  text: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val marketColors = LocalMarketColors.current
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(5.dp))
      .background(if (selected) marketColors.accentCyanTint else marketColors.tabSurface)
      .border(
        1.dp,
        if (selected) marketColors.accentCyan else marketColors.border,
        RoundedCornerShape(5.dp),
      )
      .clickable { onClick() }
      .padding(vertical = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      color = if (selected) marketColors.accentCyan else marketColors.textSecondary,
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 13.sp,
    )
  }
}

private fun fmtEditable(value: Double): String {
  return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}

@Composable
internal fun ClearAllIndicatorsButton(
  addedCount: Int,
  onClick: () -> Unit,
  testTagName: String,
  modifier: Modifier = Modifier,
) {
  val marketColors = LocalMarketColors.current
  val hasAdded = addedCount > 0

  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .background(if (hasAdded) marketColors.lossPill.copy(alpha = 0.14f) else marketColors.tabSurface)
      .border(
        1.dp,
        if (hasAdded) marketColors.lossPill.copy(alpha = 0.72f) else marketColors.border,
        RoundedCornerShape(8.dp),
      )
      .clickable(enabled = hasAdded) { onClick() }
      .padding(horizontal = 12.dp, vertical = 10.dp)
      .testTag(testTagName),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.weight(1f),
    ) {
      Icon(
        imageVector = Icons.Rounded.DeleteSweep,
        contentDescription = "Quitar todos los indicadores añadidos",
        tint = if (hasAdded) marketColors.lossPill else marketColors.textMuted,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = if (hasAdded) "Quitar todos los indicadores añadidos" else "Sin indicadores añadidos",
        color = if (hasAdded) marketColors.lossPill else marketColors.textMuted,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.5.sp,
      )
    }

    if (hasAdded) {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(5.dp))
          .background(marketColors.lossPill)
          .padding(horizontal = 8.dp, vertical = 3.dp),
      ) {
        Text(
          text = "Quitar ($addedCount)",
          color = Color.White,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 11.sp,
        )
      }
    }
  }
}

@Composable
internal fun EmaManagerSection(
  emaSlots: List<EmaSlotConfig>,
  onAddEmaSlot: () -> Unit,
  onUpdateEmaSlotPeriod: (String, Int) -> Unit,
  onUpdateEmaSlotColor: (String, Long) -> Unit = { _, _ -> },
  onRemoveEmaSlot: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val marketColors = LocalMarketColors.current
  val canAddMore = emaSlots.size < EmaSlotConfig.MAX_EMAS
  val accentGold = Color(0xFFF5B731)
  var colorPickingSlotIndex by remember { mutableStateOf<Int?>(null) }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(marketColors.tabSurface)
      .border(
        1.dp,
        if (emaSlots.isNotEmpty()) accentGold.copy(alpha = 0.65f) else marketColors.border,
        RoundedCornerShape(10.dp),
      )
      .padding(12.dp)
      .testTag("ema_manager_section"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "Media Móvil Exponencial",
            color = accentGold,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
          )
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(4.dp))
              .background(accentGold.copy(alpha = 0.16f))
              .padding(horizontal = 6.dp, vertical = 1.dp),
          ) {
            Text(
              text = "${emaSlots.size}/${EmaSlotConfig.MAX_EMAS}",
              color = accentGold,
              fontFamily = RobotoMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 10.5.sp,
            )
          }
        }
        Text(
          text = "Hasta 4 EMAs · Toca el círculo de color para personalizarlo",
          color = marketColors.textSecondary,
          fontFamily = InterFontFamily,
          fontSize = 11.sp,
        )
      }

      Spacer(modifier = Modifier.width(8.dp))

      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(6.dp))
          .background(if (canAddMore) accentGold else marketColors.background)
          .border(
            1.dp,
            if (canAddMore) accentGold else marketColors.border,
            RoundedCornerShape(6.dp),
          )
          .clickable(enabled = canAddMore) { onAddEmaSlot() }
          .padding(horizontal = 10.dp, vertical = 7.dp)
          .testTag("add_ema_slot_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        if (canAddMore) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "Añadir EMA",
            tint = Color(0xFF071318),
            modifier = Modifier.size(14.dp),
          )
        }
        Text(
          text = if (canAddMore) "EMA" else "Máx. 4",
          color = if (canAddMore) Color(0xFF071318) else marketColors.textMuted,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 11.5.sp,
        )
      }
    }

    if (emaSlots.isNotEmpty()) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        emaSlots.forEachIndexed { index, slot ->
          EmaSlotEditorRow(
            index = index,
            slot = slot,
            onPeriodChange = { newPeriod -> onUpdateEmaSlotPeriod(slot.id, newPeriod) },
            onPickColorClick = { colorPickingSlotIndex = index },
            onRemove = { onRemoveEmaSlot(slot.id) },
          )
        }
      }
    }
  }

  val activeColorIndex = colorPickingSlotIndex
  val targetSlot = activeColorIndex?.let { emaSlots.getOrNull(it) }
  if (activeColorIndex != null && targetSlot != null) {
    EmaColorPickerDialog(
      emaLabel = "EMA ${activeColorIndex + 1}",
      period = targetSlot.period,
      initialColorHex = targetSlot.colorHex,
      onConfirmColor = { chosenHex ->
        onUpdateEmaSlotColor(targetSlot.id, chosenHex)
        colorPickingSlotIndex = null
      },
      onDismiss = { colorPickingSlotIndex = null },
    )
  }
}

@Composable
private fun EmaSlotEditorRow(
  index: Int,
  slot: EmaSlotConfig,
  onPeriodChange: (Int) -> Unit,
  onPickColorClick: () -> Unit,
  onRemove: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  var periodText by remember(slot.id) { mutableStateOf(slot.period.toString()) }
  var presetsExpanded by remember(slot.id) { mutableStateOf(false) }

  LaunchedEffect(slot.period) {
    val parsed = periodText.toIntOrNull()
    if (parsed != slot.period) {
      periodText = slot.period.toString()
    }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .background(marketColors.background.copy(alpha = 0.72f))
      .border(1.dp, slot.color.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
      .padding(horizontal = 10.dp, vertical = 8.dp)
      .testTag("ema_slot_row_$index"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      // Left: Tappable Color swatch button + EMA label (tap label to expand quick presets)
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(slot.color.copy(alpha = 0.16f))
            .border(1.dp, slot.color.copy(alpha = 0.65f), CircleShape)
            .clickable { onPickColorClick() }
            .testTag("ema_color_swatch_$index"),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier = Modifier
              .size(16.dp)
              .clip(CircleShape)
              .background(slot.color)
              .border(1.2.dp, Color.White.copy(alpha = 0.85f), CircleShape),
          )
        }
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { presetsExpanded = !presetsExpanded }
            .padding(horizontal = 3.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Text(
            text = "EMA ${index + 1}",
            color = marketColors.textPrimary,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
          )
          Icon(
            imageVector = if (presetsExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = "Períodos rápidos",
            tint = marketColors.textSecondary,
            modifier = Modifier.size(16.dp),
          )
        }
      }

      // Right: [ - ] [ numeric period input ] [ + ]  [ X ]
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(marketColors.tabSurface)
            .border(1.dp, marketColors.border, RoundedCornerShape(6.dp))
            .clickable {
              val next = (slot.period - 1).coerceAtLeast(EmaSlotConfig.MIN_PERIOD)
              onPeriodChange(next)
            }
            .testTag("ema_dec_$index"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Remove,
            contentDescription = "Disminuir período",
            tint = marketColors.textPrimary,
            modifier = Modifier.size(15.dp),
          )
        }

        Box(
          modifier = Modifier
            .width(56.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(marketColors.headerBackground)
            .border(1.dp, slot.color.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp),
          contentAlignment = Alignment.Center,
        ) {
          BasicTextField(
            value = periodText,
            onValueChange = { raw ->
              val digits = raw.filter { it.isDigit() }.take(3)
              periodText = digits
              val parsed = digits.toIntOrNull()
              if (parsed != null && parsed >= EmaSlotConfig.MIN_PERIOD) {
                onPeriodChange(parsed.coerceAtMost(EmaSlotConfig.MAX_PERIOD))
              }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            cursorBrush = SolidColor(slot.color),
            textStyle = TextStyle(
              color = slot.color,
              fontFamily = RobotoMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
              textAlign = TextAlign.Center,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("ema_period_input_$index"),
          )
        }

        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(marketColors.tabSurface)
            .border(1.dp, marketColors.border, RoundedCornerShape(6.dp))
            .clickable {
              val next = (slot.period + 1).coerceAtMost(EmaSlotConfig.MAX_PERIOD)
              onPeriodChange(next)
            }
            .testTag("ema_inc_$index"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "Aumentar período",
            tint = marketColors.textPrimary,
            modifier = Modifier.size(15.dp),
          )
        }

        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(marketColors.lossPill.copy(alpha = 0.16f))
            .border(1.dp, marketColors.lossPill.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .clickable { onRemove() }
            .testTag("ema_remove_$index"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Quitar EMA",
            tint = marketColors.lossPill,
            modifier = Modifier.size(15.dp),
          )
        }
      }
    }

    AnimatedVisibility(visible = presetsExpanded) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(slot.color.copy(alpha = 0.16f))
            .border(1.dp, slot.color.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
            .clickable { onPickColorClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Box(
            modifier = Modifier
              .size(9.dp)
              .clip(CircleShape)
              .background(slot.color),
          )
          Text(
            text = "Color",
            color = slot.color,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
          )
        }
        Text(
          text = "Rápido:",
          color = marketColors.textMuted,
          fontFamily = InterFontFamily,
          fontSize = 10.5.sp,
        )
        EmaSlotConfig.quickPeriodPresets.forEach { preset ->
          val selected = slot.period == preset
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(5.dp))
              .background(if (selected) slot.color.copy(alpha = 0.22f) else marketColors.tabSurface)
              .border(
                1.dp,
                if (selected) slot.color else marketColors.border,
                RoundedCornerShape(5.dp),
              )
              .clickable {
                periodText = preset.toString()
                onPeriodChange(preset)
              }
              .padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Text(
              text = preset.toString(),
              color = if (selected) slot.color else marketColors.textSecondary,
              fontFamily = RobotoMonoFontFamily,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              fontSize = 11.sp,
            )
          }
        }
      }
    }
  }
}
