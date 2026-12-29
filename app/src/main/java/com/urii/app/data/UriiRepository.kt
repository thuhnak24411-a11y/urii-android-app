package com.urii.app.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import androidx.core.net.toUri
import java.io.ByteArrayOutputStream
import com.urii.app.core.common.ApiResult
import com.urii.app.core.common.UriiImageDecoder
import com.urii.app.core.datastore.SessionStore
import com.urii.app.core.datastore.SessionUser
import com.urii.app.core.network.HttpErrorParser
import com.urii.app.data.remote.dto.AuthUserDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single cohesive repository wrapping all verified `my-server-mongodb` REST endpoints.
 * Tolerantly unwraps either raw JSON arrays or `{ items/products/orders/...: [...] }` envelopes.
 */
@Singleton
class UriiRepository @Inject constructor(
    private val api: UriiApi,
    private val provinceApi: ProvinceApi,
    private val sessionStore: SessionStore,
    private val json: Json
) {
    private inline fun <reified T> unwrapList(element: JsonElement, vararg keys: String): List<T> {
        val arr: JsonArray = when (element) {
            is JsonArray -> element
            is JsonObject -> {
                keys.firstNotNullOfOrNull { element[it] as? JsonArray }
                    ?: element.values.firstOrNull { it is JsonArray } as? JsonArray
                    ?: JsonArray(emptyList())
            }
            else -> JsonArray(emptyList())
        }
        return arr.mapNotNull { runCatching { json.decodeFromJsonElement<T>(it) }.getOrNull() }
    }

    private inline fun <reified T> unwrapObject(element: JsonElement, vararg keys: String): T? {
        if (element is JsonObject) {
            keys.forEach { k ->
                element[k]?.let { nested ->
                    runCatching { return json.decodeFromJsonElement<T>(nested) }
                }
            }
            return runCatching { json.decodeFromJsonElement<T>(element) }.getOrNull()
        }
        return null
    }

    private suspend inline fun <T> call(crossinline block: suspend () -> T): ApiResult<T> = try {
        ApiResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        HttpErrorParser.parse(e, json)
    }

    private data class CacheEntry<T>(val data: T, val storedAtMs: Long)

    @Volatile private var productsCache: CacheEntry<List<ProductDto>>? = null
    @Volatile private var categoriesCache: CacheEntry<List<CategoryDto>>? = null
    @Volatile private var mapsCache: CacheEntry<List<SampleMapDto>>? = null
    @Volatile private var blogsCache: CacheEntry<List<BlogDto>>? = null

    private val catalogCacheTtlMs = 5 * 60_000L

    private fun <T> CacheEntry<T>?.freshOrNull(): T? =
        this?.takeIf { System.currentTimeMillis() - it.storedAtMs < catalogCacheTtlMs }?.data

    fun peekCachedMaps(): List<SampleMapDto>? = mapsCache?.data
    fun peekCachedProducts(): List<ProductDto>? = productsCache?.data
    fun peekCachedCategories(): List<CategoryDto>? = categoriesCache?.data
    fun peekCachedBlogs(): List<BlogDto>? = blogsCache?.data

    fun clearMemoryCaches() {
        productsCache = null
        categoriesCache = null
        mapsCache = null
        blogsCache = null
    }

    // ---- Catalog ----
    suspend fun getProducts(forceRefresh: Boolean = false): ApiResult<List<ProductDto>> {
        if (!forceRefresh) productsCache.freshOrNull()?.let { return ApiResult.Success(it) }
        return call {
            unwrapList<ProductDto>(api.getProductsRaw(), "products", "data", "items").also {
                productsCache = CacheEntry(it, System.currentTimeMillis())
            }
        }
    }

    suspend fun getCategories(forceRefresh: Boolean = false): ApiResult<List<CategoryDto>> {
        if (!forceRefresh) categoriesCache.freshOrNull()?.let { return ApiResult.Success(it) }
        return call {
            unwrapList<CategoryDto>(api.getCategoriesRaw(), "categories", "data", "items").also {
                categoriesCache = CacheEntry(it, System.currentTimeMillis())
            }
        }
    }

    suspend fun getLikedProductIds(): ApiResult<Set<String>> = call {
        unwrapList<LikedProductDto>(api.getMyLikedProducts(), "data", "items", "products")
            .filter { it.liked }
            .map { it.productId }
            .filter { it.isNotBlank() }
            .toSet()
    }

    suspend fun toggleLikeProduct(productId: String, currentlyLiked: Boolean): ApiResult<Boolean> = call {
        if (currentlyLiked) {
            api.unlikeProduct(productId)
            false
        } else {
            api.likeProduct(mapOf("productId" to productId))
            true
        }
    }

    // ---- Cart ----
    suspend fun getCart(): ApiResult<CartDto> = call { api.getCart() }

    suspend fun addToCart(
        productId: String,
        variantIndex: Int? = null,
        variantName: String? = null,
        quantity: Int = 1
    ): ApiResult<CartDto> = call {
        api.addCartItem(AddCartItemRequest(productId, variantIndex, variantName, quantity, true))
    }

    suspend fun updateCartItem(itemId: String, quantity: Int? = null, selected: Boolean? = null): ApiResult<CartDto> = call {
        api.updateCartItem(itemId, UpdateCartItemRequest(quantity, selected))
    }

    suspend fun removeCartItem(itemId: String): ApiResult<CartDto> = call { api.removeCartItem(itemId) }

    suspend fun clearCart(): ApiResult<Unit> = call { api.clearCart(); Unit }

    // ---- Vouchers ----
    suspend fun getAvailableVouchers(): ApiResult<AvailableVouchersResponse> = call { api.getAvailableVouchers() }
    suspend fun getMyVouchers(): ApiResult<List<UserVoucherDto>> = call { api.getMyVouchers() }
    suspend fun getAvailableVouchersToUse(): ApiResult<List<UserVoucherDto>> = call { api.getAvailableVouchersToUse() }
    suspend fun claimVoucher(voucherId: String): ApiResult<String> = call { api.claimVoucher(ClaimVoucherRequest(voucherId)).message.ifBlank { "Đã lưu voucher!" } }
    suspend fun claimAllVouchers(): ApiResult<String> = call { api.claimAllVouchers().message.ifBlank { "Đã nhận tất cả voucher!" } }
    suspend fun claimBirthdayVoucher(): ApiResult<String> = call { api.claimBirthdayVoucher().message.ifBlank { "Đã nhận voucher sinh nhật!" } }
    suspend fun checkVoucher(code: String): ApiResult<VoucherCheckResponse> = call { api.checkVoucher(code.trim().uppercase()) }

    // ---- Orders & SePay VietQR ----
    suspend fun getOrderMetadata(): ApiResult<OrderMetadataDto> = call { api.getOrderMetadata() }
    suspend fun createOrder(request: CreateOrderRequest): ApiResult<OrderDto> = call { api.createOrder(request) }
    suspend fun getMyOrders(): ApiResult<List<OrderDto>> = call {
        unwrapList(api.getMyOrders(), "orders", "data", "items")
    }
    suspend fun getMyOrderDetail(slug: String): ApiResult<OrderDto> = call { api.getMyOrderDetail(slug) }
    suspend fun updateOrderAddress(slug: String, address: OrderAddressDto): ApiResult<OrderDto> = call {
        api.updateOrderAddress(slug, address)
    }
    suspend fun cancelPendingOrder(slug: String, reasonId: String?, note: String?): ApiResult<Unit> = call {
        api.cancelPendingOrder(slug, CancelOrderRequest(reasonId, note)); Unit
    }
    suspend fun requestCancelOrder(orderId: String, reasonId: String?, note: String?): ApiResult<Unit> = call {
        api.requestCancelOrder(orderId, CancelOrderRequest(reasonId, note)); Unit
    }
    suspend fun requestReturnOrder(orderId: String, request: ReturnOrderRequest): ApiResult<Unit> = call {
        api.requestReturnOrder(orderId, request); Unit
    }
    suspend fun createOrderPayment(orderId: String): ApiResult<OrderPaymentInfoDto> = call {
        val el = api.createOrderPayment(orderId)
        val raw = unwrapObject<OrderPaymentInfoDto>(el, "payment", "data")
            ?: throw IllegalStateException("Không thể đọc thông tin VietQR.")
        raw.withParsedQrFallback()
    }
    suspend fun getOrderPaymentStatus(orderId: String): ApiResult<OrderPaymentInfoDto> = call {
        val el = api.getOrderPaymentStatus(orderId)
        val raw = unwrapObject<OrderPaymentInfoDto>(el, "payment", "data")
            ?: throw IllegalStateException("Không thể kiểm tra trạng thái thanh toán.")
        raw.withParsedQrFallback()
    }

    private fun OrderPaymentInfoDto.withParsedQrFallback(): OrderPaymentInfoDto {
        if (qrCodeUrl.isBlank()) return this
        val uri = runCatching { qrCodeUrl.toUri() }.getOrNull() ?: return this
        val pathPart = uri.lastPathSegment?.removeSuffix(".png")?.split("-") ?: emptyList()
        val parsedBank = bankCode.ifBlank { pathPart.getOrNull(0).orEmpty() }
        val parsedAccount = accountNumber.ifBlank { pathPart.getOrNull(1).orEmpty() }
        val parsedName = accountName.ifBlank { uri.getQueryParameter("accountName").orEmpty() }
        return copy(
            bankCode = parsedBank,
            bankName = bankName.ifBlank { parsedBank },
            accountNumber = parsedAccount,
            accountName = parsedName
        )
    }

    // ---- Reviews ----
    suspend fun getProductReviews(productId: String): ApiResult<List<ReviewDto>> = call {
        unwrapList(api.getProductReviews(productId), "reviews", "data", "items")
    }
    suspend fun getMyReviews(): ApiResult<List<ReviewDto>> = call {
        unwrapList(api.getMyReviews(), "reviews", "data", "items")
    }
    suspend fun getEligibleReviewOrders(): ApiResult<List<EligibleReviewOrderDto>> = call {
        val orders: List<OrderDto> = unwrapList(api.getEligibleReviewOrders(), "orders", "items", "data")
        orders.flatMap { order ->
            order.items.map { item ->
                EligibleReviewOrderDto(
                    orderId = order.id,
                    productId = item.productId,
                    productName = item.name.ifBlank { item.productId },
                    productImage = item.image,
                    variantName = item.variantName
                )
            }
        }
    }
    suspend fun createReview(request: CreateReviewRequest): ApiResult<Unit> = call {
        api.createReview(request); Unit
    }

    // ---- Maps ----
    suspend fun getSampleMaps(forceRefresh: Boolean = false): ApiResult<List<SampleMapDto>> {
        if (!forceRefresh) mapsCache.freshOrNull()?.let { return ApiResult.Success(it) }
        return call {
            unwrapList<SampleMapDto>(api.getMapsRaw(), "maps", "gallery", "data", "items").also {
                mapsCache = CacheEntry(it, System.currentTimeMillis())
            }
        }
    }
    suspend fun getMySavedMaps(): ApiResult<List<SavedMapDto>> = call {
        unwrapList(api.getMySavedMaps(), "savedMaps", "maps", "data", "items")
    }
    suspend fun saveMap(mapId: String): ApiResult<Unit> = call { api.saveMap(SaveMapRequest(mapId)); Unit }
    suspend fun renameSavedMap(mapId: String, title: String): ApiResult<Unit> = call {
        api.renameSavedMap(mapId, RenameMapRequest(title.trim())); Unit
    }
    suspend fun removeSavedMap(mapId: String): ApiResult<Unit> = call { api.removeSavedMap(mapId); Unit }

    // ---- Custom Orders ----
    suspend fun createCustomOrder(request: CreateCustomOrderRequest): ApiResult<Unit> = call {
        api.createCustomOrder(request); Unit
    }
    suspend fun getMyCustomOrders(): ApiResult<List<CustomOrderDto>> = call {
        unwrapList(api.getMyCustomOrders(), "customOrders", "orders", "data", "items")
    }
    suspend fun getMyCustomOrderDetail(id: String): ApiResult<CustomOrderDto> = call {
        api.getMyCustomOrderDetail(id)
    }
    suspend fun respondCustomOrderQuote(id: String, request: QuoteResponseRequest): ApiResult<Unit> = call {
        api.respondCustomOrderQuote(id, request); Unit
    }

    // ---- Blogs & Comments ----
    suspend fun getBlogs(forceRefresh: Boolean = false): ApiResult<List<BlogDto>> {
        if (!forceRefresh) blogsCache.freshOrNull()?.let { return ApiResult.Success(it) }
        return call {
            unwrapList<BlogDto>(api.getBlogsRaw(), "blogs", "data", "items").also {
                blogsCache = CacheEntry(it, System.currentTimeMillis())
            }
        }
    }
    suspend fun getBlogDetail(slug: String): ApiResult<BlogDto> = call { api.getBlogDetail(slug) }
    suspend fun createBlog(request: CreateBlogRequest): ApiResult<Unit> = call {
        api.createBlog(request)
        blogsCache = null
    }
    suspend fun deleteBlog(id: String): ApiResult<String> = call {
        api.deleteBlog(id).message.also { blogsCache = null }
    }
    suspend fun getMyLikedBlogIds(): ApiResult<Set<Int>> = call {
        unwrapList<LikedBlogDto>(api.getMyLikedBlogs(), "data", "items", "blogs").map { it.blogId }.toSet()
    }
    suspend fun toggleLikeBlog(blogId: Int, currentlyLiked: Boolean): ApiResult<Boolean> = call {
        if (currentlyLiked) {
            api.unlikeBlog(blogId.toString())
            false
        } else {
            api.likeBlog(LikeBlogRequest(blogId.toString()))
            true
        }
    }
    suspend fun getComments(blogId: Int): ApiResult<List<CommentDto>> = call {
        unwrapList(api.getCommentsRaw(blogId), "comments", "data", "items")
    }
    suspend fun createComment(blogId: Int, content: String): ApiResult<Unit> = call {
        api.createComment(CreateCommentRequest(blogId, content.trim())); Unit
    }
    suspend fun replyComment(commentId: Int, content: String, replyToAuthor: String?): ApiResult<Unit> = call {
        api.replyComment(commentId, CreateReplyRequest(content.trim(), replyToAuthor)); Unit
    }
    suspend fun reactComment(commentId: Int, emoji: String, replyId: String? = null): ApiResult<Unit> = call {
        api.reactComment(commentId, ReactCommentRequest(emoji, replyId)); Unit
    }

    // ---- Notifications ----
    suspend fun getMyNotifications(): ApiResult<List<NotificationDto>> = call {
        unwrapList(api.getMyNotifications(), "notifications", "data", "items")
    }
    suspend fun markNotificationRead(id: String): ApiResult<Unit> = call { api.markNotificationRead(id); Unit }
    suspend fun markAllNotificationsRead(): ApiResult<Unit> = call { api.markAllNotificationsRead(); Unit }

    // ---- Profile & Upload ----
    suspend fun getMe(): ApiResult<AuthUserDto> = call { api.getMe() }

    suspend fun updateProfile(request: UpdateProfileRequest): ApiResult<AuthUserDto> = call {
        val updated = api.updateMe(request)
        sessionStore.updateUser(
            SessionUser(
                id = (updated.id ?: updated.mongoId).orEmpty(),
                name = updated.name,
                email = updated.email,
                role = updated.role,
                phone = updated.phone?.takeIf { it.isNotBlank() },
                avatar = updated.avatar?.takeIf { it.isNotBlank() }
            )
        )
        updated
    }

    suspend fun uploadImageUri(context: Context, uri: Uri, maxEdge: Int = 1600): ApiResult<String> = call {
        val (mime, bytes) = withContext(Dispatchers.IO) {
            val bitmap = UriiImageDecoder.decodeSoftwareBitmap(context, uri, maxEdge = maxEdge)
            try {
                val out = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
                "image/jpeg" to out.toByteArray()
            } finally {
                bitmap.recycle()
            }
        }
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val res = api.uploadImageBase64(Base64UploadRequest("data:$mime;base64,$b64"))
        res.resolved.ifBlank { throw IllegalStateException("Không nhận được URL ảnh sau khi tải lên.") }
    }

    // ---- Chat & AI Support ----
    suspend fun getChatFaqs(): ApiResult<List<ChatFaqDto>> = call {
        unwrapList(api.getChatFaqs(), "faqs", "data", "items")
    }
    suspend fun askAi(message: String): ApiResult<String> = call {
        api.askAi(ChatAiRequest(message = message.trim())).text.ifBlank {
            "Xin lỗi, trợ lý AI chưa phản hồi được lúc này."
        }
    }
    suspend fun askAiRich(
        message: String,
        history: List<ChatHistoryTurnDto> = emptyList()
    ): ApiResult<ChatAiResponse> = call {
        val res = api.askAi(ChatAiRequest(message = message.trim(), history = history))
        if (res.text.isBlank()) {
            res.copy(reply = "Xin lỗi, trợ lý AI chưa phản hồi được lúc này.")
        } else {
            res
        }
    }
    suspend fun createOrGetChatSession(sessionId: String? = null): ApiResult<ChatSessionDto> = call {
        api.createChatSession(CreateChatSessionRequest(sessionId))
    }
    suspend fun getChatSession(sessionId: String): ApiResult<ChatSessionDto> = call {
        api.getChatSession(sessionId)
    }
    suspend fun sendChatMessage(sessionId: String, text: String): ApiResult<Unit> = call {
        api.addChatMessage(sessionId, AddChatMessageRequest(text = text.trim())); Unit
    }
    suspend fun requestChatAgent(sessionId: String): ApiResult<Unit> = call {
        api.requestChatAgent(sessionId); Unit
    }
    suspend fun cancelChatAgent(sessionId: String): ApiResult<Unit> = call {
        api.cancelChatAgent(sessionId); Unit
    }
    suspend fun clearChatMessages(sessionId: String): ApiResult<Unit> = call {
        api.clearChatMessages(sessionId); Unit
    }

    // ---- Rewards, Addresses, Review Likes & Blog Likers ----
    suspend fun getMyRewards(): ApiResult<RewardsResponse> = call { api.getMyRewards() }
    suspend fun dailyCheckIn(): ApiResult<RewardsResponse> = call { api.dailyCheckIn() }
    suspend fun awardGameReward(amount: Int, game: String): ApiResult<RewardsResponse> = call {
        api.awardGameReward(GameRewardRequest(amount, game))
    }
    suspend fun getMyAddresses(): ApiResult<SavedAddressesResponse> = call { api.getMyAddresses() }
    suspend fun upsertMyAddress(addr: ServerSavedAddressDto): ApiResult<SavedAddressesResponse> = call {
        api.upsertMyAddress(addr)
    }
    suspend fun deleteMyAddress(addressId: String): ApiResult<SavedAddressesResponse> = call {
        api.deleteMyAddress(addressId)
    }
    suspend fun toggleReviewLike(reviewId: String): ApiResult<ReviewLikeResponse> = call {
        api.toggleReviewLike(reviewId)
    }
    suspend fun getBlogLikers(blogId: Int): ApiResult<BlogLikersResponse> = call {
        api.getBlogLikers(blogId)
    }

    // ---- Provinces ----
    suspend fun getProvinces(): ApiResult<List<ProvinceDto>> = call { provinceApi.getProvinces() }
    suspend fun getProvinceDetail(code: Int): ApiResult<ProvinceDto> = call { provinceApi.getProvinceDetail(code) }
}
