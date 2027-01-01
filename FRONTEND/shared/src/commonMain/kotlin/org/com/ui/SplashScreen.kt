package org.com.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.alexzhirkevich.compottie.*
import kotlinx.coroutines.delay
import org.com.i18n.LocalRoomifyStrings
import org.com.model.SeasonalTheme
import org.com.ui.components.RoomifyLogo
import org.com.ui.components.SeasonalRainfallOverlay
import org.com.ui.components.SplashChristmasHorizonCanvas
import org.com.ui.components.rememberActiveSeasonalCampaign
import org.jetbrains.compose.resources.ExperimentalResourceApi
import roomifytz.shared.generated.resources.Res

object AppColors {
    val SplashGradientStart = Color(0xFF1A237E)
    val SplashGradientEnd   = Color(0xFF3949AB)
    val AppNameColor        = Color(0xFFFFFFFF)
    val TaglineColor        = Color(0xB3FFFFFF)
    val LoadingTextColor    = Color(0x80FFFFFF)
}

@OptIn(ExperimentalResourceApi::class)
@Composable
fun SplashScreen(
    onLoadingComplete: () -> Unit = {}
) {
    val strings = LocalRoomifyStrings.current
    val activeSplashCampaign = rememberActiveSeasonalCampaign("SPLASH")
    val seasonalTheme = remember(activeSplashCampaign?.themeKey) {
        activeSplashCampaign?.let { SeasonalTheme.fromKey(it.themeKey) } ?: SeasonalTheme.CUSTOM
    }

    // Load Lottie composition
    val composition by rememberLottieComposition {
        LottieCompositionSpec.JsonString(
            Res.readBytes("files/city_splash.json").decodeToString()
        )
    }

    // Track if composition is ready
    var isReady by remember { mutableStateOf(false) }

    // Start timer once animation is ready (snappy 1.2s while data prefetches in parallel)
    LaunchedEffect(composition) {
        if (composition != null) {
            isReady = true
            delay(1200)
            onLoadingComplete()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        AppColors.SplashGradientStart,
                        AppColors.SplashGradientEnd
                    )
                )
            )
    ) {
        // Gradient overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.25f)
                        )
                    )
                )
        )

        // Decorative Circle 1
        Box(
            modifier = Modifier
                .size(200.dp)
                .offset(x = (-100).dp, y = (-100).dp)
                .alpha(0.1f)
                .background(Color.White, shape = CircleShape)
                .align(Alignment.TopStart)
        )

        // Decorative Circle 2
        Box(
            modifier = Modifier
                .size(300.dp)
                .offset(x = 150.dp, y = 150.dp)
                .alpha(0.1f)
                .background(Color.White, shape = CircleShape)
                .align(Alignment.BottomEnd)
        )

        // Pop-up Christmas trees, spiking small trees, and striking fireworks on the outer flanks/sky
        if (seasonalTheme == SeasonalTheme.CHRISTMAS) {
            SplashChristmasHorizonCanvas(
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle, small falling flowers & butterflies without disturbing the splash screen
        SeasonalRainfallOverlay(
            theme = seasonalTheme,
            modifier = Modifier.fillMaxSize(),
            particleCount = 18,
            alphaMultiplier = 0.48f,
            minRadiusDp = 2.1f,
            maxRadiusDp = 4.0f,
            flowersOnly = true,
            includeButterflies = true
        )

        // Center content
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Original Lottie City Animation
            if (isReady) {
                Image(
                    painter = rememberLottiePainter(
                        composition = composition,
                        iterations = Compottie.IterateForever
                    ),
                    contentDescription = "City splash animation",
                    modifier = Modifier.size(260.dp)
                )
            } else {
                // Show a loading placeholder while Lottie loads
                Box(
                    modifier = Modifier.size(260.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "",
                        color = AppColors.AppNameColor,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // App Brand Pill with Official Roomify Logo
            Box(
                modifier = Modifier
                    .shadow(4.dp, shape = RoundedCornerShape(24.dp))
                    .background(
                        color = Color.White.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RoomifyLogo(
                        size = 44.dp,
                        showBadge = true,
                        badgeShape = CircleShape
                    )
                    Text(
                        text = strings.appName.lowercase().replaceFirstChar { it.uppercase() },
                        color = AppColors.AppNameColor,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.SansSerif
                    )
                }
            }

            // Tagline
            Text(
                text = strings.tagline,
                color = AppColors.TaglineColor,
                fontSize = 16.sp,
                letterSpacing = 0.5.sp,
                fontFamily = FontFamily.SansSerif,
                textAlign = TextAlign.Center
            )
        }

        // Loading text
        Text(
            text = if (isReady) strings.loading else "",
            color = AppColors.LoadingTextColor,
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 40.dp)
        )
    }
}
