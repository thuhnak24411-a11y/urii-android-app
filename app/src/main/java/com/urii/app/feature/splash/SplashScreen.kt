package com.urii.app.feature.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.urii.app.R
import com.urii.app.core.designsystem.UriiCheckerboardStrip
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiGradients
import com.urii.app.core.designsystem.UriiTaglinePill
import com.urii.app.core.designsystem.UriiTheme
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun SplashScreen(onFinish: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(850.milliseconds)
        onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush = UriiGradients.WarmCream),
    ) {
        UriiCheckerboardStrip(
            rows = 2,
            squareSize = 11.dp,
            primaryColor = UriiColors.Primary,
            secondaryColor = UriiColors.Surface,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.urii_logo_brand),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .fillMaxWidth()
                    .height(152.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            UriiTaglinePill(text = stringResource(R.string.app_tagline))
        }

        UriiCheckerboardStrip(
            rows = 2,
            squareSize = 11.dp,
            primaryColor = UriiColors.Primary,
            secondaryColor = UriiColors.Surface,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Preview(name = "Splash – Retro Checkerboard", showSystemUi = true)
@Composable
private fun SplashScreenPreview() {
    UriiTheme {
        SplashScreen {}
    }
}
