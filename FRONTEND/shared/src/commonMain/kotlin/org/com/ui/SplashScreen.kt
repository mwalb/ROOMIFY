package org.com.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import org.com.ui.components.ChristmasSparkTreeCanvas
import org.com.ui.components.SeasonalRainfallOverlay
import org.com.ui.components.parseHexColorOrDefault
import org.com.ui.components.rememberActiveSeasonalCampaign
import org.com.ui.components.seasonalThemeIcon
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
        activeSplashCampaign?.let { SeasonalTheme.fromKey(it.themeKey) }
    }

    val gradientStart = remember(activeSplashCampaign, seasonalTheme) {
        when {
            seasonalTheme == SeasonalTheme.CHRISTMAS -> Color(0xFF040814)
            activeSplashCampaign != null -> parseHexColorOrDefault(activeSplashCampaign.primaryHex, AppColors.SplashGradientStart)
            else -> AppColors.SplashGradientStart
        }
    }
    val gradientEnd = remember(activeSplashCampaign, seasonalTheme) {
        when (seasonalTheme) {
            SeasonalTheme.CHRISTMAS -> Color(0xFF0B2F23)
            SeasonalTheme.NEW_YEAR -> Color(0xFF312E81)
            SeasonalTheme.VALENTINE -> Color(0xFF9F1239)
            SeasonalTheme.EID -> Color(0xFF065F46)
            SeasonalTheme.BLACK_FRIDAY -> Color(0xFF1F2937)
            else -> AppColors.SplashGradientEnd
        }
    }
    val seasonalAccent = remember(activeSplashCampaign) {
        parseHexColorOrDefault(activeSplashCampaign?.accentHex, Color(0xFFF59E0B))
    }

    // Load Lottie composition
    val composition by rememberLottieComposition {
        LottieCompositionSpec.JsonString(
            Res.readBytes("files/city_splash.json").decodeToString()
        )
    }

    // Track if composition is ready (or Christmas canvas is immediately ready)
    var isReady by remember { mutableStateOf(seasonalTheme == SeasonalTheme.CHRISTMAS) }

    // Start timer once animation is ready
    LaunchedEffect(composition, seasonalTheme) {
        if (seasonalTheme == SeasonalTheme.CHRISTMAS) {
            isReady = true
            delay(3400)
            onLoadingComplete()
        } else if (composition != null) {
            isReady = true
            delay(3000) // 3 seconds of actual play time
            onLoadingComplete()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(gradientStart, gradientEnd)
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

        // Full-screen night-sky fireworks & stars for Christmas
        if (seasonalTheme == SeasonalTheme.CHRISTMAS) {
            ChristmasSparkTreeCanvas(
                modifier = Modifier.fillMaxSize(),
                showTree = false,
                showSkyFireworks = true,
                compact = false
            )
        }

        // Animated Seasonal Rainfall (flowers, snowflakes, petals & sparkles)
        if (seasonalTheme != null) {
            SeasonalRainfallOverlay(
                theme = seasonalTheme,
                modifier = Modifier.fillMaxSize(),
                particleCount = 54,
                alphaMultiplier = 0.95f
            )
        }

        // Center content
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Centerpiece Hero Animation (Glowing Particle Christmas Tree on Christmas, Lottie City otherwise)
            if (seasonalTheme == SeasonalTheme.CHRISTMAS) {
                ChristmasSparkTreeCanvas(
                    modifier = Modifier.size(width = 290.dp, height = 270.dp),
                    showTree = true,
                    showSkyFireworks = false,
                    compact = false
                )
            } else if (isReady) {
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

            // App Name
            Box(
                modifier = Modifier
                    .shadow(4.dp, shape = RoundedCornerShape(24.dp))
                    .background(
                        color = Color.White.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = strings.appName.lowercase().replaceFirstChar { it.uppercase() },
                    color = AppColors.AppNameColor,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.SansSerif
                )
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

            // Festive / Seasonal Announcement Pill
            AnimatedVisibility(
                visible = activeSplashCampaign != null && seasonalTheme != null,
                enter = fadeIn() + scaleIn(initialScale = 0.9f)
            ) {
                val campaign = activeSplashCampaign
                val theme = seasonalTheme
                if (campaign != null && theme != null) {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, seasonalAccent.copy(alpha = 0.8f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = seasonalThemeIcon(theme),
                                    contentDescription = null,
                                    tint = Color(0xFFFDE68A),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = (campaign.badgeText?.takeIf { it.isNotBlank() } ?: theme.label).uppercase(),
                                    color = Color(0xFFFDE68A),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                )
                            }
                            Text(
                                text = campaign.title,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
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
