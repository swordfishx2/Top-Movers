package com.example.ui.chart

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChartDrawing
import com.example.data.model.DrawingColorPalette
import com.example.data.model.DrawingTool
import com.example.data.model.TradingViewDrawingSettings
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalMarketColors
import kotlin.math.roundToInt

enum class RailFlyoutGroup {
  LINES,
  POSITIONS,
  SHAPES,
  TRASH,
}

@Composable
fun TradingViewDrawingRail(
  activeTool: DrawingTool,
  settings: TradingViewDrawingSettings,
  drawingCount: Int,
  hasSelectedDrawing: Boolean,
  hasActiveRuler: Boolean,
  openFlyout: RailFlyoutGroup?,
  compact: Boolean = false,
  onSelectTool: (DrawingTool) -> Unit,
  onOpenFlyout: (RailFlyoutGroup, Rect) -> Unit,
  onToggleMagnet: () -> Unit,
  onToggleStayInDrawingMode: () -> Unit,
  onToggleLocked: () -> Unit,
  onToggleHidden: () -> Unit,
  onDeleteSelected: () -> Unit,
  onClearAll: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  val railWidth = if (compact) 40.dp else 44.dp
  val btnSize = if (compact) 32.dp else 36.dp
  val glyphSize = if (compact) 18.dp else 20.dp

  Column(
    modifier = Modifier
      .width(railWidth)
      .fillMaxHeight()
      .background(marketColors.headerBackground)
      .verticalScroll(rememberScrollState())
      .padding(vertical = 6.dp)
      .testTag("tradingview_drawing_rail"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp),
  ) {
    // 1. Crosshair / Mover
    RailToolButton(
      glyph = RailGlyphType.TOOL(DrawingTool.PAN),
      contentDescription = DrawingTool.PAN.labelEs,
      selected = activeTool == DrawingTool.PAN,
      hasSubMenu = false,
      btnSize = btnSize,
      glyphSize = glyphSize,
      testTag = "tool_pan",
      onClick = { onSelectTool(DrawingTool.PAN) },
    )

    // 2. Line Tools Group (Trend Line, Ray, Horizontal, Vertical)
    var linesBounds by remember { mutableStateOf(Rect.Zero) }
    RailToolButton(
      glyph = RailGlyphType.TOOL(settings.activeLineTool),
      contentDescription = settings.activeLineTool.labelEs,
      selected = activeTool.isLineGroup || openFlyout == RailFlyoutGroup.LINES,
      hasSubMenu = true,
      btnSize = btnSize,
      glyphSize = glyphSize,
      testTag = "tool_line_group",
      onBoundsChanged = { linesBounds = it },
      onClick = {
        if (activeTool.isLineGroup) {
          onOpenFlyout(RailFlyoutGroup.LINES, linesBounds)
        } else {
          onSelectTool(settings.activeLineTool)
        }
      },
      onLongClick = { onOpenFlyout(RailFlyoutGroup.LINES, linesBounds) },
    )

    // 3. Fib Retracement
    RailToolButton(
      glyph = RailGlyphType.TOOL(DrawingTool.FIB_RETRACEMENT),
      contentDescription = DrawingTool.FIB_RETRACEMENT.labelEs,
      selected = activeTool == DrawingTool.FIB_RETRACEMENT,
      hasSubMenu = false,
      btnSize = btnSize,
      glyphSize = glyphSize,
      testTag = "tool_fib_retracement",
      onClick = { onSelectTool(DrawingTool.FIB_RETRACEMENT) },
    )

    // 4. Risk / Reward Position Group (Long / Short)
    var posBounds by remember { mutableStateOf(Rect.Zero) }
    RailToolButton(
      glyph = RailGlyphType.TOOL(settings.activePositionTool),
      contentDescription = settings.activePositionTool.labelEs,
      selected = activeTool.isPositionGroup || openFlyout == RailFlyoutGroup.POSITIONS,
      hasSubMenu = true,
      btnSize = btnSize,
      glyphSize = glyphSize,
      testTag = "tool_position_group",
      onBoundsChanged = { posBounds = it },
      onClick = {
        if (activeTool.isPositionGroup) {
          onOpenFlyout(RailFlyoutGroup.POSITIONS, posBounds)
        } else {
          onSelectTool(settings.activePositionTool)
        }
      },
      onLongClick = { onOpenFlyout(RailFlyoutGroup.POSITIONS, posBounds) },
    )

    // 5. Brush & Shapes Group (Brush / Rectangle)
    var shapeBounds by remember { mutableStateOf(Rect.Zero) }
    RailToolButton(
      glyph = RailGlyphType.TOOL(settings.activeShapeTool),
      contentDescription = settings.activeShapeTool.labelEs,
      selected = activeTool.isShapeGroup || openFlyout == RailFlyoutGroup.SHAPES,
      hasSubMenu = true,
      btnSize = btnSize,
      glyphSize = glyphSize,
      testTag = "tool_shape_group",
      onBoundsChanged = { shapeBounds = it },
      onClick = {
        if (activeTool.isShapeGroup) {
          onOpenFlyout(RailFlyoutGroup.SHAPES, shapeBounds)
        } else {
          onSelectTool(settings.activeShapeTool)
        }
      },
      onLongClick = { onOpenFlyout(RailFlyoutGroup.SHAPES, shapeBounds) },
    )

    // 6. Text Annotation
    RailToolButton(
      glyph = RailGlyphType.TOOL(DrawingTool.TEXT),
      contentDescription = DrawingTool.TEXT.labelEs,
      selected = activeTool == DrawingTool.TEXT,
      hasSubMenu = false,
      btnSize = btnSize,
      glyphSize = glyphSize,
      testTag = "tool_text",
      onClick = { onSelectTool(DrawingTool.TEXT) },
    )

    HorizontalDivider(
      color = marketColors.divider,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
    )

    // 7. Ruler / Measure
    RailToolButton(
      glyph = RailGlyphType.TOOL(DrawingTool.RULER),
      contentDescription = DrawingTool.RULER.labelEs,
      selected = activeTool == DrawingTool.RULER,
      hasSubMenu = false,
      btnSize = btnSize,
      glyphSize = glyphSize,
      testTag = "tool_ruler",
      onClick = { onSelectTool(DrawingTool.RULER) },
    )

    // 8. Zoom In
    RailToolButton(
      glyph = RailGlyphType.TOOL(DrawingTool.ZOOM),
      contentDescription = DrawingTool.ZOOM.labelEs,
      selected = activeTool == DrawingTool.ZOOM,
      hasSubMenu = false,
      btnSize = btnSize,
      glyphSize = glyphSize,
      testTag = "tool_zoom",
      onClick = { onSelectTool(DrawingTool.ZOOM) },
    )

    HorizontalDivider(
      color = marketColors.divider,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
    )

    // 9. Magnet Mode
    RailToolButton(
      glyph = RailGlyphType.MAGNET,
      contentDescription = "Modo Imán (OHLC)",
      selected = settings.magnetEnabled,
      hasSubMenu = false,
      btnSize = btnSize,
      glyphSize = glyphSize,
      testTag = "tool_magnet",
      onClick = onToggleMagnet,
    )

    // 10. Stay in Drawing Mode
    RailToolButton(
      glyph = RailGlyphType.STAY_DRAWING,
      contentDescription = "Permanecer en modo dibujo",
      selected = settings.stayInDrawingMode,
      hasSubMenu = false,
      btnSize = btnSize,
      glyphSize = glyphSize,
      testTag = "tool_stay_drawing",
      onClick = onToggleStayInDrawingMode,
    )

    // 11. Lock All Drawings
    RailToolButton(
      glyph = RailGlyphType.LOCK_ALL(settings.drawingsLocked),
      contentDescription = "Bloquear todos los dibujos",
      selected = settings.drawingsLocked,
      hasSubMenu = false,
      btnSize = btnSize,
      glyphSize = glyphSize,
      testTag = "tool_lock_all",
      onClick = onToggleLocked,
    )

    // 12. Hide All Drawings
    RailToolButton(
      glyph = RailGlyphType.HIDE_ALL(settings.drawingsHidden),
      contentDescription = "Ocultar dibujos",
      selected = settings.drawingsHidden,
      hasSubMenu = false,
      btnSize = btnSize,
      glyphSize = glyphSize,
      testTag = "tool_hide_all",
      onClick = onToggleHidden,
    )

    HorizontalDivider(
      color = marketColors.divider,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
    )

    // 13. Trash / Delete menu
    var trashBounds by remember { mutableStateOf(Rect.Zero) }
    val trashActive = drawingCount > 0 || hasActiveRuler || hasSelectedDrawing
    RailToolButton(
      glyph = RailGlyphType.TRASH,
      contentDescription = "Eliminar dibujos",
      selected = openFlyout == RailFlyoutGroup.TRASH,
      tintOverride = if (hasSelectedDrawing) marketColors.lossPill else if (trashActive) marketColors.textPrimary else marketColors.textMuted,
      hasSubMenu = trashActive,
      btnSize = btnSize,
      glyphSize = glyphSize,
      testTag = "tool_trash",
      onBoundsChanged = { trashBounds = it },
      onClick = {
        if (hasSelectedDrawing && drawingCount <= 1) {
          onDeleteSelected()
        } else if (trashActive) {
          onOpenFlyout(RailFlyoutGroup.TRASH, trashBounds)
        } else {
          onClearAll()
        }
      },
      onLongClick = { onOpenFlyout(RailFlyoutGroup.TRASH, trashBounds) },
    )
  }
}

sealed interface RailGlyphType {
  data class TOOL(val tool: DrawingTool) : RailGlyphType
  data object MAGNET : RailGlyphType
  data object STAY_DRAWING : RailGlyphType
  data class LOCK_ALL(val locked: Boolean) : RailGlyphType
  data class HIDE_ALL(val hidden: Boolean) : RailGlyphType
  data object TRASH : RailGlyphType
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RailToolButton(
  glyph: RailGlyphType,
  contentDescription: String,
  selected: Boolean,
  hasSubMenu: Boolean,
  btnSize: androidx.compose.ui.unit.Dp,
  glyphSize: androidx.compose.ui.unit.Dp,
  testTag: String,
  tintOverride: Color? = null,
  onBoundsChanged: ((Rect) -> Unit)? = null,
  onClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
) {
  val marketColors = LocalMarketColors.current
  val bgColor = if (selected) marketColors.tabSurface else Color.Transparent
  val borderColor = if (selected) marketColors.accentCyan.copy(alpha = 0.6f) else Color.Transparent
  val strokeColor = tintOverride ?: if (selected) marketColors.accentCyan else marketColors.textSecondary

  Box(
    modifier = Modifier
      .size(btnSize)
      .clip(RoundedCornerShape(7.dp))
      .background(bgColor)
      .border(if (selected) 1.dp else 0.dp, borderColor, RoundedCornerShape(7.dp))
      .then(
        if (onBoundsChanged != null) {
          Modifier.onGloballyPositioned { onBoundsChanged(it.boundsInWindow()) }
        } else {
          Modifier
        },
      )
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick,
      )
      .semantics { this.contentDescription = contentDescription }
      .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    TradingViewGlyph(
      glyph = glyph,
      color = strokeColor,
      modifier = Modifier.size(glyphSize),
    )

    if (hasSubMenu) {
      Canvas(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(3.dp)
          .size(4.5.dp),
      ) {
        val p = Path().apply {
          moveTo(size.width, 0f)
          lineTo(size.width, size.height)
          lineTo(0f, size.height)
          close()
        }
        drawPath(p, color = strokeColor.copy(alpha = 0.85f))
      }
    }
  }
}

@Composable
fun TradingViewFlyoutOverlay(
  group: RailFlyoutGroup,
  anchorBoundsInWindow: Rect,
  rootBoundsInWindow: Rect,
  activeTool: DrawingTool,
  drawingCount: Int,
  hasSelectedDrawing: Boolean,
  onSelectTool: (DrawingTool) -> Unit,
  onDeleteSelected: () -> Unit,
  onUndo: () -> Unit,
  onClearAll: () -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)
  val marketColors = LocalMarketColors.current
  val density = LocalDensity.current
  val gapPx = with(density) { 6.dp.roundToPx() }
  val rawX = (anchorBoundsInWindow.right - rootBoundsInWindow.left + gapPx).roundToInt().coerceAtLeast(8)
  val rawY = (anchorBoundsInWindow.top - rootBoundsInWindow.top).roundToInt().coerceAtLeast(8)
  val maxY = (rootBoundsInWindow.height - with(density) { 210.dp.toPx() }).roundToInt().coerceAtLeast(8)
  val clampedY = rawY.coerceIn(8, maxY)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
      ) { onDismiss() },
  ) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = marketColors.headerBackground,
      shadowElevation = 10.dp,
      modifier = Modifier
        .offset { IntOffset(rawX, clampedY) }
        .width(204.dp)
        .border(1.dp, marketColors.border, RoundedCornerShape(10.dp))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
        ) {},
    ) {
      Column(modifier = Modifier.padding(vertical = 5.dp)) {
        when (group) {
          RailFlyoutGroup.LINES -> {
            listOf(
              DrawingTool.TREND_LINE,
              DrawingTool.RAY,
              DrawingTool.HORIZONTAL_LINE,
              DrawingTool.VERTICAL_LINE,
            ).forEach { tool ->
              FlyoutToolRow(
                tool = tool,
                selected = activeTool == tool,
                onClick = {
                  onSelectTool(tool)
                  onDismiss()
                },
              )
            }
          }

          RailFlyoutGroup.POSITIONS -> {
            listOf(
              DrawingTool.LONG_POSITION,
              DrawingTool.SHORT_POSITION,
            ).forEach { tool ->
              FlyoutToolRow(
                tool = tool,
                selected = activeTool == tool,
                onClick = {
                  onSelectTool(tool)
                  onDismiss()
                },
              )
            }
          }

          RailFlyoutGroup.SHAPES -> {
            listOf(
              DrawingTool.BRUSH,
              DrawingTool.RECTANGLE,
            ).forEach { tool ->
              FlyoutToolRow(
                tool = tool,
                selected = activeTool == tool,
                onClick = {
                  onSelectTool(tool)
                  onDismiss()
                },
              )
            }
          }

          RailFlyoutGroup.TRASH -> {
            if (hasSelectedDrawing) {
              FlyoutActionRow(
                icon = Icons.Rounded.DeleteOutline,
                label = "Eliminar seleccionado",
                tint = marketColors.lossPill,
                onClick = {
                  onDeleteSelected()
                  onDismiss()
                },
              )
            }
            if (drawingCount > 0) {
              FlyoutActionRow(
                icon = Icons.AutoMirrored.Rounded.Undo,
                label = "Deshacer último",
                tint = marketColors.textPrimary,
                onClick = {
                  onUndo()
                  onDismiss()
                },
              )
            }
            FlyoutActionRow(
              icon = Icons.Rounded.DeleteSweep,
              label = if (drawingCount > 0) "Eliminar todos ($drawingCount)" else "Limpiar regla",
              tint = marketColors.lossPill,
              onClick = {
                onClearAll()
                onDismiss()
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FlyoutToolRow(
  tool: DrawingTool,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  val fg = if (selected) marketColors.accentCyan else marketColors.textPrimary
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(if (selected) marketColors.accentCyanTint else Color.Transparent)
      .clickable { onClick() }
      .padding(horizontal = 12.dp, vertical = 9.dp)
      .testTag("flyout_tool_${tool.name.lowercase()}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    TradingViewGlyph(
      glyph = RailGlyphType.TOOL(tool),
      color = fg,
      modifier = Modifier.size(18.dp),
    )
    Text(
      text = tool.labelEs,
      color = fg,
      fontFamily = InterFontFamily,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      fontSize = 13.sp,
      modifier = Modifier.weight(1f),
    )
    if (selected) {
      Icon(
        imageVector = Icons.Rounded.Check,
        contentDescription = null,
        tint = marketColors.accentCyan,
        modifier = Modifier.size(15.dp),
      )
    }
  }
}

@Composable
private fun FlyoutActionRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  tint: Color,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onClick() }
      .padding(horizontal = 12.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size(17.dp),
    )
    Text(
      text = label,
      color = tint,
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 13.sp,
    )
  }
}

@Composable
fun SelectedDrawingFloatingBar(
  drawing: ChartDrawing,
  onUpdateDrawing: (ChartDrawing) -> Unit,
  onEditText: () -> Unit,
  onDelete: () -> Unit,
  onDeselect: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val marketColors = LocalMarketColors.current
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = marketColors.headerBackground.copy(alpha = 0.96f),
    shadowElevation = 6.dp,
    modifier = modifier
      .border(1.dp, marketColors.border, RoundedCornerShape(10.dp))
      .testTag("selected_drawing_bar"),
  ) {
    Row(
      modifier = Modifier
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 8.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = drawing.tool.labelEs,
        color = marketColors.textPrimary,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
      )

      DrawingColorPalette.colors.forEach { colorHex ->
        val isSelected = drawing.colorHex == colorHex
        Box(
          modifier = Modifier
            .size(17.dp)
            .clip(CircleShape)
            .background(Color(colorHex))
            .border(
              width = if (isSelected) 2.dp else 0.8.dp,
              color = if (isSelected) Color.White else marketColors.border,
              shape = CircleShape,
            )
            .clickable {
              onUpdateDrawing(drawing.copy(colorHex = colorHex))
            },
        )
      }

      if (drawing.tool == DrawingTool.TEXT) {
        Box(
          modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(marketColors.tabSurface)
            .clickable { onEditText() },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = "Editar texto",
            tint = marketColors.accentCyan,
            modifier = Modifier.size(14.dp),
          )
        }
      }

      Box(
        modifier = Modifier
          .size(26.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(if (drawing.locked) marketColors.accentCyanTint else marketColors.tabSurface)
          .clickable { onUpdateDrawing(drawing.copy(locked = !drawing.locked)) },
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (drawing.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
          contentDescription = if (drawing.locked) "Desbloquear dibujo" else "Bloquear dibujo",
          tint = if (drawing.locked) marketColors.accentCyan else marketColors.textSecondary,
          modifier = Modifier.size(14.dp),
        )
      }

      Box(
        modifier = Modifier
          .size(26.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(marketColors.lossPill.copy(alpha = 0.16f))
          .clickable { onDelete() }
          .testTag("delete_selected_drawing_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = "Eliminar dibujo seleccionado",
          tint = marketColors.lossPill,
          modifier = Modifier.size(15.dp),
        )
      }

      Box(
        modifier = Modifier
          .size(24.dp)
          .clip(RoundedCornerShape(6.dp))
          .clickable { onDeselect() },
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = "Cerrar barra",
          tint = marketColors.textSecondary,
          modifier = Modifier.size(14.dp),
        )
      }
    }
  }
}

@Composable
fun ChartTextAnnotationDialog(
  initialText: String,
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  var textValue by remember(initialText) { mutableStateOf(initialText) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = marketColors.headerBackground,
    title = {
      Text(
        text = if (initialText.isBlank()) "Agregar texto en gráfico" else "Editar texto",
        color = marketColors.textPrimary,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
      )
    },
    text = {
      OutlinedTextField(
        value = textValue,
        onValueChange = { textValue = it },
        singleLine = true,
        placeholder = {
          Text(
            text = "Ej. Soporte, Entrada, TP1…",
            color = marketColors.textMuted,
            fontFamily = InterFontFamily,
            fontSize = 13.sp,
          )
        },
        colors = OutlinedTextFieldDefaults.colors(
          focusedTextColor = marketColors.textPrimary,
          unfocusedTextColor = marketColors.textPrimary,
          focusedBorderColor = marketColors.accentCyan,
          unfocusedBorderColor = marketColors.border,
          cursorColor = marketColors.accentCyan,
        ),
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      TextButton(
        onClick = {
          val trimmed = textValue.trim()
          if (trimmed.isNotEmpty()) {
            onConfirm(trimmed)
          } else {
            onDismiss()
          }
        },
      ) {
        Text(
          text = "Guardar",
          color = marketColors.accentCyan,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(
          text = "Cancelar",
          color = marketColors.textSecondary,
          fontFamily = InterFontFamily,
        )
      }
    },
  )
}

@Composable
private fun TradingViewGlyph(
  glyph: RailGlyphType,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val sw = 1.4.dp.toPx()
    when (glyph) {
      is RailGlyphType.TOOL -> drawToolGlyph(glyph.tool, color, w, h, sw)
      RailGlyphType.MAGNET -> drawMagnetGlyph(color, w, h, sw)
      RailGlyphType.STAY_DRAWING -> drawStayDrawingGlyph(color, w, h, sw)
      is RailGlyphType.LOCK_ALL -> drawPadlockGlyph(color, w, h, sw, glyph.locked)
      is RailGlyphType.HIDE_ALL -> drawEyeGlyph(color, w, h, sw, glyph.hidden)
      RailGlyphType.TRASH -> drawTrashGlyph(color, w, h, sw)
    }
  }
}

private fun DrawScope.drawToolGlyph(
  tool: DrawingTool,
  color: Color,
  w: Float,
  h: Float,
  sw: Float,
) {
  when (tool) {
    DrawingTool.PAN -> {
      val cx = w * 0.5f
      val cy = h * 0.5f
      val gap = w * 0.14f
      drawLine(color, Offset(cx, h * 0.12f), Offset(cx, cy - gap), sw, StrokeCap.Round)
      drawLine(color, Offset(cx, cy + gap), Offset(cx, h * 0.88f), sw, StrokeCap.Round)
      drawLine(color, Offset(w * 0.12f, cy), Offset(cx - gap, cy), sw, StrokeCap.Round)
      drawLine(color, Offset(cx + gap, cy), Offset(w * 0.88f, cy), sw, StrokeCap.Round)
    }

    DrawingTool.TREND_LINE -> {
      val p1 = Offset(w * 0.22f, h * 0.78f)
      val p2 = Offset(w * 0.78f, h * 0.22f)
      drawLine(color, p1, p2, sw, StrokeCap.Round)
      drawCircle(color, radius = 2.1.dp.toPx(), center = p1, style = Stroke(sw))
      drawCircle(color, radius = 2.1.dp.toPx(), center = p2, style = Stroke(sw))
    }

    DrawingTool.RAY -> {
      val p1 = Offset(w * 0.20f, h * 0.78f)
      val p2 = Offset(w * 0.55f, h * 0.45f)
      drawLine(color, p1, Offset(w * 0.86f, h * 0.16f), sw, StrokeCap.Round)
      drawCircle(color, radius = 2.1.dp.toPx(), center = p1, style = Stroke(sw))
      drawCircle(color, radius = 2.dp.toPx(), center = p2, style = Stroke(sw))
    }

    DrawingTool.HORIZONTAL_LINE -> {
      val y = h * 0.5f
      drawLine(color, Offset(w * 0.12f, y), Offset(w * 0.88f, y), sw, StrokeCap.Round)
      drawCircle(color, radius = 2.1.dp.toPx(), center = Offset(w * 0.5f, y), style = Stroke(sw))
    }

    DrawingTool.VERTICAL_LINE -> {
      val x = w * 0.5f
      drawLine(color, Offset(x, h * 0.12f), Offset(x, h * 0.88f), sw, StrokeCap.Round)
      drawCircle(color, radius = 2.1.dp.toPx(), center = Offset(x, h * 0.5f), style = Stroke(sw))
    }

    DrawingTool.FIB_RETRACEMENT -> {
      val ys = listOf(0.22f, 0.41f, 0.60f, 0.79f)
      ys.forEachIndexed { idx, yf ->
        val y = h * yf
        drawLine(color, Offset(w * 0.15f, y), Offset(w * 0.85f, y), sw * 0.9f, StrokeCap.Round)
        if (idx == 0) {
          drawCircle(color, radius = 1.9.dp.toPx(), center = Offset(w * 0.72f, y), style = Stroke(sw * 0.9f))
        } else if (idx == 3) {
          drawCircle(color, radius = 1.9.dp.toPx(), center = Offset(w * 0.28f, y), style = Stroke(sw * 0.9f))
        }
      }
    }

    DrawingTool.LONG_POSITION, DrawingTool.SHORT_POSITION -> {
      val isLong = tool == DrawingTool.LONG_POSITION
      drawLine(color, Offset(w * 0.20f, h * 0.25f), Offset(w * 0.85f, h * 0.25f), sw * 0.95f, StrokeCap.Round)
      drawLine(color, Offset(w * 0.20f, h * 0.75f), Offset(w * 0.85f, h * 0.75f), sw * 0.95f, StrokeCap.Round)
      drawCircle(color, radius = 1.9.dp.toPx(), center = Offset(w * 0.20f, h * 0.25f), style = Stroke(sw * 0.95f))
      drawCircle(color, radius = 1.9.dp.toPx(), center = Offset(w * 0.20f, h * 0.75f), style = Stroke(sw * 0.95f))
      val labelPath = Path().apply {
        if (isLong) {
          moveTo(w * 0.43f, h * 0.41f)
          lineTo(w * 0.43f, h * 0.59f)
          lineTo(w * 0.60f, h * 0.59f)
        } else {
          moveTo(w * 0.58f, h * 0.42f)
          lineTo(w * 0.44f, h * 0.42f)
          lineTo(w * 0.44f, h * 0.50f)
          lineTo(w * 0.58f, h * 0.50f)
          lineTo(w * 0.58f, h * 0.59f)
          lineTo(w * 0.44f, h * 0.59f)
        }
      }
      drawPath(labelPath, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    DrawingTool.BRUSH -> {
      val path = Path().apply {
        moveTo(w * 0.78f, h * 0.20f)
        lineTo(w * 0.45f, h * 0.53f)
        quadraticTo(w * 0.26f, h * 0.55f, w * 0.22f, h * 0.78f)
        quadraticTo(w * 0.46f, h * 0.78f, w * 0.52f, h * 0.60f)
        lineTo(w * 0.84f, h * 0.27f)
      }
      drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    DrawingTool.RECTANGLE -> {
      drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.18f, h * 0.24f),
        size = Size(w * 0.64f, h * 0.52f),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
        style = Stroke(sw),
      )
    }

    DrawingTool.TEXT -> {
      drawLine(color, Offset(w * 0.24f, h * 0.24f), Offset(w * 0.76f, h * 0.24f), sw, StrokeCap.Round)
      drawLine(color, Offset(w * 0.50f, h * 0.24f), Offset(w * 0.50f, h * 0.78f), sw, StrokeCap.Round)
      drawLine(color, Offset(w * 0.39f, h * 0.78f), Offset(w * 0.61f, h * 0.78f), sw, StrokeCap.Round)
    }

    DrawingTool.RULER -> {
      val path = Path().apply {
        moveTo(w * 0.16f, h * 0.66f)
        lineTo(w * 0.68f, h * 0.14f)
        lineTo(w * 0.86f, h * 0.32f)
        lineTo(w * 0.34f, h * 0.84f)
        close()
      }
      drawPath(path, color, style = Stroke(sw, join = StrokeJoin.Round))
      drawLine(color, Offset(w * 0.34f, h * 0.48f), Offset(w * 0.42f, h * 0.56f), sw * 0.85f)
      drawLine(color, Offset(w * 0.46f, h * 0.36f), Offset(w * 0.54f, h * 0.44f), sw * 0.85f)
      drawLine(color, Offset(w * 0.58f, h * 0.24f), Offset(w * 0.66f, h * 0.32f), sw * 0.85f)
    }

    DrawingTool.ZOOM -> {
      val c = Offset(w * 0.44f, h * 0.44f)
      val r = w * 0.25f
      drawCircle(color, radius = r, center = c, style = Stroke(sw))
      drawLine(color, Offset(c.x + r * 0.72f, c.y + r * 0.72f), Offset(w * 0.84f, h * 0.84f), sw, StrokeCap.Round)
      drawLine(color, Offset(c.x - r * 0.45f, c.y), Offset(c.x + r * 0.45f, c.y), sw * 0.9f, StrokeCap.Round)
      drawLine(color, Offset(c.x, c.y - r * 0.45f), Offset(c.x, c.y + r * 0.45f), sw * 0.9f, StrokeCap.Round)
    }
  }
}

private fun DrawScope.drawMagnetGlyph(color: Color, w: Float, h: Float, sw: Float) {
  val path = Path().apply {
    moveTo(w * 0.28f, h * 0.78f)
    lineTo(w * 0.28f, h * 0.42f)
    arcTo(
      rect = Rect(w * 0.28f, h * 0.20f, w * 0.72f, h * 0.62f),
      startAngleDegrees = 180f,
      sweepAngleDegrees = 180f,
      forceMoveTo = false,
    )
    lineTo(w * 0.72f, h * 0.78f)
  }
  drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round))
  drawLine(color, Offset(w * 0.22f, h * 0.66f), Offset(w * 0.34f, h * 0.66f), sw)
  drawLine(color, Offset(w * 0.66f, h * 0.66f), Offset(w * 0.78f, h * 0.66f), sw)
}

private fun DrawScope.drawStayDrawingGlyph(color: Color, w: Float, h: Float, sw: Float) {
  // Pencil diagonal
  val pencil = Path().apply {
    moveTo(w * 0.20f, h * 0.74f)
    lineTo(w * 0.22f, h * 0.58f)
    lineTo(w * 0.62f, h * 0.18f)
    lineTo(w * 0.74f, h * 0.30f)
    lineTo(w * 0.34f, h * 0.70f)
    close()
  }
  drawPath(pencil, color, style = Stroke(sw * 0.9f, join = StrokeJoin.Round))
  // Small lock bottom-right
  drawRoundRect(
    color = color,
    topLeft = Offset(w * 0.56f, h * 0.56f),
    size = Size(w * 0.28f, h * 0.24f),
    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
    style = Stroke(sw * 0.9f),
  )
  drawArc(
    color = color,
    startAngle = 180f,
    sweepAngle = 180f,
    useCenter = false,
    topLeft = Offset(w * 0.61f, h * 0.44f),
    size = Size(w * 0.18f, h * 0.20f),
    style = Stroke(sw * 0.9f, cap = StrokeCap.Round),
  )
}

private fun DrawScope.drawPadlockGlyph(
  color: Color,
  w: Float,
  h: Float,
  sw: Float,
  locked: Boolean,
) {
  drawRoundRect(
    color = color,
    topLeft = Offset(w * 0.24f, h * 0.44f),
    size = Size(w * 0.52f, h * 0.38f),
    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
    style = Stroke(sw),
  )
  drawArc(
    color = color,
    startAngle = if (locked) 180f else 195f,
    sweepAngle = if (locked) 180f else 145f,
    useCenter = false,
    topLeft = Offset(w * 0.32f, if (locked) h * 0.18f else h * 0.15f),
    size = Size(w * 0.36f, h * 0.34f),
    style = Stroke(sw, cap = StrokeCap.Round),
  )
  drawCircle(color = color, radius = 1.6.dp.toPx(), center = Offset(w * 0.5f, h * 0.63f))
}

private fun DrawScope.drawEyeGlyph(
  color: Color,
  w: Float,
  h: Float,
  sw: Float,
  hidden: Boolean,
) {
  val eyePath = Path().apply {
    moveTo(w * 0.14f, h * 0.5f)
    quadraticTo(w * 0.5f, h * 0.20f, w * 0.86f, h * 0.5f)
    quadraticTo(w * 0.5f, h * 0.80f, w * 0.14f, h * 0.5f)
  }
  drawPath(eyePath, color, style = Stroke(sw, join = StrokeJoin.Round))
  drawCircle(color = color, radius = w * 0.12f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(sw))
  if (hidden) {
    drawLine(color, Offset(w * 0.20f, h * 0.80f), Offset(w * 0.80f, h * 0.20f), sw, StrokeCap.Round)
  }
}

private fun DrawScope.drawTrashGlyph(color: Color, w: Float, h: Float, sw: Float) {
  drawLine(color, Offset(w * 0.20f, h * 0.28f), Offset(w * 0.80f, h * 0.28f), sw, StrokeCap.Round)
  drawLine(color, Offset(w * 0.38f, h * 0.18f), Offset(w * 0.62f, h * 0.18f), sw, StrokeCap.Round)
  val bin = Path().apply {
    moveTo(w * 0.28f, h * 0.28f)
    lineTo(w * 0.33f, h * 0.82f)
    lineTo(w * 0.67f, h * 0.82f)
    lineTo(w * 0.72f, h * 0.28f)
  }
  drawPath(bin, color, style = Stroke(sw, join = StrokeJoin.Round))
  drawLine(color, Offset(w * 0.44f, h * 0.42f), Offset(w * 0.45f, h * 0.70f), sw * 0.85f, StrokeCap.Round)
  drawLine(color, Offset(w * 0.56f, h * 0.42f), Offset(w * 0.55f, h * 0.70f), sw * 0.85f, StrokeCap.Round)
}
