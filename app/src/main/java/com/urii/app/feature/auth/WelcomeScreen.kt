package com.urii.app.feature.auth

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.urii.app.R
import com.urii.app.core.designsystem.UriiCheckerboardStrip
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiGradientButton
import com.urii.app.core.designsystem.UriiGradients
import com.urii.app.core.designsystem.UriiSoftBackdrop
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiTaglinePill
import com.urii.app.core.designsystem.UriiTheme

private data class WelcomeFeatureItem(
    @param:DrawableRes val iconRes: Int,
    val tileColor: Color,
    val title: String,
    val subtitle: String,
)

private val WelcomeFeatures = listOf(
    WelcomeFeatureItem(
        iconRes = R.drawable.welcome_khung1,
        tileColor = Color(0xFFFDF0E8),
        title = "Khám phá thế giới hạt ủi",
        subtitle = "Hàng trăm màu sắc, hạt nhựa, dụng cụ và bộ kit DIY dành cho mọi ý tưởng sáng tạo.",
    ),
    WelcomeFeatureItem(
        iconRes = R.drawable.welcome_khung2,
        tileColor = Color(0xFFFBF6E5),
        title = "Biến hình ảnh thành tác phẩm",
        subtitle = "Khám phá thư viện map mẫu hoặc chuyển ảnh yêu thích thành mẫu hạt ủi theo bảng màu Perler."
    ),
    WelcomeFeatureItem(
        iconRes = R.drawable.welcome_khung3,
        tileColor = Color(0xFFFCF0F0),
        title = "Sáng tạo theo cách của bạn",
        subtitle = "Tự thiết kế Pixel Art, đặt làm sản phẩm riêng và theo dõi đơn hàng ngay trên ứng dụng."
    )
)

@Composable
fun WelcomeScreen(
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    UriiSoftBackdrop(
        modifier = modifier,
        showTopCheckerboard = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 42.dp, bottom = 12.dp)
                .padding(horizontal = UriiSpacing.PageMargin),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WelcomeHeader()

            WelcomeHeroSection()

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WelcomeFeatures.forEach { (iconRes, tileColor, title, subtitle) ->
                    WelcomeFeatureCard(
                        iconRes = iconRes,
                        tileColor = tileColor,
                        title = title,
                        subtitle = subtitle
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f, fill = false))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                UriiGradientButton(
                    text = "Mua sắm ngay",
                    onClick = onContinueAsGuest,
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = UriiColors.OnPrimary,
                            modifier = Modifier.requiredSize(20.dp)
                        )
                    }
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
            .padding(top = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.urii_logo_brand),
            contentDescription = "Urii",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .widthIn(max = 152.dp)
                .fillMaxWidth()
                .height(68.dp)
        )

        UriiTaglinePill(text = "Ủi cả thế giới")

        Text(
            text = "Chào mừng đến với Urii",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 23.sp,
                letterSpacing = (-0.2).sp
            ),
            color = UriiColors.PrimaryDark,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WelcomeHeroSection(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = UriiColors.Cream,
        border = BorderStroke(1.dp, UriiColors.SoftTaglineBorder),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(brush = UriiGradients.WarmCream)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Thế giới hạt ủi\nnhỏ xinh của bạn",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 21.sp
                            ),
                            color = UriiColors.PrimaryDark
                        )
                        Text(
                            text = "Chọn mẫu, tự thiết kế hoặc đặt làm riêng ngay trong một app.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                            color = UriiColors.OnSurfaceVariant,
                            maxLines = 2
                        )
                    }

                    Image(
                        painter = painterResource(id = R.drawable.urii_mascot_wave),
                        contentDescription = "Mascot Urii",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(84.dp, 64.dp)
                    )
                }
            }

            // Subtle retro checkerboard footer accent inside the hero card
            UriiCheckerboardStrip(
                rows = 1,
                squareSize = 7.dp,
                primaryColor = UriiColors.Primary,
                secondaryColor = UriiColors.Cream
            )
        }
    }
}

@Composable
fun WelcomeFeatureCard(
    @DrawableRes iconRes: Int,
    tileColor: Color,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = UriiColors.SurfaceCard,
        shadowElevation = 1.dp,
        border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tileColor)
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        lineHeight = 18.sp
                    ),
                    color = UriiColors.PrimaryDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    ),
                    color = UriiColors.OnSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
            color = UriiColors.OnSurface,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onRegisterClick)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

@Preview(name = "Welcome – Retro Checkerboard", showSystemUi = true, device = "spec:width=411dp,height=915dp,dpi=420")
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
