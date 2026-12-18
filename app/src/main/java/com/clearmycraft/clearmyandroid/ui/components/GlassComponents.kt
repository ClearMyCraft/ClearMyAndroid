package com.clearmycraft.clearmyandroid.ui.components

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.model.AppSection
import com.clearmycraft.clearmyandroid.core.model.VaultSubTab
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import com.clearmycraft.clearmyandroid.ui.theme.AuroraPalette
import com.clearmycraft.clearmyandroid.ui.theme.GlassWhite08
import com.clearmycraft.clearmyandroid.ui.theme.ObsidianCanvas
import com.clearmycraft.clearmyandroid.ui.theme.TextPrimary
import com.clearmycraft.clearmyandroid.ui.theme.TextSecondary
import com.clearmycraft.clearmyandroid.ui.theme.auroraPaletteFor

@Composable
fun AuroraBackdrop(
    section: AppSection,
    vaultSubTab: VaultSubTab = VaultSubTab.APPS,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = auroraPaletteFor(section, vaultSubTab)
    val animatedPrimary by animateColorAsState(
        targetValue = palette.primary,
        animationSpec = tween(durationMillis = 650),
        label = "auroraPrimary"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = palette.secondary,
        animationSpec = tween(durationMillis = 650),
        label = "auroraSecondary"
    )
    val animatedGlow by animateColorAsState(
        targetValue = palette.glow,
        animationSpec = tween(durationMillis = 650),
        label = "auroraGlow"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedPrimary.copy(alpha = 0.30f),
                        animatedGlow.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.18f, h * 0.12f),
                    radius = w * 0.92f
                ),
                radius = w * 0.92f,
                center = Offset(w * 0.18f, h * 0.12f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedSecondary.copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.86f, h * 0.24f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.86f, h * 0.24f)
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = Color.White,
    cornerRadius: Dp = 22.dp,
    fillAlpha: Float = 0.08f,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val specularBorder = BorderStroke(
        width = 1.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.26f),
                Color.White.copy(alpha = 0.07f),
                accentColor.copy(alpha = 0.22f)
            )
        )
    )
    val clickableMod = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        Modifier
    }

    Surface(
        modifier = modifier.then(clickableMod),
        shape = shape,
        color = Color.White.copy(alpha = fillAlpha),
        border = specularBorder
    ) {
        Box(content = content)
    }
}

@Composable
fun GradientByteHero(
    bytes: Long,
    caption: String,
    palette: AuroraPalette,
    modifier: Modifier = Modifier
) {
    val (valueText, unitText) = ByteFormatter.formatHeroPair(bytes)
    val gradientBrush = Brush.horizontalGradient(
        colors = listOf(Color.White, palette.primary, palette.secondary)
    )
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.displayLarge.merge(
                    TextStyle(brush = gradientBrush)
                )
            )
            Text(
                text = unitText,
                style = TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.secondary
                ),
                modifier = Modifier.padding(bottom = 7.dp)
            )
        }
        Text(
            text = caption,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

@Composable
fun ScanOrbButton(
    isScanning: Boolean,
    progressFraction: Float,
    palette: AuroraPalette,
    label: String = stringResource(R.string.action_scan),
    onClick: () -> Unit
) {
    // Settings → Accessibility → Remove animations sets the animator scale to 0: keep the halo still.
    val context = LocalContext.current
    val animationsOff = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val infinite = rememberInfiniteTransition(label = "orbPulse")
    val pulsingScale by infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloScale"
    )
    val haloScale = if (animationsOff) 1f else pulsingScale

    Box(
        modifier = Modifier.size(92.dp),
        contentAlignment = Alignment.Center
    ) {
        // Subtle breathing aurora halo
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.primary.copy(alpha = 0.42f),
                        palette.secondary.copy(alpha = 0.14f),
                        Color.Transparent
                    )
                ),
                radius = (size.minDimension / 2f) * haloScale
            )
        }

        Surface(
            modifier = Modifier
                .size(74.dp)
                .clip(CircleShape)
                .clickable(enabled = !isScanning, role = Role.Button, onClick = onClick),
            shape = CircleShape,
            color = GlassWhite08,
            border = BorderStroke(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.48f), palette.primary, palette.secondary)
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                palette.primary.copy(alpha = 0.85f),
                                palette.glow.copy(alpha = 0.90f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        progress = { progressFraction.coerceIn(0.08f, 1f) },
                        modifier = Modifier.size(58.dp),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.18f),
                        strokeWidth = 3.5.dp,
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        text = "${(progressFraction * 100).toInt().coerceIn(1, 99)}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ProportionalUsageBar(
    fraction: Float,
    palette: AuroraPalette,
    modifier: Modifier = Modifier,
    height: Dp = 7.dp
) {
    val clamped = fraction.coerceIn(0.02f, 1f)
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.08f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize(clamped)
                .height(height)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(palette.primary, palette.secondary)
                    )
                )
        )
    }
}
