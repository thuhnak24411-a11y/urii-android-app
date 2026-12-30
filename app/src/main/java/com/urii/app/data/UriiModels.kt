package com.urii.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ==================== CATALOG ====================
@Serializable
data class CategoryDto(
    @SerialName("_id") val id: String = "",
    val name: String = "",
    val slug: String = ""
)

@Serializable
data class ProductVariantDto(
    val name: String = "",
    val price: Long = 0,
    val stock: Int = 0,
    val reservedStock: Int = 0,
    val image: String? = null
) {
    val availableStock: Int get() = (stock - reservedStock).coerceAtLeast(0)
}

@Serializable
data class ProductDto(
    @SerialName("_id") val mongoId: String? = null,
    val id: String = "",
    val name: String = "",
    val slug: String = "",
    val category: String = "",
    val image: String? = null,
    val isSale: Boolean = false,
    val originalPrice: Long? = null,
    val currentPrice: Long? = null,
    val price: Long? = null,
    val rating: Double = 0.0,
    val reviewCount: Int = 0,
    val stock: Int = 0,
    val reservedStock: Int = 0,
    val description: String? = null,
    val specifications: Map<String, String> = emptyMap(),
    val variants: List<ProductVariantDto> = emptyList()
) {
    val effectiveId: String get() = id.ifBlank { mongoId.orEmpty() }
    val displayPrice: Long get() = currentPrice ?: price ?: variants.firstOrNull()?.price ?: 0L
    val availableStock: Int get() = if (variants.isNotEmpty()) variants.sumOf { it.availableStock } else (stock - reservedStock).coerceAtLeast(0)
}

@Serializable
data class LikedProductDto(
    val id: String = "",
    val productId: String = "",
    val liked: Boolean = true
)

// ==================== CART ====================
@Serializable
data class CartItemDto(
    val itemId: String = "",
    val productId: String = "",
    val variantIndex: Int? = null,
    val variantName: String? = null,
    val productName: String? = null,
    val name: String? = null,
    val image: String? = null,
    val unitPrice: Long? = null,
    val price: Long? = null,
    val quantity: Int = 1,
    val selected: Boolean = true,
    val stock: Int? = null
) {
    val displayName: String get() = productName?.takeIf { it.isNotBlank() } ?: name?.takeIf { it.isNotBlank() } ?: productId
    val effectivePrice: Long get() = unitPrice ?: price ?: 0L
}

@Serializable
data class CartDto(
    val items: List<CartItemDto> = emptyList()
)

@Serializable
data class AddCartItemRequest(
    val productId: String,
    val variantIndex: Int? = null,
    val variantName: String? = null,
    val quantity: Int = 1,
    val selected: Boolean = true
)

@Serializable
data class UpdateCartItemRequest(
    val quantity: Int? = null,
    val selected: Boolean? = null
)

// ==================== VOUCHER ====================
@Serializable
data class VoucherDto(
    val id: String = "",
    val code: String = "",
    val name: String = "",
    val description: String? = null,
    val type: String = "fixed", // shipping | percent | fixed
    val discountValue: Long = 0,
    val minOrder: Long = 0,
    val maxDiscount: Long? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val isActive: Boolean = true
)

@Serializable
data class UserVoucherDto(
    val id: String? = null,
    val voucherId: String = "",
    val code: String = "",
    val source: String? = null,
    val isUsed: Boolean = false,
    val voucher: VoucherDto? = null,
    val name: String? = null,
    val description: String? = null,
    val type: String? = null,
    val discountValue: Long? = null,
    val minOrder: Long? = null,
    val maxDiscount: Long? = null,
    val endDate: String? = null
) {
    val asVoucher: VoucherDto
        get() = voucher ?: VoucherDto(
            id = voucherId.ifBlank { id.orEmpty() },
            code = code,
            name = name ?: code,
            description = description,
            type = type ?: "fixed",
            discountValue = discountValue ?: 0L,
            minOrder = minOrder ?: 0L,
            maxDiscount = maxDiscount,
            endDate = endDate
        )
}

@Serializable
data class AvailableVouchersResponse(
    val vouchers: List<VoucherDto> = emptyList(),
    val unclaimedVouchers: List<VoucherDto> = emptyList(),
    val birthdayEligible: Boolean = false
)

@Serializable
data class ClaimVoucherRequest(val voucherId: String)

@Serializable
data class VoucherCheckResponse(
    val valid: Boolean = false,
    val message: String? = null,
    val voucher: VoucherDto? = null
)

// ==================== ORDERS & PAYMENT ====================
@Serializable
data class OrderItemDto(
    val productId: String = "",
    val name: String = "",
    val price: Long? = null,
    val unitPrice: Long? = null,
    val quantity: Int = 1,
    val image: String? = null,
    val variantIndex: Int? = null,
    val variantName: String? = null
) {
    val effectivePrice: Long get() = unitPrice ?: price ?: 0L
}

@Serializable
data class OrderAddressDto(
    val name: String = "",
    val phone: String = "",
    val address: String = ""
)

@Serializable
data class OrderPaymentSummaryDto(
    val methodId: String? = null,
    val method: String? = null,
    val statusId: String? = null,
    val status: String? = null
)

@Serializable
data class OrderShippingDto(
    val methodId: String? = null,
    val carrier: String? = null,
    val method: String? = null,
    val trackingNumber: String? = null,
    val fee: Long? = null
)

@Serializable
data class OrderTimelineDto(
    val statusId: String? = null,
    val status: String? = null,
    val time: String? = null,
    val note: String? = null
)

@Serializable
data class OrderVoucherAppliedDto(
    val voucherId: String = "",
    val discountAmount: Long = 0,
    val type: String? = null
)

@Serializable
data class OrderDto(
    @SerialName("_id") val mongoId: String? = null,
    val id: String = "",
    val slug: String? = null,
    val userName: String? = null,
    val date: String? = null,
    val statusId: String = "pending",
    val status: String? = null,
    val statusType: String? = null,
    val totalAmount: Long? = null,
    val total: String? = null,
    val note: String? = null,
    val createdAt: String? = null,
    val items: List<OrderItemDto> = emptyList(),
    val address: OrderAddressDto? = null,
    val payment: OrderPaymentSummaryDto? = null,
    val shipping: OrderShippingDto? = null,
    val timeline: List<OrderTimelineDto> = emptyList(),
    val returnStatusId: String? = null,
    val cancellationStatusId: String? = null,
    val vouchers: List<OrderVoucherAppliedDto> = emptyList(),
    val voucher: OrderVoucherAppliedDto? = null
) {
    val routeSlug: String get() = slug?.takeIf { it.isNotBlank() } ?: id
    val displayTotal: Long get() = totalAmount ?: total?.filter { it.isDigit() }?.toLongOrNull() ?: 0L
}

@Serializable
data class OrderStatusMetaDto(
    val id: String = "",
    val label: String = "",
    val allowCancelRequest: Boolean = false,
    val allowReturnRequest: Boolean = false
)

@Serializable
data class ReasonMetaDto(
    val id: String = "",
    val label: String = "",
    val requiresNote: Boolean = false
)

@Serializable
data class OrderMetadataDto(
    val orderStatuses: List<OrderStatusMetaDto> = emptyList(),
    val cancelReasons: List<ReasonMetaDto> = emptyList(),
    val returnReasons: List<ReasonMetaDto> = emptyList()
)

@Serializable
data class CreateOrderRequest(
    val codCheckoutKey: String? = null,
    val userName: String,
    val date: String,
    val status: String = "Đang chờ duyệt",
    val statusType: String = "pending",
    val total: String,
    val note: String? = null,
    val voucher: OrderVoucherAppliedDto? = null,
    val vouchers: List<OrderVoucherAppliedDto>? = null,
    val coinsUsed: Int = 0,
    val items: List<CreateOrderItemDto>,
    val payment: OrderPaymentSummaryDto,
    val shipping: OrderShippingDto,
    val address: OrderAddressDto
)

@Serializable
data class CreateOrderItemDto(
    val productId: String,
    val name: String,
    val price: Long,
    val quantity: Int,
    val image: String,
    val variantName: String? = null,
    val variantIndex: Int? = null
)

@Serializable
data class OrderPaymentInfoDto(
    val id: String = "",
    val orderId: String = "",
    val paymentCode: String = "",
    val amountDue: Long = 0,
    val currency: String = "VND",
    val methodId: String = "bank_transfer",
    val statusId: String = "awaiting_payment",
    val expiresAt: String = "",
    val paidAt: String? = null,
    val isExpired: Boolean = false,
    val isPayable: Boolean = false,
    val qrCodeUrl: String = "",
    val bankCode: String = "",
    val bankName: String = "",
    val accountNumber: String = "",
    val accountName: String = ""
)

@Serializable
data class CancelOrderRequest(
    val reasonId: String? = null,
    val note: String? = null
)

@Serializable
data class EvidenceMediaDto(
    val type: String = "image",
    val url: String
)

@Serializable
data class ReturnOrderRequest(
    val reasonId: String,
    val note: String = "",
    val requestType: String = "return_and_refund",
    val evidence: List<EvidenceMediaDto> = emptyList()
)

// ==================== REVIEWS ====================
@Serializable
data class ReviewReplyDto(
    val id: String = "",
    val author: String? = null,
    val role: String? = null,
    val content: String = "",
    val createdAt: String? = null
)

@Serializable
data class ReviewProductDto(
    val id: String = "",
    val name: String = "",
    val image: String? = null,
    val slug: String? = null
)

@Serializable
data class ReviewDto(
    val id: String = "",
    val orderId: String = "",
    val productId: String = "",
    val productName: String? = null,
    val productImage: String? = null,
    val product: ReviewProductDto? = null,
    val author: String? = null,
    val userName: String? = null,
    val avatar: String? = null,
    val userAvatar: String? = null,
    val rating: Int = 5,
    val variantName: String? = null,
    val content: String = "",
    val createdAt: String? = null,
    val images: List<String> = emptyList(),
    val videos: List<String> = emptyList(),
    val media: List<EvidenceMediaDto> = emptyList(),
    val replies: List<ReviewReplyDto> = emptyList(),
    val likesCount: Int = 0,
    val isLiked: Boolean = false
) {
    val resolvedProductName: String get() = productName?.takeIf { it.isNotBlank() } ?: product?.name?.takeIf { it.isNotBlank() } ?: productId
    val resolvedProductImage: String? get() = productImage?.takeIf { it.isNotBlank() } ?: product?.image?.takeIf { it.isNotBlank() }
    val resolvedAvatar: String? get() = userAvatar?.takeIf { it.isNotBlank() } ?: avatar?.takeIf { it.isNotBlank() }
    val allImages: List<String>
        get() = (images + media.filter { it.type == "image" }.map { it.url }).filter { it.isNotBlank() }.distinct()
    val allVideos: List<String>
        get() = (videos + media.filter { it.type == "video" }.map { it.url }).filter { it.isNotBlank() }.distinct()
}

@Serializable
data class EligibleReviewOrderDto(
    val orderId: String = "",
    val productId: String = "",
    val productName: String = "",
    val productImage: String? = null,
    val variantName: String? = null
)

@Serializable
data class CreateReviewRequest(
    val orderId: String,
    val productId: String,
    val rating: Int,
    val content: String,
    val media: List<EvidenceMediaDto> = emptyList()
)

// ==================== MAPS ====================
@Serializable
data class SampleMapDto(
    @SerialName("map_id") val mapId: String = "",
    val slug: String? = null,
    @SerialName("map_name") val mapName: String = "",
    val author: String? = null,
    @SerialName("main_image") val mainImage: String? = null,
    @SerialName("gallery_images") val galleryImages: List<String> = emptyList(),
    val difficulty: String? = null,
    val categories: List<String> = emptyList(),
    @SerialName("grid_size") val gridSize: String? = null,
    @SerialName("bead_type") val beadType: String? = null,
    @SerialName("total_beads") val totalBeads: Int = 0,
    @SerialName("download_link") val downloadLink: String? = null,
    val description: String? = null,
    @SerialName("related_product_ids") val relatedProductIds: List<String> = emptyList()
)

@Serializable
data class SavedMapDto(
    val id: String = "",
    val mapId: String = "",
    val title: String = "",
    val author: String? = null,
    val image: String? = null,
    val rating: Double? = null,
    val liked: Boolean = true
)

@Serializable
data class SaveMapRequest(val mapId: String)

@Serializable
data class RenameMapRequest(val title: String)

// ==================== CUSTOM ORDERS ====================
@Serializable
data class CustomOrderDto(
    val id: String = "",
    val mapId: String? = null,
    val fullName: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val requestName: String = "",
    val size: String = "",
    val beadType: String = "",
    val description: String = "",
    val imageNote: String = "",
    val imageUrl: String = "",
    val quotedPrice: Long? = null,
    val quoteNote: String? = null,
    val quoteVersion: Int? = null,
    val quoteDecision: String? = null,
    val status: String = "pending",
    val createdAt: String? = null
)

@Serializable
data class CreateCustomOrderRequest(
    val fullName: String,
    val phone: String,
    val email: String,
    val requestName: String,
    val size: String,
    val beadType: String,
    val description: String,
    val imageNote: String = "",
    val imageUrl: String = "",
    val mapId: String? = null
)

@Serializable
data class QuoteResponseRequest(
    val decision: String, // accepted | rejected | negotiating
    val quoteVersion: Int,
    val proposedPrice: Long? = null,
    val note: String? = null
)

// ==================== BLOGS & COMMENTS ====================
@Serializable
data class BlogDto(
    val id: Int = 0,
    val title: String = "",
    val slug: String = "",
    val excerpt: String? = null,
    val content: String? = null,
    val image: String? = null,
    val thumbnail: String? = null,
    val author: String? = null,
    val avatar: String? = null,
    val cover: String? = null,
    val date: String? = null,
    val category: String? = null,
    val categoryId: String? = null,
    val isFeatured: Boolean = false,
    val likes: Int = 0,
    val comments: Int = 0,
    val views: Int = 0,
    val status: String? = null,
    val userId: String? = null
)

@Serializable
data class CreateBlogRequest(
    val title: String,
    val excerpt: String,
    val content: String,
    val category: String,
    val image: String = ""
)

@Serializable
data class LikedBlogDto(
    val id: String = "",
    val blogId: Int = 0
)

@Serializable
data class LikeBlogRequest(val blogId: String)

@Serializable
data class CommentReactionDto(
    val userId: String = "",
    val emoji: String = ""
)

@Serializable
data class CommentReplyDto(
    val id: String = "",
    val author: String? = null,
    val avatar: String? = null,
    val cover: String? = null,
    val content: String = "",
    val time: String? = null,
    val replyToAuthor: String? = null,
    val reactions: List<CommentReactionDto> = emptyList()
)

@Serializable
data class CommentDto(
    val id: Int = 0,
    val blogId: Int = 0,
    val author: String? = null,
    val avatar: String? = null,
    val cover: String? = null,
    val content: String = "",
    val time: String? = null,
    val reactions: List<CommentReactionDto> = emptyList(),
    val replies: List<CommentReplyDto> = emptyList()
)

@Serializable
data class CreateCommentRequest(
    val blogId: Int,
    val content: String
)

@Serializable
data class CreateReplyRequest(
    val content: String,
    val replyToAuthor: String? = null
)

@Serializable
data class ReactCommentRequest(
    val emoji: String,
    val replyId: String? = null
)

// ==================== NOTIFICATIONS ====================
@Serializable
data class NotificationDto(
    val id: String = "",
    val typeId: String = "",
    val categoryId: String? = null,
    val categoryLabel: String? = null,
    val priority: String? = null,
    val icon: String? = null,
    val actionUrl: String? = null,
    val title: String? = null,
    val message: String? = null,
    val isRead: Boolean = false,
    val createdAt: String? = null
)

// ==================== PROFILE & UPLOAD ====================
@Serializable
data class UpdateProfileRequest(
    val name: String? = null,
    val phone: String? = null,
    val birth: String? = null,
    val address: String? = null,
    val interests: String? = null,
    val gender: String? = null,
    val avatar: String? = null,
    val cover: String? = null,
    val bio: String? = null,
    val settings: UserSettingsDto? = null
)

@Serializable
data class UserSettingsDto(
    val themeMode: String = "system",
    val language: String = "vi",
    val notifOrders: Boolean = true,
    val notifPromo: Boolean = true,
    val notifCommunity: Boolean = true,
    val gameSoundEnabled: Boolean = true
)

@Serializable
data class ReviewLikeResponse(
    val id: String = "",
    val likesCount: Int = 0,
    val isLiked: Boolean = false
)

@Serializable
data class BlogLikerDto(
    val userId: String = "",
    val name: String = "Thành viên Urii",
    val avatar: String? = null
)

@Serializable
data class BlogLikersResponse(
    val blogId: Int = 0,
    val total: Int = 0,
    val likers: List<BlogLikerDto> = emptyList()
)

@Serializable
data class RewardsResponse(
    val awarded: Int = 0,
    val message: String = "",
    val coins: Int = 0,
    val streak: Int = 0,
    val checkedInToday: Boolean = false,
    val nextCheckInReward: Int = 100,
    val dailyGameCoinsEarned: Int = 0,
    val dailyGameCoinsCap: Int = 1000
)

@Serializable
data class GameRewardRequest(
    val amount: Int,
    val game: String = "Urii Game"
)

@Serializable
data class ServerSavedAddressDto(
    val id: String = "",
    val receiverName: String = "",
    val phone: String = "",
    val detail: String = "",
    val ward: String = "",
    val province: String = "",
    val fullAddress: String = "",
    val isDefault: Boolean = false
)

@Serializable
data class SavedAddressesResponse(
    val addresses: List<ServerSavedAddressDto> = emptyList(),
    val defaultAddress: String? = null
)

@Serializable
data class ImageUploadResponse(
    val imageUrl: String? = null,
    val url: String? = null
) {
    val resolved: String get() = imageUrl?.takeIf { it.isNotBlank() } ?: url.orEmpty()
}

@Serializable
data class Base64UploadRequest(val image: String)

// ==================== CHAT & FAQ ====================
@Serializable
data class ChatFaqDto(
    val id: String = "",
    val intent: String = "",
    val title: String = "",
    val response: String = "",
    val quickReplies: List<String> = emptyList()
)

@Serializable
data class ChatMessageDto(
    val messageId: String? = null,
    val text: String = "",
    val sender: String = "bot", // user | bot | admin
    val timestamp: Long = 0,
    val type: String? = "text",
    val recalledAt: Long? = null
)

@Serializable
data class ChatSessionDto(
    val sessionId: String = "",
    val status: String = "ai", // ai | waiting | active
    val messages: List<ChatMessageDto> = emptyList()
)

@Serializable
data class ChatHistoryTurnDto(
    val role: String, // user | model | assistant
    val text: String
)

@Serializable
data class ChatChipDto(
    val label: String = "",
    val action: String = ""
) {
    val resolvedAction: String get() = action.ifBlank { label }
}

@Serializable
data class ChatMediaCardDto(
    val title: String = "",
    val subtitle: String? = null,
    val image: String? = null,
    val badge: String? = null,
    val url: String = ""
)

@Serializable
data class ChatAiRequest(
    val message: String,
    val history: List<ChatHistoryTurnDto> = emptyList(),
    val context: String? = null
)

@Serializable
data class ChatAiResponse(
    val reply: String? = null,
    val response: String? = null,
    val message: String? = null,
    val targetUrl: String? = null,
    val targetLabel: String? = null,
    val isWarning: Boolean = false,
    val chips: List<ChatChipDto> = emptyList(),
    val mediaCards: List<ChatMediaCardDto> = emptyList()
) {
    val text: String get() = reply ?: response ?: message ?: ""
}

@Serializable
data class CreateChatSessionRequest(val sessionId: String? = null)

@Serializable
data class AddChatMessageRequest(
    val text: String,
    val sender: String = "user",
    val type: String = "text"
)

// ==================== VIETNAM PROVINCES EXTERNAL API ====================
@Serializable
data class ProvinceWardDto(
    val code: Int = 0,
    val name: String = ""
)

@Serializable
data class ProvinceDto(
    val code: Int = 0,
    val name: String = "",
    val wards: List<ProvinceWardDto> = emptyList(),
    val districts: List<ProvinceWardDto> = emptyList()
)
