package com.urii.app.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.urii.app.R
import com.urii.app.core.common.CurrencyFormatter
import com.urii.app.core.network.ImageUrlResolver
import com.urii.app.data.ProductDto
import kotlin.math.ceil

/**
 * Crisp retro red–ivory checkerboard strip used sparingly as a brand accent
 * (edges of Splash/Welcome, featured banners, or section dividers).
 */
@Composable
fun UriiCheckerboardStrip(
    modifier: Modifier = Modifier,
    rows: Int = 2,
    squareSize: Dp = 10.dp,
    primaryColor: Color = UriiColors.Primary,
    secondaryColor: Color = UriiColors.Surface,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(squareSize * rows)
    ) {
        val sq = squareSize.toPx()
        val cols = ceil(size.width / sq).toInt()
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val color = if (((r + c) % 2) == 0) primaryColor else secondaryColor
                drawRect(
                    color = color,
                    topLeft = Offset(c * sq, r * sq),
                    size = Size(sq + 0.5f, sq + 0.5f)
                )
            }
        }
    }
}

/**
 * Controlled brand gradient CTA button (#B20D16 -> #7D1018).
 * Use only for primary actions across the app.
 */
@Composable
fun UriiGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(999.dp)
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = shape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = UriiColors.OnPrimary,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = UriiColors.OnPrimary.copy(alpha = 0.85f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 2.dp,
            pressedElevation = 1.dp,
            disabledElevation = 0.dp
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(shape)
                .background(
                    brush = if (enabled && !loading) {
                        UriiGradients.BrandRed
                    } else {
                        androidx.compose.ui.graphics.SolidColor(UriiColors.Primary.copy(alpha = 0.45f))
                    }
                )
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = UriiColors.OnPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = UriiColors.OnPrimary,
                    maxLines = 1
                )
                if (trailingIcon != null && !loading) {
                    Spacer(modifier = Modifier.width(8.dp))
                    trailingIcon()
                }
            }
        }
    }
}

/**
 * Clean warm ivory backdrop matching the Retro Checkerboard brand identity.
 */
@Composable
fun UriiSoftBackdrop(
    modifier: Modifier = Modifier,
    showTopCheckerboard: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush = UriiGradients.HeroWarmBackdrop)
    ) {
        if (showTopCheckerboard) {
            UriiCheckerboardStrip(
                rows = 2,
                squareSize = 10.dp,
                primaryColor = UriiColors.Primary,
                secondaryColor = UriiColors.Surface,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
        content()
    }
}

@Composable
fun UriiTaglinePill(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = UriiColors.Cream,
        border = BorderStroke(1.dp, UriiColors.SoftTaglineBorder)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold
            ),
            color = UriiColors.PrimaryDark,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun UriiTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    Surface(color = UriiColors.Surface, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(horizontal = if (onBack != null) 6.dp else UriiSpacing.PageMargin),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = UriiColors.PrimaryDark
                        )
                    }
                }
                Text(
                    text = UriiStrings.auto(title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = UriiColors.PrimaryDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                actions()
            }
            HorizontalDivider(thickness = 1.dp, color = UriiColors.SoftDivider)
        }
    }
}

/**
 * Branded empty / error / success mascot state using official Urii mascot PNGs.
 * Keeps mascot tasteful (<= 88dp) and never distorts its original aspect ratio.
 */
@Composable
fun UriiMascotState(
    message: String,
    modifier: Modifier = Modifier,
    @DrawableRes mascotRes: Int = R.drawable.urii_mascot_wave,
    title: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(UriiSpacing.Xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(UriiSpacing.Sm)
    ) {
        Surface(
            shape = CircleShape,
            color = UriiColors.Cream,
            border = BorderStroke(1.dp, UriiColors.SoftTaglineBorder),
            modifier = Modifier.size(88.dp)
        ) {
            Image(
                painter = painterResource(id = mascotRes),
                contentDescription = "Urii Mascot",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            )
        }
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = UriiColors.PrimaryDark,
                textAlign = TextAlign.Center
            )
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = UriiColors.OnSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    color = UriiColors.Primary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun UriiLoadingView(
    modifier: Modifier = Modifier,
    message: String = "Đang tải dữ liệu..."
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                color = UriiColors.Primary,
                strokeWidth = 3.dp,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = UriiColors.OnSurfaceVariant
            )
        }
    }
}

@Composable
fun UriiEmptyView(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    UriiMascotState(
        message = UriiStrings.auto(message),
        modifier = modifier,
        mascotRes = R.drawable.urii_mascot_wave,
        actionLabel = actionLabel?.let { UriiStrings.auto(it) },
        onAction = onAction
    )
}

@Composable
fun UriiErrorView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    UriiMascotState(
        title = UriiStrings.t("Ôi, có chút trục trặc!", "Oops, something went wrong!"),
        message = UriiStrings.auto(message),
        modifier = modifier,
        mascotRes = R.drawable.urii_mascot_wave,
        actionLabel = UriiStrings.t("Thử lại", "Retry"),
        onAction = onRetry
    )
}

@Composable
fun UriiStatusBadge(
    text: String,
    containerColor: Color = UriiColors.Cream,
    contentColor: Color = UriiColors.PrimaryDark
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = UriiStrings.auto(text),
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun UriiProductCard(
    product: ProductDto,
    isLiked: Boolean,
    onClick: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = UriiColors.SurfaceCard,
        shadowElevation = 2.dp,
        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 6.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(UriiColors.HeroCream)
            ) {
                AsyncImage(
                    model = ImageUrlResolver.resolve(product.image),
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    error = painterResource(R.drawable.urii_logo_mark),
                    placeholder = painterResource(R.drawable.urii_logo_mark),
                    modifier = Modifier.fillMaxSize()
                )
                if (product.isSale && (product.originalPrice ?: 0L) > product.displayPrice) {
                    val pct = (((product.originalPrice!! - product.displayPrice) * 100) / product.originalPrice).toInt()
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = UriiColors.Secondary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "-$pct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = UriiColors.OnSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = UriiColors.SurfaceCard.copy(alpha = 0.94f),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleLike)
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Yêu thích",
                        tint = if (isLiked) UriiColors.Primary else UriiColors.OnSurfaceVariant,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = UriiColors.OnSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (product.reviewCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color(0xFFD99000),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${"%.1f".format(product.rating)} (${product.reviewCount})",
                            style = MaterialTheme.typography.bodySmall,
                            color = UriiColors.OnSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                        Text(
                            text = CurrencyFormatter.formatVnd(product.displayPrice),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = UriiColors.Primary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (product.isSale && (product.originalPrice ?: 0L) > product.displayPrice) {
                            Text(
                                text = CurrencyFormatter.formatVnd(product.originalPrice!!),
                                style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                                color = UriiColors.OnSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = UriiColors.Primary,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onAddToCart)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddShoppingCart,
                            contentDescription = "Thêm vào giỏ",
                            tint = UriiColors.OnPrimary,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

fun stripHtml(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return raw
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .trim()
}
