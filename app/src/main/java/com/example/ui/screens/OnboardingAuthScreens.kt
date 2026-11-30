package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.TrubbleLogoMark
import com.example.ui.theme.CharcoalSlate
import com.example.ui.theme.CoolZinc
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.IndigoGlowTint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.PureSnow
import com.example.ui.theme.VividViolet
import kotlinx.coroutines.delay

/**
 * Glitch-free, single-run Obsidian & Electric Indigo Splash Screen (~1.1s).
 * Routes straight into Home with zero login/auth gate.
 */
@Composable
fun SplashScreen(
    alreadyCompleted: Boolean,
    onFinished: () -> Unit
) {
    var revealed by remember { mutableStateOf(false) }
    var taglineVisible by remember { mutableStateOf(false) }
    var exiting by remember { mutableStateOf(false) }

    val logoScale by animateFloatAsState(
        targetValue = when {
            exiting -> 1.05f
            revealed -> 1.0f
            else -> 0.84f
        },
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "splash_logo_scale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = when {
            exiting -> 0f
            revealed -> 1f
            else -> 0f
        },
        animationSpec = tween(durationMillis = if (exiting) 180 else 340, easing = FastOutSlowInEasing),
        label = "splash_alpha"
    )
    val taglineAlpha by animateFloatAsState(
        targetValue = if (taglineVisible && !exiting) 1f else 0f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "splash_tagline_alpha"
    )
    val taglineTranslationY by animateFloatAsState(
        targetValue = if (taglineVisible) 0f else 14f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "splash_tagline_ty"
    )
    val glowScale by animateFloatAsState(
        targetValue = if (revealed && !exiting) 1.06f else 0.78f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "splash_glow_scale"
    )

    LaunchedEffect(alreadyCompleted) {
        if (alreadyCompleted) {
            onFinished()
            return@LaunchedEffect
        }
        revealed = true
        delay(200L)
        taglineVisible = true
        delay(720L)
        exiting = true
        delay(180L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // GPU radial Electric Indigo glow behind the logo
        Box(
            modifier = Modifier
                .size(320.dp)
                .graphicsLayer {
                    scaleX = glowScale
                    scaleY = glowScale
                    alpha = contentAlpha
                }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            ElectricIndigo.copy(alpha = 0.34f),
                            IndigoGlowTint.copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = logoScale
                scaleY = logoScale
                alpha = contentAlpha
            }
        ) {
            TrubbleLogoMark(size = 104.dp)
            Spacer(Modifier.height(22.dp))
            Text(
                text = "Trubble",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.0).sp
                ),
                color = PureSnow
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Music Beyond Limits",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.6.sp
                ),
                color = CoolZinc,
                modifier = Modifier.graphicsLayer {
                    translationY = taglineTranslationY
                    alpha = taglineAlpha
                }
            )
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 3.5.dp)
                    .graphicsLayer { alpha = taglineAlpha }
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(ElectricIndigo, VividViolet)))
            )
        }

        Surface(
            shape = CircleShape,
            color = CharcoalSlate.copy(alpha = 0.86f),
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 36.dp)
                .graphicsLayer { alpha = taglineAlpha }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Listen. Feel. Repeat.",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = PureSnow.copy(alpha = 0.92f)
                )
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = VividViolet,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
