package com.urii.app.feature.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.urii.app.R
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiSpacing

@Composable
fun WelcomeScreen(
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onContinueAsGuest: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UriiColors.Surface)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = UriiSpacing.Xl, vertical = UriiSpacing.Xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UriiSpacing.Md)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Image(
                painter = painterResource(id = R.drawable.urii_logo_full),
                contentDescription = "Urii",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = 220.dp)
                    .fillMaxWidth()
                    .height(130.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Chào mừng đến với Urii",
                style = MaterialTheme.typography.headlineLarge,
                color = UriiColors.Primary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Ủi cả thế giới — Hạt nhựa ủi Perler Beads, kit DIY sáng tạo, map mẫu và đặt làm theo yêu cầu.",
                style = MaterialTheme.typography.bodyMedium,
                color = UriiColors.OnSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = UriiSpacing.Xl),
            verticalArrangement = Arrangement.spacedBy(UriiSpacing.Md)
        ) {
            WelcomeHighlightRow(
                icon = Icons.Filled.AutoAwesome,
                title = "60+ sản phẩm & kit DIY thủ công",
                subtitle = "Hạt nhựa lẻ, dụng cụ, bộ kit và thành phẩm có sẵn"
            )
            WelcomeHighlightRow(
                icon = Icons.Filled.GridView,
                title = "60+ map mẫu & tạo map từ ảnh",
                subtitle = "Chuyển ảnh yêu thích sang bảng 295 màu Perler chuẩn"
            )
            WelcomeHighlightRow(
                icon = Icons.Filled.LocalShipping,
                title = "Đặt hàng nhanh & VietQR tự động",
                subtitle = "Freeship đơn từ 200.000₫, theo dõi đơn realtime"
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(UriiSpacing.Sm),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            UriiPrimaryButton(text = "Đăng nhập", onClick = onLoginClick)
            UriiSecondaryButton(text = "Đăng ký tài khoản mới", onClick = onRegisterClick)
            TextButton(
                onClick = onContinueAsGuest,
                modifier = Modifier.height(UriiSpacing.MinTouchTarget)
            ) {
                Text(
                    text = "Tiếp tục với tư cách khách",
                    style = MaterialTheme.typography.labelLarge,
                    color = UriiColors.OnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WelcomeHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = UriiColors.SurfaceCard,
        border = BorderStroke(1.dp, UriiColors.OutlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(UriiSpacing.Md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UriiSpacing.Md)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = UriiColors.PrimaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = UriiColors.Primary,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = UriiColors.OnSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = UriiColors.OnSurfaceVariant
                )
            }
        }
    }
}
