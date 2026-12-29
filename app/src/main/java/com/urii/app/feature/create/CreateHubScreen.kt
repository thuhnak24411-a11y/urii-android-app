package com.urii.app.feature.create

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.urii.app.R
import com.urii.app.core.designsystem.UriiCheckerboardStrip
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiGradients
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiTheme
import com.urii.app.core.designsystem.UriiTopBar

/**
 * Creative Hub for the `Sáng tạo` bottom navigation tab,
 * grouping Sample Maps, Image-to-Map, Custom Order, and Pixel Studio.
 */
@Composable
fun CreateHubScreen(
    onOpenSampleMaps: () -> Unit,
    onOpenCreateMap: () -> Unit,
    onOpenCustomOrder: () -> Unit,
    onOpenPixelStudio: () -> Unit,
    onOpenSavedMaps: () -> Unit,
    onOpenCustomOrderHistory: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UriiColors.Surface)
    ) {
        UriiTopBar(title = "Sáng tạo")

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = UriiSpacing.PageMargin,
                end = UriiSpacing.PageMargin,
                top = 12.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(UriiGradients.WarmCream)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Không gian sáng tạo Urii",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = UriiColors.PrimaryDark
                                )
                                Text(
                                    text = "Chọn công cụ bạn muốn để lên ý tưởng, chuyển ảnh thành map hạt ủi hoặc đặt làm thành phẩm theo yêu cầu.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = UriiColors.OnSurfaceVariant
                                )
                            }
                            Image(
                                painter = painterResource(R.drawable.sticker_girl_craft),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(64.dp)
                            )
                        }
                        UriiCheckerboardStrip(
                            rows = 1,
                            squareSize = 8.dp,
                            primaryColor = UriiColors.Primary,
                            secondaryColor = UriiColors.Surface
                        )
                    }
                }
            }

            item {
                CreateFeatureCard(
                    title = "Thư viện Map mẫu",
                    description = "60+ mẫu Perler Beads theo độ khó Dễ, Trung bình, Khó — lưu và đổi tên dễ dàng.",
                    ctaLabel = "Khám phá map mẫu",
                    icon = Icons.Filled.GridView,
                    iconBg = UriiColors.SoftProductsTile,
                    iconTint = UriiColors.Primary,
                    onClick = onOpenSampleMaps
                )
            }

            item {
                CreateFeatureCard(
                    title = "Tạo Map từ ảnh",
                    description = "Chọn ảnh yêu thích và chuyển đổi tự động sang bảng 295 mã màu hạt ủi chuẩn, xuất PDF.",
                    ctaLabel = "Tạo map ngay",
                    icon = Icons.Filled.AutoFixHigh,
                    iconBg = UriiColors.SoftMapsTile,
                    iconTint = UriiColors.Warning,
                    onClick = onOpenCreateMap
                )
            }

            item {
                CreateFeatureCard(
                    title = "Đặt theo yêu cầu",
                    description = "Gửi ý tưởng, ảnh tham khảo và kích thước mong muốn để đội ngũ Urii báo giá & thực hiện.",
                    ctaLabel = "Gửi yêu cầu đặt riêng",
                    icon = Icons.Filled.AutoAwesome,
                    iconBg = UriiColors.SoftOrderTile,
                    iconTint = UriiColors.PrimaryDark,
                    onClick = onOpenCustomOrder
                )
            }

            item {
                CreateFeatureCard(
                    title = "Urii Game",
                    description = "Chơi Lật Thẻ Tìm Cặp, Hứng Hạt Nhựa và nhận Xu Urii mỗi ngày (1 xu = 1₫).",
                    ctaLabel = "Vào Urii Game",
                    icon = Icons.Filled.VideogameAsset,
                    iconBg = UriiColors.Cream,
                    iconTint = UriiColors.OnSurface,
                    onClick = onOpenPixelStudio
                )
            }

            item {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Lối tắt của bạn",
                    style = MaterialTheme.typography.titleMedium,
                    color = UriiColors.OnSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CreateQuickShortcut(
                        label = "Map đã lưu",
                        icon = Icons.Filled.Bookmark,
                        onClick = onOpenSavedMaps,
                        modifier = Modifier.weight(1f)
                    )
                    CreateQuickShortcut(
                        label = "Đơn đặt riêng",
                        icon = Icons.Filled.History,
                        onClick = onOpenCustomOrderHistory,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateFeatureCard(
    title: String,
    description: String,
    ctaLabel: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = UriiColors.SurfaceCard,
        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = iconBg,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = UriiColors.OnSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = UriiColors.OnSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = UriiColors.PrimaryContainer,
                    modifier = Modifier.heightIn(min = 36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = ctaLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = UriiColors.Primary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = UriiColors.Primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateQuickShortcut(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = UriiColors.SurfaceCard,
        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
        shadowElevation = 2.dp,
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = UriiColors.Primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = UriiColors.OnSurface,
                maxLines = 1
            )
        }
    }
}

@Preview(name = "Create Hub (390x780)", widthDp = 390, heightDp = 780)
@Composable
private fun CreateHubScreenPreview() {
    UriiTheme {
        CreateHubScreen(
            onOpenSampleMaps = {},
            onOpenCreateMap = {},
            onOpenCustomOrder = {},
            onOpenPixelStudio = {},
            onOpenSavedMaps = {},
        ) {}
    }
}
