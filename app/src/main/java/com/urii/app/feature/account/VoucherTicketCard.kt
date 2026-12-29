package com.urii.app.feature.account

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.urii.app.core.common.CurrencyFormatter
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiGradients
import com.urii.app.core.designsystem.UriiMonoStyle
import com.urii.app.core.designsystem.UriiStatusBadge
import com.urii.app.data.VoucherDto

/**
 * Perforated ticket-shaped voucher card with semicircular side notches, dashed divider,
 * bold emphasized discount value/title, and click-to-inspect policy dialog.
 */
@Composable
fun VoucherTicketCard(
    voucher: VoucherDto,
    badgeLabel: String? = null,
    isUsed: Boolean = false,
    isClaimed: Boolean = false,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isUsed -> UriiColors.SurfaceContainer
        isClaimed -> UriiColors.SurfaceCard
        else -> UriiColors.HeroCream
    }
    val stubBrush = when {
        isUsed -> null
        isClaimed -> UriiGradients.BrandRed
        else -> androidx.compose.ui.graphics.Brush.linearGradient(
            listOf(Color(0xFFD98200), Color(0xFFB55C00))
        )
    }
    val accentBg = UriiColors.OutlineVariant
    val notchColor = MaterialTheme.colorScheme.background

    val headlineValue = when {
        voucher.type == "shipping" -> "FREE\nSHIP"
        voucher.type == "percent" && voucher.discountValue > 0 -> "-${voucher.discountValue}%"
        voucher.discountValue > 0 -> "-${(voucher.discountValue / 1000).coerceAtLeast(1)}K"
        else -> "URII"
    }
    val stubIcon = when (voucher.type) {
        "shipping" -> Icons.Filled.LocalShipping
        "percent" -> Icons.Filled.Percent
        else -> Icons.Filled.ConfirmationNumber
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            // Left colored ticket stub (compact height)
            Box(
                modifier = Modifier
                    .width(74.dp)
                    .fillMaxHeight()
                    .then(
                        if (stubBrush != null) Modifier.background(stubBrush)
                        else Modifier.background(accentBg)
                    )
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(stubIcon, null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(16.dp))
                    Text(
                        text = headlineValue,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            lineHeight = 14.sp
                        ),
                        color = Color.White
                    )
                }
            }

            // Right content body (compact padding)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 13.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = voucher.name.ifBlank { voucher.code },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isUsed) UriiColors.OnSurfaceVariant else UriiColors.PrimaryDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (actionLabel != null && onActionClick != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFC96F00),
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onActionClick)
                        ) {
                            Text(
                                actionLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                            )
                        }
                    } else if (badgeLabel != null) {
                        UriiStatusBadge(
                            badgeLabel,
                            if (isUsed) UriiColors.SurfaceContainerHigh else UriiColors.SuccessContainer,
                            if (isUsed) UriiColors.OnSurfaceVariant else UriiColors.OnSuccessContainer
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mã: ${voucher.code}",
                        style = UriiMonoStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                        color = if (isUsed) UriiColors.OnSurfaceVariant else if (isClaimed) UriiColors.Primary else Color(0xFFB55C00)
                    )
                    Text(
                        text = "Đơn từ ${CurrencyFormatter.formatVnd(voucher.minOrder)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = UriiColors.OnSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        // Perforated ticket notches + dashed tear line
        Canvas(modifier = Modifier.matchParentSize()) {
            val stubX = 74.dp.toPx()
            val notchR = 7.dp.toPx()
            val borderStroke = Stroke(width = 1.dp.toPx())
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

            drawLine(
                color = if (isUsed) Color(0xFFB5A5A2) else if (isClaimed) UriiColors.SoftTaglineBorder else Color(0xFFE0B46E),
                start = Offset(stubX, notchR + 3f),
                end = Offset(stubX, size.height - notchR - 3f),
                strokeWidth = 1.3.dp.toPx(),
                pathEffect = dashEffect
            )

            drawCircle(color = notchColor, radius = notchR, center = Offset(stubX, 0f))
            drawCircle(color = notchColor, radius = notchR, center = Offset(stubX, size.height))

            drawArc(
                color = if (isClaimed) UriiColors.SoftCardBorder else Color(0xFFE0B46E),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(stubX - notchR, -notchR),
                size = Size(notchR * 2, notchR * 2),
                style = borderStroke
            )
            drawArc(
                color = if (isClaimed) UriiColors.SoftCardBorder else Color(0xFFE0B46E),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(stubX - notchR, size.height - notchR),
                size = Size(notchR * 2, notchR * 2),
                style = borderStroke
            )
        }
    }
}

@Composable
fun VoucherPolicyDialog(
    voucher: VoucherDto,
    isUsed: Boolean,
    onDismiss: () -> Unit,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val discountDesc = when (voucher.type) {
        "shipping" -> "Giảm phí vận chuyển ${if (voucher.discountValue > 0) CurrencyFormatter.formatVnd(voucher.discountValue) else "tối đa theo chương trình"}"
        "percent" -> "Giảm ${voucher.discountValue}% giá trị đơn hàng" +
            (voucher.maxDiscount?.takeIf { it > 0 }?.let { " (tối đa ${CurrencyFormatter.formatVnd(it)})" } ?: "")
        else -> "Giảm trực tiếp ${CurrencyFormatter.formatVnd(voucher.discountValue)}"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UriiColors.SurfaceCard,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    voucher.name.ifBlank { voucher.code },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = UriiColors.PrimaryDark
                )
                Text("Mã ưu đãi: ${voucher.code}", style = UriiMonoStyle, color = UriiColors.Primary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = UriiColors.Cream, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        discountDesc,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = UriiColors.PrimaryDark,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                if (!voucher.description.isNullOrBlank()) {
                    Text(voucher.description, style = MaterialTheme.typography.bodyMedium, color = UriiColors.OnSurface)
                }
                HorizontalDivider(color = UriiColors.OutlineVariant)
                Text("Điều kiện & chính sách áp dụng", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark)
                Text(
                    buildString {
                        append("• Đơn hàng tối thiểu: ${CurrencyFormatter.formatVnd(voucher.minOrder)}\n")
                        append("• Trạng thái: ${if (isUsed) "Đã sử dụng" else "Còn hiệu lực"}\n")
                        if (!voucher.endDate.isNullOrBlank()) append("• Hạn sử dụng: ${voucher.endDate.take(10)}\n")
                        append("• Áp dụng cho các sản phẩm hạt nhựa ủi, kit DIY và phụ kiện trên ứng dụng Urii Shopping.\n")
                        append("• Mỗi đơn hàng áp dụng theo quy tắc cộng dồn ưu đãi hiện hành; không quy đổi thành tiền mặt.")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = UriiColors.OnSurfaceVariant
                )
            }
        },
        confirmButton = {
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = { onAction(); onDismiss() }) {
                    Text(actionLabel, color = UriiColors.Primary, fontWeight = FontWeight.Bold)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Đã hiểu", color = UriiColors.Primary, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = if (actionLabel != null && onAction != null) {
            { TextButton(onClick = onDismiss) { Text("Đóng", color = UriiColors.OnSurfaceVariant) } }
        } else null
    )
}
