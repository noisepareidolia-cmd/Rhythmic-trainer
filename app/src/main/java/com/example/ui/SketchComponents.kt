package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.DrumVoice

/**
 * Draws subtle notebook-paper ruled horizontal lines and a vertical pencil margin line.
 */
fun Modifier.sketchPaperBackground(
  paperColor: Color,
  lineColor: Color,
): Modifier = this.drawBehind {
  drawRect(color = paperColor)
  val stepY = 26.dp.toPx()
  var y = stepY
  while (y < size.height) {
    drawLine(
      color = lineColor.copy(alpha = 0.28f),
      start = Offset(0f, y),
      end = Offset(size.width, y),
      strokeWidth = 0.8.dp.toPx(),
    )
    y += stepY
  }
  val marginX = 20.dp.toPx()
  drawLine(
    color = lineColor.copy(alpha = 0.35f),
    start = Offset(marginX, 0f),
    end = Offset(marginX, size.height),
    strokeWidth = 1.dp.toPx(),
  )
}

/**
 * Draws an organic double-stroked graphite pencil frame with slight hand-drawn corner overshoots.
 */
fun Modifier.pencilFrame(
  borderColor: Color,
  fillColor: Color = Color.Transparent,
  strokeWidth: Dp = 1.6.dp,
  seed: Int = 1,
  doubleStroke: Boolean = true,
  hatchFill: Boolean = false,
): Modifier = this.drawBehind {
  val w = size.width
  val h = size.height
  if (w <= 0f || h <= 0f) return@drawBehind

  if (fillColor != Color.Transparent) {
    drawRect(color = fillColor)
  }

  if (hatchFill) {
    drawDiagonalHatch(color = borderColor.copy(alpha = 0.14f), spacingPx = 7.dp.toPx(), strokePx = 1.dp.toPx())
  }

  val baseStroke = strokeWidth.toPx()
  val jitterA = ((seed * 37) % 5 - 2) * 0.65f
  val jitterB = ((seed * 53) % 5 - 2) * 0.65f
  val overshoot = 2.5.dp.toPx()

  val primaryPath =
    Path().apply {
      moveTo(-overshoot * 0.4f, 1.5f + jitterA)
      lineTo(w * 0.5f, 0.5f - jitterB * 0.5f)
      lineTo(w + overshoot * 0.5f, 1.2f - jitterA)

      moveTo(w - 1.2f + jitterB, -overshoot * 0.3f)
      lineTo(w - 0.5f - jitterA * 0.5f, h * 0.5f)
      lineTo(w - 1.5f - jitterB, h + overshoot * 0.4f)

      moveTo(w + overshoot * 0.3f, h - 1.2f + jitterA)
      lineTo(w * 0.5f, h - 0.4f + jitterB * 0.5f)
      lineTo(-overshoot * 0.5f, h - 1.4f - jitterA)

      moveTo(1.2f - jitterA, h + overshoot * 0.3f)
      lineTo(0.6f + jitterB * 0.5f, h * 0.5f)
      lineTo(1.4f + jitterA, -overshoot * 0.4f)
    }

  drawPath(
    path = primaryPath,
    color = borderColor,
    style = Stroke(width = baseStroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
  )

  if (doubleStroke) {
    val secondaryPath =
      Path().apply {
        moveTo(1f, 2.5f - jitterB * 0.6f)
        lineTo(w - 1f, 1.8f + jitterA * 0.6f)
        lineTo(w - 2.2f, h - 1.5f)
        lineTo(2.0f, h - 2.2f + jitterB * 0.6f)
        close()
      }
    drawPath(
      path = secondaryPath,
      color = borderColor.copy(alpha = 0.42f),
      style = Stroke(width = (baseStroke * 0.55f).coerceAtLeast(0.8f), cap = StrokeCap.Round),
    )
  }
}

private fun DrawScope.drawDiagonalHatch(
  color: Color,
  spacingPx: Float,
  strokePx: Float,
) {
  val maxDim = size.width + size.height
  var d = -size.height
  while (d < maxDim) {
    drawLine(
      color = color,
      start = Offset(d, 0f),
      end = Offset(d + size.height, size.height),
      strokeWidth = strokePx,
      cap = StrokeCap.Round,
    )
    d += spacingPx
  }
}

@Composable
fun SketchCard(
  modifier: Modifier = Modifier,
  seed: Int = 1,
  fillColor: Color = MaterialTheme.colorScheme.surface,
  borderColor: Color = MaterialTheme.colorScheme.outline,
  strokeWidth: Dp = 1.6.dp,
  hatchFill: Boolean = false,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier =
      modifier.pencilFrame(
        borderColor = borderColor,
        fillColor = fillColor,
        strokeWidth = strokeWidth,
        seed = seed,
        doubleStroke = true,
        hatchFill = hatchFill,
      ),
    content = content,
  )
}

/**
 * Monochrome hand-drawn step pad using distinct pencil textures per drum voice:
 * - KICK: solid dark graphite block
 * - SNARE: dense cross-hatched pencil block
 * - HI_HAT: single-hatched + hand-drawn X mark
 */
@Composable
fun SketchStepPad(
  voice: DrumVoice,
  isHit: Boolean,
  isPlayhead: Boolean,
  isBeatStart: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val ink = MaterialTheme.colorScheme.outline
  val faintInk = MaterialTheme.colorScheme.outlineVariant
  val paper = MaterialTheme.colorScheme.surface
  val shaded = MaterialTheme.colorScheme.surfaceContainerHigh

  Box(
    modifier =
      modifier
        .clip(MaterialTheme.shapes.small)
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height

      if (isHit) {
        when (voice) {
          DrumVoice.KICK -> {
            drawRect(color = ink)
            if (isPlayhead) {
              drawRect(
                color = paper,
                topLeft = Offset(3f, 3f),
                size = androidx.compose.ui.geometry.Size((w - 6f).coerceAtLeast(1f), (h - 6f).coerceAtLeast(1f)),
                style = Stroke(width = 1.8.dp.toPx()),
              )
            }
          }
          DrumVoice.SNARE -> {
            drawRect(color = shaded)
            val step = 4.5.dp.toPx()
            var x = -h
            while (x < w + h) {
              drawLine(
                color = ink,
                start = Offset(x, 0f),
                end = Offset(x + h, h),
                strokeWidth = 1.2.dp.toPx(),
              )
              drawLine(
                color = ink.copy(alpha = 0.78f),
                start = Offset(x + h, 0f),
                end = Offset(x, h),
                strokeWidth = 1.1.dp.toPx(),
              )
              x += step
            }
          }
          DrumVoice.HI_HAT -> {
            drawRect(color = paper)
            val step = 5.dp.toPx()
            var x = -h
            while (x < w + h) {
              drawLine(
                color = ink.copy(alpha = 0.55f),
                start = Offset(x, h),
                end = Offset(x + h, 0f),
                strokeWidth = 1.dp.toPx(),
              )
              x += step
            }
            val pad = 4.dp.toPx()
            drawLine(
              color = ink,
              start = Offset(pad, pad),
              end = Offset(w - pad, h - pad),
              strokeWidth = 1.7.dp.toPx(),
              cap = StrokeCap.Round,
            )
            drawLine(
              color = ink,
              start = Offset(w - pad, pad),
              end = Offset(pad, h - pad),
              strokeWidth = 1.7.dp.toPx(),
              cap = StrokeCap.Round,
            )
          }
        }
      } else {
        drawRect(color = if (isPlayhead) shaded else paper.copy(alpha = 0.75f))
      }

      val borderStroke =
        when {
          isPlayhead -> 2.4.dp.toPx()
          isHit -> 1.6.dp.toPx()
          isBeatStart -> 1.3.dp.toPx()
          else -> 0.9.dp.toPx()
        }
      val borderCol =
        when {
          isPlayhead || isHit -> ink
          isBeatStart -> ink.copy(alpha = 0.65f)
          else -> faintInk
        }

      drawRect(
        color = borderCol,
        style = Stroke(width = borderStroke),
      )
    }
  }
}

@Composable
fun SketchPencilDivider(modifier: Modifier = Modifier) {
  val ink = MaterialTheme.colorScheme.outlineVariant
  Canvas(modifier = modifier.padding(vertical = 2.dp)) {
    drawLine(
      color = ink,
      start = Offset(0f, size.height / 2f),
      end = Offset(size.width, size.height / 2f + 0.8f),
      strokeWidth = 1.2.dp.toPx(),
      cap = StrokeCap.Round,
    )
  }
}
