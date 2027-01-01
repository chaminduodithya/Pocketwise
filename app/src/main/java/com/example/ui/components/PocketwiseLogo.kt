package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object PocketwiseBrandColors {
    val NavyDeep = Color(0xFF050B2E)
    val NavyMid = Color(0xFF0A2A7A)
    val BluePrimary = Color(0xFF0057D9)
    val BlueAccentDark = Color(0xFF4C9AFF)

    fun tileGradient(): Brush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to NavyDeep,
            0.52f to NavyMid,
            1.0f to BluePrimary
        ),
        start = Offset.Zero,
        end = Offset.Infinite
    )
}

/**
 * Concept 1 Pocketwise logo tile: minimalist white rounded wallet outline with
 * right-side card-slot dot on a deep navy-to-blue gradient rounded-square tile.
 * Drawn via Compose Canvas so it remains razor sharp at every size.
 */
@Composable
fun PocketwiseLogoTile(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    cornerRadius: Dp = size * 0.28f,
    elevation: Dp = 10.dp,
    contentDescriptionText: String = "Pocketwise logo"
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = PocketwiseBrandColors.BluePrimary.copy(alpha = 0.28f),
                spotColor = PocketwiseBrandColors.NavyDeep.copy(alpha = 0.36f)
            )
            .clip(shape)
            .background(PocketwiseBrandColors.tileGradient())
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.05f)
                    )
                ),
                shape = shape
            )
            .semantics {
                contentDescription = contentDescriptionText
                role = Role.Image
            },
        contentAlignment = Alignment.Center
    ) {
        PocketwiseWalletGlyph(
            color = Color.White,
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.16f)
        )
    }
}

/**
 * Standalone stroke-based minimalist wallet mark matching ic_pocketwise_wallet.xml.
 */
@Composable
fun PocketwiseWalletGlyph(
    modifier: Modifier = Modifier,
    color: Color = Color.White
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val s = minOf(sx, sy)
        val ox = (size.width - 24f * s) / 2f
        val oy = (size.height - 24f * s) / 2f
        val strokeWidth = 1.65f * s
        val stroke = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        // Outer rounded wallet body (matches 3.2..20.8 x 5.6..18.8, r=3.0)
        drawRoundRect(
            color = color,
            topLeft = Offset(ox + 3.2f * s, oy + 5.6f * s),
            size = Size(17.6f * s, 13.2f * s),
            cornerRadius = CornerRadius(3.0f * s, 3.0f * s),
            style = stroke
        )

        // Right-side card-slot pocket clasp
        val pocket = Path().apply {
            moveTo(ox + 20.8f * s, oy + 10.0f * s)
            lineTo(ox + 16.3f * s, oy + 10.0f * s)
            quadraticTo(
                ox + 14.1f * s,
                oy + 10.0f * s,
                ox + 14.1f * s,
                oy + 12.2f * s
            )
            quadraticTo(
                ox + 14.1f * s,
                oy + 14.4f * s,
                ox + 16.3f * s,
                oy + 14.4f * s
            )
            lineTo(ox + 20.8f * s, oy + 14.4f * s)
        }
        drawPath(path = pocket, color = color, style = stroke)

        // Small card-slot dot centered inside the clasp pocket
        drawCircle(
            color = color,
            radius = 0.90f * s,
            center = Offset(ox + 17.5f * s, oy + 12.2f * s)
        )
    }
}
