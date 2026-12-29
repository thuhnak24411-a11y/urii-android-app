package com.urii.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.urii.app.R
import com.urii.app.core.datastore.RewardsSnapshot

/**
 * Shared fullscreen pinch-to-zoom & double-tap image viewer dialog (Blog & Product Detail).
 */
@Composable
fun UriiZoomableImageDialog(
    imageUrl: String,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.05f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.4f
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = nextScale
                        offset = if (nextScale > 1.05f) offset + pan else Offset.Zero
                    }
                }
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = "Ảnh phóng to",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y,
                    )
            )
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.18f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 40.dp, end = 18.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, "Đóng", tint = Color.White)
                }
            }
            Text(
                text = "Chụm để phóng to • Chạm đúp để đặt lại",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp)
            )
        }
    }
}

/**
 * Daily Check-In popup with 7-day streak cards, explicit X close button, and 1 xu = 1đ info.
 */
@Composable
fun DailyCheckInDialog(
    rewards: RewardsSnapshot,
    rewardForDay: (Int) -> Int,
    onCheckIn: () -> Unit,
    onDismiss: () -> Unit,
) {
    val activeDayCount = (rewards.streak % 7).let { if (it == 0 && rewards.checkedInToday) 7 else it }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = UriiColors.SurfaceCard,
            shadowElevation = 8.dp,
            border = BorderStroke(1.2.dp, UriiColors.SoftTaglineBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header with X close button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(UriiGradients.WarmCream)
                        .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.align(Alignment.CenterStart).padding(end = 36.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.urii_mascot_wave),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(46.dp, 36.dp),
                        )
                        Column {
                            Text(
                                "Điểm danh nhận Xu!",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = UriiColors.PrimaryDark,
                            )
                            Text(
                                "1 xu = 1₫ • Chuỗi ${rewards.streak} ngày",
                                style = MaterialTheme.typography.labelSmall,
                                color = UriiColors.OnSurfaceVariant,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.CenterEnd).size(36.dp),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Đóng", tint = UriiColors.PrimaryDark)
                    }
                }
                UriiCheckerboardStrip(rows = 1, squareSize = 7.dp, primaryColor = UriiColors.Primary, secondaryColor = UriiColors.Cream)

                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // 7-day grid (4 + 3)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (d in 0..3) {
                            CheckInDayTile(
                                dayLabel = "N${d + 1}",
                                amount = rewardForDay(d),
                                claimed = d < activeDayCount,
                                isToday = !rewards.checkedInToday && d == activeDayCount,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (d in 4..6) {
                            CheckInDayTile(
                                dayLabel = "N${d + 1}",
                                amount = rewardForDay(d),
                                claimed = d < activeDayCount,
                                isToday = !rewards.checkedInToday && d == activeDayCount,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Image(
                            painter = painterResource(R.drawable.ic_urii_coin),
                            contentDescription = "Xu Urii",
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            UriiStrings.t("Số dư hiện tại: ${rewards.coins} Xu", "Current balance: ${rewards.coins} Coins"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = UriiColors.PrimaryDark,
                        )
                    }

                    if (rewards.checkedInToday) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = UriiColors.SuccessContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.CheckCircle, null, tint = UriiColors.Success, modifier = Modifier.size(18.dp))
                                Text(
                                    "  Đã điểm danh hôm nay!",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = UriiColors.OnSuccessContainer,
                                )
                            }
                        }
                    } else {
                        UriiGradientButton(
                            text = "Điểm danh nhận +${rewards.nextCheckInReward} xu",
                            onClick = onCheckIn,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckInDayTile(
    dayLabel: String,
    amount: Int,
    claimed: Boolean,
    isToday: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = when {
            claimed -> UriiColors.SuccessContainer
            isToday -> UriiColors.Cream
            else -> UriiColors.HeroCream
        },
        border = BorderStroke(
            width = if (isToday) 1.6.dp else 0.8.dp,
            color = when {
                isToday -> UriiColors.Primary
                claimed -> UriiColors.Success.copy(alpha = 0.4f)
                else -> UriiColors.SoftCardBorder
            },
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(dayLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = UriiColors.PrimaryDark)
            if (claimed) {
                Icon(Icons.Filled.CheckCircle, null, tint = UriiColors.Success, modifier = Modifier.size(16.dp))
            } else {
                Image(
                    painter = painterResource(R.drawable.ic_urii_coin),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                "+$amount",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = UriiColors.OnSurface,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Shared detailed confirmation warning dialog for Logout, Delete Address,
 * Remove Saved Map, Delete Account, and other irreversible actions.
 */
@Composable
fun UriiConfirmWarningDialog(
    title: String,
    message: String,
    confirmLabel: String = "Xác nhận",
    dismissLabel: String = "Hủy",
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UriiColors.SurfaceCard,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = if (isDestructive) UriiColors.Error else UriiColors.PrimaryDark
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = UriiColors.OnSurfaceVariant
            )
        },
        confirmButton = {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isDestructive) UriiColors.Error else UriiColors.Primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onConfirm)
            ) {
                Text(
                    text = confirmLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text(dismissLabel, color = UriiColors.OnSurfaceVariant, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

