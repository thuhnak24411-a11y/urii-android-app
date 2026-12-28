package com.urii.app.feature.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.urii.app.R
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiSoftBackdrop
import com.urii.app.core.designsystem.UriiTaglinePill
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinish: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(800)
        onFinish()
    }

    UriiSoftBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(id = R.drawable.urii_logo_full),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .widthIn(max = 248.dp)
                        .fillMaxWidth()
                        .height(142.dp)
                )
                Canvas(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(start = 210.dp)
                        .size(24.dp, 36.dp)
                ) {
                    val stroke = 3.dp.toPx()
                    val rayColor = UriiColors.Secondary.copy(alpha = 0.78f)
                    drawLine(rayColor, Offset(2f, size.height * 0.28f), Offset(size.width * 0.85f, size.height * 0.08f), stroke, StrokeCap.Round)
                    drawLine(rayColor, Offset(4f, size.height * 0.54f), Offset(size.width, size.height * 0.52f), stroke, StrokeCap.Round)
                    drawLine(rayColor, Offset(2f, size.height * 0.78f), Offset(size.width * 0.78f, size.height * 0.92f), stroke, StrokeCap.Round)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            UriiTaglinePill(text = stringResource(R.string.app_tagline))
        }
    }
}
