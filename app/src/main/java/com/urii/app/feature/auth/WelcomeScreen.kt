package com.urii.app.feature.auth

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.urii.app.R
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiShapes
import com.urii.app.core.designsystem.UriiSoftBackdrop
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiTaglinePill
import com.urii.app.core.designsystem.UriiTheme

private data class WelcomeFeatureItem(
    @param:DrawableRes val illustrationRes: Int,
    val tileColor: Color,
    val title: String,
    val subtitle: String
)

private val WelcomeFeatures = listOf(
    WelcomeFeatureItem(
        illustrationRes = R.drawable.welcome_feat_products,
        tileColor = UriiColors.SoftProductsTile,
        title = "60+ sản phẩm & kit DIY thủ công",
        subtitle = "Hạt nhựa lẻ, dụng cụ, bộ kit và thành phẩm có sẵn"
    ),
    WelcomeFeatureItem(
        illustrationRes = R.drawable.welcome_feat_maps,
        tileColor = UriiColors.SoftMapsTile,
        title = "60+ map mẫu & tạo map từ ảnh",
        subtitle = "Chuyển ảnh yêu thích sang bảng 295 màu Perler chuẩn"
    ),
    WelcomeFeatureItem(
        illustrationRes = R.drawable.welcome_feat_order,
        tileColor = UriiColors.SoftOrderTile,
        title = "Đặt hàng nhanh & VietQR tự động",
        subtitle = "Freeship đơn từ 200.000đ, theo dõi đơn realtime"
    )
)

@Composable
fun WelcomeScreen(
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    UriiSoftBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = UriiSpacing.PageMargin, vertical = UriiSpacing.Md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UriiSpacing.Md)
        ) {
            WelcomeHeader()

            WelcomeHeroSection()

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WelcomeFeatures.forEach { feature ->
                    WelcomeFeatureCard(
                        illustrationRes = feature.illustrationRes,
                        tileColor = feature.tileColor,
                        title = feature.title,
                        subtitle = feature.subtitle
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = UriiSpacing.Sm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WelcomeAccentDots()

                Spacer(modifier = Modifier.height(2.dp))

                WelcomePrimaryButton(
                    text = "Mua sắm ngay",
                    onClick = onContinueAsGuest
                )

                WelcomeAuthLinksRow(
                    onLoginClick = onLoginClick,
                    onRegisterClick = onRegisterClick
                )
            }
        }
    }
}

@Composable
fun WelcomeHeader(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(id = R.drawable.urii_logo_full),
                contentDescription = "Urii",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = 176.dp)
                    .fillMaxWidth()
                    .height(82.dp)
            )
            // Playful handmade accent rays beside the logo
            Canvas(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(start = 166.dp)
                    .size(22.dp, 32.dp)
            ) {
                val stroke = 2.6.dp.toPx()
                val rayColor = UriiColors.Secondary.copy(alpha = 0.78f)
                drawLine(rayColor, Offset(2f, size.height * 0.28f), Offset(size.width * 0.85f, size.height * 0.08f), stroke, StrokeCap.Round)
                drawLine(rayColor, Offset(4f, size.height * 0.54f), Offset(size.width, size.height * 0.52f), stroke, StrokeCap.Round)
                drawLine(rayColor, Offset(2f, size.height * 0.78f), Offset(size.width * 0.78f, size.height * 0.92f), stroke, StrokeCap.Round)
            }
        }

        Text(
            text = "Chào mừng đến với Urii",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp
            ),
            color = UriiColors.Primary,
            textAlign = TextAlign.Center
        )

        UriiTaglinePill(text = "Ủi cả thế giới")

        Text(
            text = "Hạt nhựa ủi Perler Beads, kit DIY sáng tạo,\nmap mẫu và đặt làm theo yêu cầu.",
            style = MaterialTheme.typography.bodyMedium,
            color = UriiColors.OnSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp)
        )
    }
}

@Composable
fun WelcomeHeroSection(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(UriiColors.HeroCream),
        contentAlignment = Alignment.Center
    ) {
        // Subtle soft cream-pink glow under the creations
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1100f / 443f)
        ) {
            drawOval(
                color = UriiColors.PrimaryContainer.copy(alpha = 0.55f),
                topLeft = Offset(size.width * 0.08f, size.height * 0.64f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.84f, size.height * 0.30f)
            )
        }

        Image(
            painter = painterResource(id = R.drawable.welcome_hero_beads),
            contentDescription = "Bộ sưu tập hạt nhựa ủi Perler Beads Urii",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1100f / 443f)
        )

        // Subtle handmade burst lines top-left of the hero art
        Canvas(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp, top = 8.dp)
                .size(26.dp, 26.dp)
        ) {
            val stroke = 2.6.dp.toPx()
            val accent = UriiColors.Secondary.copy(alpha = 0.72f)
            drawLine(accent, Offset(size.width * 0.2f, size.height * 0.1f), Offset(size.width * 0.55f, size.height * 0.45f), stroke, StrokeCap.Round)
            drawLine(accent, Offset(size.width * 0.0f, size.height * 0.45f), Offset(size.width * 0.42f, size.height * 0.68f), stroke, StrokeCap.Round)
            drawLine(accent, Offset(size.width * 0.55f, size.height * 0.0f), Offset(size.width * 0.78f, size.height * 0.34f), stroke, StrokeCap.Round)
        }
    }
}

@Composable
fun WelcomeFeatureCard(
    @DrawableRes illustrationRes: Int,
    tileColor: Color,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = UriiColors.SurfaceCard,
        shadowElevation = 3.dp,
        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(UriiShapes.medium)
                    .background(tileColor),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = illustrationRes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(48.dp)
                    .background(UriiColors.SoftDivider)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 21.sp
                    ),
                    color = UriiColors.Primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        lineHeight = 17.sp
                    ),
                    color = UriiColors.OnSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WelcomeAccentDots(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(UriiColors.Primary)
        )
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(UriiColors.SoftDotMuted)
        )
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(UriiColors.SoftDotLight)
        )
    }
}

@Composable
fun WelcomePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = UriiColors.Primary,
            contentColor = UriiColors.OnPrimary
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 4.dp,
            pressedElevation = 2.dp
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold
                ),
                color = UriiColors.OnPrimary
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = UriiColors.OnPrimary,
                modifier = Modifier.requiredSize(20.dp)
            )
        }
    }
}

@Composable
private fun WelcomeAuthLinksRow(
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = UriiSpacing.MinTouchTarget),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Đăng nhập",
            style = MaterialTheme.typography.labelLarge,
            color = UriiColors.Primary,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onLoginClick)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )
        Text(
            text = "•",
            style = MaterialTheme.typography.labelLarge,
            color = UriiColors.Outline
        )
        Text(
            text = "Đăng ký tài khoản",
            style = MaterialTheme.typography.labelLarge,
            color = UriiColors.OnSurfaceVariant,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onRegisterClick)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

@Preview(name = "Welcome – Phone (Standard)", showSystemUi = true, device = "spec:width=411dp,height=915dp,dpi=420")
@Composable
private fun WelcomeScreenPhonePreview() {
    UriiTheme {
        WelcomeScreen(
            onLoginClick = {},
            onRegisterClick = {},
            onContinueAsGuest = {}
        )
    }
}

@Preview(name = "Welcome – Compact (360dp)", showSystemUi = true, device = "spec:width=360dp,height=740dp,dpi=320")
@Composable
private fun WelcomeScreenCompactPreview() {
    UriiTheme {
        WelcomeScreen(
            onLoginClick = {},
            onRegisterClick = {},
            onContinueAsGuest = {}
        )
    }
}
