package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DarkGlassCanvasBottom
import com.example.ui.theme.DarkGlassCanvasMid
import com.example.ui.theme.DarkGlassCanvasTop
import com.example.ui.theme.DashboardCornerStyle
import com.example.ui.theme.DashboardLayoutStyle
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassCanvasLavender
import com.example.ui.theme.GlassCanvasMint
import com.example.ui.theme.GlassCanvasSky
import com.example.ui.theme.GlassGlowLavender
import com.example.ui.theme.GlassGlowMint
import com.example.ui.theme.GlassGlowSky
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.GlassSurfaceLight
import com.example.ui.theme.GlassSurfaceSubtle
import com.example.ui.theme.LocalDashboardTheme

/**
 * Adaptive backdrop responding to the user's selected LayoutStyle (Bento, Glass, Flat, Brutal)
 * and Dark/Light Mode. Defaults to a crisp Obsidian Dark Pro wallet canvas.
 */
@Composable
fun SoftGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val themePalette = LocalDashboardTheme.current
    val bgBrush = when {
        themePalette.layoutStyle == DashboardLayoutStyle.GLASS && themePalette.isDark -> Brush.linearGradient(
            colors = listOf(DarkGlassCanvasTop, DarkGlassCanvasMid, DarkGlassCanvasBottom)
        )
        themePalette.layoutStyle == DashboardLayoutStyle.GLASS && !themePalette.isDark -> Brush.linearGradient(
            colors = listOf(GlassCanvasMint, GlassCanvasSky, GlassCanvasLavender)
        )
        else -> Brush.linearGradient(
            colors = listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)
        )
    }

    Box(modifier = modifier.background(bgBrush)) {
        when (themePalette.layoutStyle) {
            DashboardLayoutStyle.GLASS -> {
                val glowAlphaTop = if (themePalette.isDark) 0.22f else 0.42f
                val glowAlphaMid = if (themePalette.isDark) 0.16f else 0.36f
                val glowAlphaBot = if (themePalette.isDark) 0.18f else 0.38f
                val topOrb = if (themePalette.isDark) themePalette.primary else GlassGlowMint
                val midOrb = if (themePalette.isDark) themePalette.heroGradientEnd else GlassGlowSky
                val botOrb = if (themePalette.isDark) themePalette.accentHighlight else GlassGlowLavender
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(topOrb.copy(alpha = glowAlphaTop), Color.Transparent),
                            center = Offset(size.width * 0.12f, size.height * 0.08f),
                            radius = size.width * 0.65f
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.08f),
                        radius = size.width * 0.65f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(midOrb.copy(alpha = glowAlphaMid), Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.24f),
                            radius = size.width * 0.62f
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.24f),
                        radius = size.width * 0.62f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(botOrb.copy(alpha = glowAlphaBot), Color.Transparent),
                            center = Offset(size.width * 0.45f, size.height * 0.86f),
                            radius = size.width * 0.72f
                        ),
                        center = Offset(size.width * 0.45f, size.height * 0.86f),
                        radius = size.width * 0.72f
                    )
                }
            }
            DashboardLayoutStyle.BENTO -> {
                val topGlow = themePalette.primary
                val alpha = if (themePalette.isDark) 0.12f else 0.07f
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(topGlow.copy(alpha = alpha), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.02f),
                            radius = size.width * 0.85f
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.02f),
                        radius = size.width * 0.85f
                    )
                }
            }
            DashboardLayoutStyle.BRUTAL -> {
                val gridColor = themePalette.cardBorder.copy(alpha = if (themePalette.isDark) 0.08f else 0.06f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 36.dp.toPx()
                    var x = step
                    while (x < size.width) {
                        var y = step
                        while (y < size.height) {
                            drawCircle(color = gridColor, radius = 1.5.dp.toPx(), center = Offset(x, y))
                            y += step
                        }
                        x += step
                    }
                }
            }
            DashboardLayoutStyle.FLAT -> {
                // Deliberately pure flat background with zero ambient orbs
            }
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    containerColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    elevation: Dp? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val themePalette = LocalDashboardTheme.current
    val resolvedShape = shape ?: RoundedCornerShape(themePalette.cardCornerRadius)
    val resolvedContainer = when (containerColor) {
        Color.Unspecified, GlassSurfaceElevated -> themePalette.cardSurfaceElevated
        GlassSurfaceLight, GlassSurfaceSubtle -> themePalette.cardSurface
        else -> containerColor
    }
    val resolvedBorderColor = when (borderColor) {
        Color.Unspecified, GlassBorderLight -> themePalette.cardBorder
        else -> borderColor
    }
    val resolvedElevation = when (themePalette.layoutStyle) {
        DashboardLayoutStyle.FLAT, DashboardLayoutStyle.BRUTAL -> 0.dp
        else -> elevation ?: if (themePalette.isDark) 2.dp else 5.dp
    }

    val brutalShadowModifier = if (themePalette.layoutStyle == DashboardLayoutStyle.BRUTAL) {
        val offsetDp = themePalette.brutalOffsetShadow
        val shadowColor = if (themePalette.isDark) {
            themePalette.cardBorder.copy(alpha = 0.36f)
        } else {
            themePalette.cardBorder.copy(alpha = 0.92f)
        }
        val cornerRadiusDp = themePalette.cardCornerRadius
        Modifier
            .padding(end = offsetDp, bottom = offsetDp)
            .drawBehind {
                val offsetPx = offsetDp.toPx()
                val rPx = cornerRadiusDp.toPx()
                drawRoundRect(
                    color = shadowColor,
                    topLeft = Offset(offsetPx, offsetPx),
                    size = size,
                    cornerRadius = CornerRadius(rPx, rPx)
                )
            }
    } else if (resolvedElevation > 0.dp) {
        Modifier.shadow(
            elevation = resolvedElevation,
            shape = resolvedShape,
            ambientColor = Color(0x22020617),
            spotColor = Color(0x22020617)
        )
    } else {
        Modifier
    }

    val baseModifier = modifier.then(brutalShadowModifier)

    if (onClick != null) {
        Card(
            onClick = onClick,
            shape = resolvedShape,
            colors = CardDefaults.cardColors(containerColor = resolvedContainer),
            border = BorderStroke(themePalette.cardBorderWidth, resolvedBorderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = baseModifier
        ) {
            content()
        }
    } else {
        Card(
            shape = resolvedShape,
            colors = CardDefaults.cardColors(containerColor = resolvedContainer),
            border = BorderStroke(themePalette.cardBorderWidth, resolvedBorderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = baseModifier
        ) {
            content()
        }
    }
}

@Composable
fun GlassQuickActionTile(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    iconContainer: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themePalette = LocalDashboardTheme.current
    val resolvedIconBg = if (themePalette.isDark) iconTint.copy(alpha = 0.16f) else iconContainer
    val resolvedIconTint = if (themePalette.isDark) iconTint.copy(alpha = 0.95f) else iconTint
    val tileShape = RoundedCornerShape(themePalette.cardCornerRadius)
    val iconShape = if (themePalette.cornerStyle == DashboardCornerStyle.CRISP) {
        RoundedCornerShape(themePalette.smallCornerRadius)
    } else {
        CircleShape
    }

    GlassCard(
        shape = tileShape,
        elevation = 4.dp,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = resolvedIconBg,
                shape = iconShape,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = resolvedIconTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlassMenuTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconContainer: Color,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val themePalette = LocalDashboardTheme.current
    val resolvedIconBg = if (themePalette.isDark) iconTint.copy(alpha = 0.16f) else iconContainer
    val tileShape = RoundedCornerShape(themePalette.smallCornerRadius)

    GlassCard(
        shape = tileShape,
        elevation = 3.dp,
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = resolvedIconBg,
                shape = RoundedCornerShape(themePalette.smallCornerRadius),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            trailing?.invoke()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val themePalette = LocalDashboardTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val topRadius = if (themePalette.cornerStyle == DashboardCornerStyle.CRISP) 14.dp else 28.dp
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = themePalette.sheetSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = topRadius, topEnd = topRadius),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(44.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
            )
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            content = content
        )
    }
}
