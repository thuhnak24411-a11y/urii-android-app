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
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isUsed) UriiColors.SurfaceContainer else UriiColors.SurfaceCard
    val accentBg = if (isUsed) UriiColors.OutlineVariant else UriiColors.Primary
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
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            // Left colored ticket stub
            Box(
                modifier = Modifier
                    .width(86.dp)
                    .fillMaxHeight()
                    .then(
                        if (isUsed) Modifier.background(accentBg)
                        else Modifier.background(UriiGradients.BrandRed)
                    )
                    .padding(vertical = 12.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(stubIcon, null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(18.dp))
                    Text(
                        text = headlineValue,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            lineHeight = 17.sp
                        ),
                        color = Color.White
                    )
                }
            }

            // Right content body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp, end = 12.dp, top = 11.dp, bottom = 11.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = voucher.name.ifBlank { voucher.code },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isUsed) UriiColors.OnSurfaceVariant else UriiColors.PrimaryDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (actionLabel != null && onActionClick != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = UriiColors.Primary,
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onActionClick)
                        ) {
                            Text(
                                actionLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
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
                Text(
                    text = "Mã: ${voucher.code}",
                    style = UriiMonoStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = UriiColors.Primary
                )
                Text(
                    text = voucher.description?.takeIf { it.isNotBlank() }
                        ?: "Đơn tối thiểu ${CurrencyFormatter.formatVnd(voucher.minOrder)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = UriiColors.OnSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Chạm để xem chi tiết & điều kiện áp dụng",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = UriiColors.Primary.copy(alpha = 0.78f)
                )
            }
        }

        // Perforated ticket notches + dashed tear line + outer border
        Canvas(modifier = Modifier.matchParentSize()) {
            val stubX = 86.dp.toPx()
            val notchR = 9.dp.toPx()
            val borderStroke = Stroke(width = 1.dp.toPx())
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

            // Vertical dashed tear line between stub and body
            drawLine(
                color = if (isUsed) Color(0xFFB5A5A2) else UriiColors.SoftTaglineBorder,
                start = Offset(stubX, notchR + 4f),
                end = Offset(stubX, size.height - notchR - 4f),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = dashEffect
            )

            // Top & bottom circular notches at the tear line
            drawCircle(color = notchColor, radius = notchR, center = Offset(stubX, 0f))
            drawCircle(color = notchColor, radius = notchR, center = Offset(stubX, size.height))

            // Subtle ticket outline arcs around notches
            drawArc(
                color = UriiColors.SoftCardBorder,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(stubX - notchR, -notchR),
                size = Size(notchR * 2, notchR * 2),
                style = borderStroke
            )
            drawArc(
                color = UriiColors.SoftCardBorder,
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
