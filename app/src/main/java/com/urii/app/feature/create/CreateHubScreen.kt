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
                                    text = com.urii.app.core.designsystem.UriiStrings.t("Không gian sáng tạo Urii", "Urii Creative Space"),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = UriiColors.PrimaryDark
                                )
                                Text(
                                    text = com.urii.app.core.designsystem.UriiStrings.t(
                                        "Chọn công cụ bạn muốn để lên ý tưởng, chuyển ảnh thành map hạt ủi hoặc đặt làm thành phẩm theo yêu cầu.",
                                        "Choose a tool to explore bead patterns, convert photos to maps, or order custom handmade art."
                                    ),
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
                    title = com.urii.app.core.designsystem.UriiStrings.t("Thư viện Map mẫu", "Sample Maps"),
                    description = com.urii.app.core.designsystem.UriiStrings.t(
                        "60+ mẫu Perler Beads theo độ khó Dễ, Trung bình, Khó — lưu và đổi tên dễ dàng.",
                        "60+ Perler bead patterns sorted by Easy, Medium, and Hard — save and rename easily."
                    ),
                    ctaLabel = com.urii.app.core.designsystem.UriiStrings.t("Khám phá map mẫu", "Explore maps"),
                    icon = Icons.Filled.GridView,
                    iconBg = UriiColors.SoftProductsTile,
                    iconTint = UriiColors.Primary,
                    onClick = onOpenSampleMaps
                )
            }

            item {
                CreateFeatureCard(
                    title = com.urii.app.core.designsystem.UriiStrings.t("Tạo Map từ ảnh", "Image to Bead Map"),
                    description = com.urii.app.core.designsystem.UriiStrings.t(
                        "Chọn ảnh yêu thích và chuyển đổi tự động sang bảng màu hạt ủi chuẩn, xuất hướng dẫn.",
                        "Turn any photo into a Perler bead pattern with color counts and step-by-step guide."
                    ),
                    ctaLabel = com.urii.app.core.designsystem.UriiStrings.t("Tạo map ngay", "Create map"),
                    icon = Icons.Filled.AutoFixHigh,
                    iconBg = UriiColors.SoftMapsTile,
                    iconTint = UriiColors.Warning,
                    onClick = onOpenCreateMap
                )
            }

            item {
                CreateFeatureCard(
                    title = com.urii.app.core.designsystem.UriiStrings.t("Đặt theo yêu cầu", "Custom Order"),
                    description = com.urii.app.core.designsystem.UriiStrings.t(
                        "Gửi ý tưởng, ảnh tham khảo và kích thước mong muốn để đội ngũ Urii báo giá & thực hiện.",
                        "Send your idea, photo, and preferred size for a custom quote and handmade crafting."
                    ),
                    ctaLabel = com.urii.app.core.designsystem.UriiStrings.t("Gửi yêu cầu đặt riêng", "Request custom"),
                    icon = Icons.Filled.AutoAwesome,
                    iconBg = UriiColors.SoftOrderTile,
                    iconTint = UriiColors.PrimaryDark,
                    onClick = onOpenCustomOrder
                )
            }

            item {
                CreateFeatureCard(
                    title = "Urii Game",
                    description = com.urii.app.core.designsystem.UriiStrings.t(
                        "Chơi Lật Thẻ Tìm Cặp, Hứng Hạt Nhựa và nhận Xu Urii mỗi ngày (1 xu = 1₫).",
                        "Play Memory Match & Bead Catcher to earn Urii Coins every day (1 coin = 1₫)."
                    ),
                    ctaLabel = com.urii.app.core.designsystem.UriiStrings.t("Vào Urii Game", "Open Urii Game"),
                    icon = Icons.Filled.VideogameAsset,
                    iconBg = UriiColors.Cream,
                    iconTint = UriiColors.OnSurface,
                    onClick = onOpenPixelStudio
                )
            }

            item {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = com.urii.app.core.designsystem.UriiStrings.t("Lối tắt của bạn", "Your shortcuts"),
                    style = MaterialTheme.typography.titleMedium,
                    color = UriiColors.OnSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CreateQuickShortcut(
                        label = com.urii.app.core.designsystem.UriiStrings.t("Map đã lưu", "Saved Maps"),
                        icon = Icons.Filled.Bookmark,
                        onClick = onOpenSavedMaps,
                        modifier = Modifier.weight(1f)
                    )
                    CreateQuickShortcut(
                        label = com.urii.app.core.designsystem.UriiStrings.t("Đơn đặt riêng", "Custom Orders"),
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
