package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ThemeToggleCircleButton
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PoppinsFontFamily

private val WelcomeWarmEspressoTop = Color(0xFF2F1910)
private val WelcomeWarmEspressoMid = Color(0xFF3A1F14)
private val WelcomeWarmEspressoBottom = Color(0xFF25130C)
private val WelcomeCaramelButton = Color(0xFFC87D4E)
private val WelcomeWarmWhite = Color(0xFFFFFBF6)
private val WelcomeTitleShadow = Color(0xAA1F0E07)

@Composable
fun WelcomeScreen(
    useBlackTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    useSystemFont: Boolean = false,
    onGetStarted: () -> Unit
) {
    var contentVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        contentVisible = true
    }

    val titleFamily = if (useSystemFont) FontFamily.Default else PlayfairDisplayFontFamily
    val buttonFamily = if (useSystemFont) FontFamily.Default else PoppinsFontFamily

    val bgBase = if (useBlackTheme) Color.Black else WelcomeWarmEspressoTop
    val topOverlay = if (useBlackTheme) Color.Black.copy(alpha = 0.68f) else WelcomeWarmEspressoTop.copy(alpha = 0.28f)
    val midOverlay = if (useBlackTheme) Color(0xFF050505).copy(alpha = 0.56f) else WelcomeWarmEspressoMid.copy(alpha = 0.34f)
    val centerOverlay = if (useBlackTheme) Color.Black.copy(alpha = 0.22f) else WelcomeWarmEspressoMid.copy(alpha = 0.08f)
    val lowerMidOverlay = if (useBlackTheme) Color.Black.copy(alpha = 0.34f) else WelcomeWarmEspressoBottom.copy(alpha = 0.14f)
    val bottomOverlay = if (useBlackTheme) Color.Black.copy(alpha = 0.78f) else WelcomeWarmEspressoBottom.copy(alpha = 0.46f)
    val imageFilter = remember(useBlackTheme) {
        if (useBlackTheme) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.28f) })
        } else {
            null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBase)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_welcome_bg),
            contentDescription = stringResource(id = R.string.welcome_background_cd),
            contentScale = ContentScale.Crop,
            colorFilter = imageFilter,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to topOverlay,
                        0.32f to midOverlay,
                        0.55f to centerOverlay,
                        0.78f to lowerMidOverlay,
                        1.0f to bottomOverlay
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            val isCompactHeight = maxHeight < 640.dp
            val logoSize = if (isCompactHeight) 96.dp else 118.dp
            val titleSize = when {
                maxWidth < 340.dp -> 30.sp
                isCompactHeight -> 34.sp
                else -> 40.sp
            }

            // Sleek circular crescent-moon / sun theme switcher in the top-right corner
            ThemeToggleCircleButton(
                isBlackTheme = useBlackTheme,
                onToggle = onToggleTheme,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(modifier = Modifier.weight(if (isCompactHeight) 0.7f else 0.95f))

                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(tween(durationMillis = 420, easing = FastOutSlowInEasing)) +
                        slideInVertically(
                            animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
                            initialOffsetY = { -it / 5 }
                        )
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 12.dp,
                            modifier = Modifier
                                .size(logoSize)
                                .border(
                                    width = 2.dp,
                                    color = WelcomeWarmWhite.copy(alpha = 0.85f),
                                    shape = CircleShape
                                )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                                    .clip(CircleShape)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.wudu_cafe_icon_1796496072014),
                                    contentDescription = stringResource(id = R.string.welcome_logo_cd),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(if (isCompactHeight) 18.dp else 24.dp))

                        Text(
                            text = stringResource(id = R.string.welcome_brand_title),
                            style = TextStyle(
                                fontFamily = titleFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = titleSize,
                                lineHeight = titleSize * 1.15f,
                                letterSpacing = 3.sp,
                                color = WelcomeWarmWhite,
                                shadow = Shadow(
                                    color = if (useBlackTheme) Color.Black.copy(alpha = 0.85f) else WelcomeTitleShadow,
                                    offset = Offset(0f, 4f),
                                    blurRadius = 14f
                                )
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(if (isCompactHeight) 2.1f else 2.65f))

                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(tween(durationMillis = 480, delayMillis = 120)) +
                        slideInVertically(
                            animationSpec = tween(durationMillis = 480, delayMillis = 120, easing = FastOutSlowInEasing),
                            initialOffsetY = { it / 2 }
                        )
                ) {
                    Button(
                        onClick = onGetStarted,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WelcomeCaramelButton,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 6.dp,
                            pressedElevation = 2.dp
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (isCompactHeight) 18.dp else 28.dp)
                            .heightIn(min = 56.dp)
                            .testTag("get_started_button")
                    ) {
                        Text(
                            text = stringResource(id = R.string.get_started_button),
                            style = TextStyle(
                                fontFamily = buttonFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                letterSpacing = 0.4.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
