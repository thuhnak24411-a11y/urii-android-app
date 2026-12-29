package com.urii.app.data

import com.urii.app.data.remote.dto.AuthUserDto
import com.urii.app.data.remote.dto.MessageResponse
import kotlinx.serialization.json.JsonElement
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface UriiApi {
    // Catalog
    @GET("api/products")
    suspend fun getProductsRaw(): JsonElement

    @GET("api/categories")
    suspend fun getCategoriesRaw(): JsonElement

    // Favorites
    @GET("api/liked-products/mine")
    suspend fun getMyLikedProducts(): JsonElement

    @POST("api/liked-products/mine")
    suspend fun likeProduct(@Body body: Map<String, String>): JsonElement

    @DELETE("api/liked-products/mine/{productId}")
    suspend fun unlikeProduct(@Path("productId") productId: String): JsonElement

    // Cart
    @GET("api/cart")
    suspend fun getCart(): CartDto

    @POST("api/cart/items")
    suspend fun addCartItem(@Body request: AddCartItemRequest): CartDto

    @PATCH("api/cart/items/{itemId}")
    suspend fun updateCartItem(
        @Path("itemId") itemId: String,
        @Body request: UpdateCartItemRequest
    ): CartDto

    @DELETE("api/cart/items/{itemId}")
    suspend fun removeCartItem(@Path("itemId") itemId: String): CartDto

    @DELETE("api/cart")
    suspend fun clearCart(): JsonElement

    // Vouchers
    @GET("api/user-vouchers/available")
    suspend fun getAvailableVouchers(): AvailableVouchersResponse

    @GET("api/user-vouchers/mine")
    suspend fun getMyVouchers(): List<UserVoucherDto>

    @GET("api/user-vouchers/available-to-use")
    suspend fun getAvailableVouchersToUse(): List<UserVoucherDto>

    @POST("api/user-vouchers/claim")
    suspend fun claimVoucher(@Body request: ClaimVoucherRequest): MessageResponse

    @POST("api/user-vouchers/claim-all")
    suspend fun claimAllVouchers(): MessageResponse

    @POST("api/user-vouchers/claim-birthday")
    suspend fun claimBirthdayVoucher(): MessageResponse

    @GET("api/vouchers/check/{code}")
    suspend fun checkVoucher(@Path("code") code: String): VoucherCheckResponse

    // Orders & Payment
    @GET("api/orders/metadata")
    suspend fun getOrderMetadata(): OrderMetadataDto

    @POST("api/orders")
    suspend fun createOrder(@Body request: CreateOrderRequest): OrderDto

    @GET("api/orders/mine")
    suspend fun getMyOrders(): JsonElement

    @GET("api/orders/mine/{slug}")
    suspend fun getMyOrderDetail(@Path("slug") slug: String): OrderDto

    @PATCH("api/orders/mine/{slug}/address")
    suspend fun updateOrderAddress(
        @Path("slug") slug: String,
        @Body address: OrderAddressDto
    ): OrderDto

    @POST("api/orders/mine/{slug}/cancel")
    suspend fun cancelPendingOrder(
        @Path("slug") slug: String,
        @Body request: CancelOrderRequest
    ): JsonElement

    @POST("api/orders/{id}/cancel-request")
    suspend fun requestCancelOrder(
        @Path("id") id: String,
        @Body request: CancelOrderRequest
    ): JsonElement

    @POST("api/orders/{id}/return-request")
    suspend fun requestReturnOrder(
        @Path("id") id: String,
        @Body request: ReturnOrderRequest
    ): JsonElement

    @POST("api/orders/{id}/payment")
    suspend fun createOrderPayment(@Path("id") orderId: String): JsonElement

    @GET("api/orders/{id}/payment")
    suspend fun getOrderPaymentStatus(@Path("id") orderId: String): JsonElement

    // Reviews
    @GET("api/reviews/product/{productId}")
    suspend fun getProductReviews(@Path("productId") productId: String): JsonElement

    @GET("api/reviews/mine")
    suspend fun getMyReviews(): JsonElement

    @GET("api/reviews/eligible-orders")
    suspend fun getEligibleReviewOrders(): JsonElement

    @POST("api/reviews")
    suspend fun createReview(@Body request: CreateReviewRequest): JsonElement

    // Maps
    @GET("api/maps")
    suspend fun getMapsRaw(): JsonElement

    @GET("api/saved-maps/mine")
    suspend fun getMySavedMaps(): JsonElement

    @POST("api/saved-maps/mine")
    suspend fun saveMap(@Body request: SaveMapRequest): JsonElement

    @PATCH("api/saved-maps/mine/{mapId}")
    suspend fun renameSavedMap(
        @Path("mapId") mapId: String,
        @Body request: RenameMapRequest
    ): JsonElement

    @DELETE("api/saved-maps/mine/{mapId}")
    suspend fun removeSavedMap(@Path("mapId") mapId: String): JsonElement

    // Custom Orders
    @POST("api/custom-orders")
    suspend fun createCustomOrder(@Body request: CreateCustomOrderRequest): JsonElement

    @GET("api/custom-orders/mine")
    suspend fun getMyCustomOrders(): JsonElement

    @GET("api/custom-orders/mine/{id}")
    suspend fun getMyCustomOrderDetail(@Path("id") id: String): CustomOrderDto

    @POST("api/custom-orders/mine/{id}/quote-response")
    suspend fun respondCustomOrderQuote(
        @Path("id") id: String,
        @Body request: QuoteResponseRequest
    ): JsonElement

    // Blogs & Comments
    @GET("api/blogs")
    suspend fun getBlogsRaw(): JsonElement

    @GET("api/blogs/{slug}")
    suspend fun getBlogDetail(@Path("slug") slug: String): BlogDto

    @POST("api/blogs")
    suspend fun createBlog(@Body request: CreateBlogRequest): JsonElement

    @DELETE("api/blogs/{id}")
    suspend fun deleteBlog(@Path("id") id: String): MessageResponse

    @GET("api/liked-blogs/mine")
    suspend fun getMyLikedBlogs(): JsonElement

    @POST("api/liked-blogs/mine")
    suspend fun likeBlog(@Body request: LikeBlogRequest): JsonElement

    @DELETE("api/liked-blogs/mine/{blogId}")
    suspend fun unlikeBlog(@Path("blogId") blogId: String): JsonElement

    @GET("api/comments")
    suspend fun getCommentsRaw(@Query("blogId") blogId: Int): JsonElement

    @POST("api/comments")
    suspend fun createComment(@Body request: CreateCommentRequest): JsonElement

    @POST("api/comments/{id}/replies")
    suspend fun replyComment(
        @Path("id") commentId: Int,
        @Body request: CreateReplyRequest
    ): JsonElement

    @POST("api/comments/{id}/reactions")
    suspend fun reactComment(
        @Path("id") commentId: Int,
        @Body request: ReactCommentRequest
    ): JsonElement

    // Notifications
    @GET("api/notifications/mine")
    suspend fun getMyNotifications(): JsonElement

    @PATCH("api/notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: String): JsonElement

    @PATCH("api/notifications/read-all")
    suspend fun markAllNotificationsRead(): JsonElement

    // Profile & Upload
    @GET("api/auth/me")
    suspend fun getMe(): AuthUserDto

    @PATCH("api/auth/me")
    suspend fun updateMe(@Body request: UpdateProfileRequest): AuthUserDto

    @POST("api/upload")
    suspend fun uploadImageBase64(@Body request: Base64UploadRequest): ImageUploadResponse

    @Multipart
    @POST("api/upload")
    suspend fun uploadImageMultipart(@Part file: MultipartBody.Part): ImageUploadResponse

    // Chat & Support
    @GET("api/chat/faqs")
    suspend fun getChatFaqs(): JsonElement

    @POST("api/chat/ai")
    suspend fun askAi(@Body request: ChatAiRequest): ChatAiResponse

    @POST("api/chat/sessions")
    suspend fun createChatSession(@Body request: CreateChatSessionRequest): ChatSessionDto

    @GET("api/chat/sessions/{id}")
    suspend fun getChatSession(@Path("id") sessionId: String): ChatSessionDto

    @POST("api/chat/sessions/{id}/messages")
    suspend fun addChatMessage(
        @Path("id") sessionId: String,
        @Body request: AddChatMessageRequest
    ): JsonElement

    @POST("api/chat/sessions/{id}/request-agent")
    suspend fun requestChatAgent(@Path("id") sessionId: String): JsonElement

    @POST("api/chat/sessions/{id}/cancel-agent")
    suspend fun cancelChatAgent(@Path("id") sessionId: String): JsonElement

    @DELETE("api/chat/sessions/{id}/messages")
    suspend fun clearChatMessages(@Path("id") sessionId: String): JsonElement

    // Rewards & Xu Urii
    @GET("api/rewards/me")
    suspend fun getMyRewards(): RewardsResponse

    @POST("api/rewards/check-in")
    suspend fun dailyCheckIn(): RewardsResponse

    @POST("api/rewards/game-reward")
    suspend fun awardGameReward(@Body request: GameRewardRequest): RewardsResponse

    // Multi-Address Book
    @GET("api/auth/me/addresses")
    suspend fun getMyAddresses(): SavedAddressesResponse

    @POST("api/auth/me/addresses")
    suspend fun upsertMyAddress(@Body request: ServerSavedAddressDto): SavedAddressesResponse

    @DELETE("api/auth/me/addresses/{addressId}")
    suspend fun deleteMyAddress(@Path("addressId") addressId: String): SavedAddressesResponse

    // Review Likes & Blog Likers
    @POST("api/reviews/{id}/like")
    suspend fun toggleReviewLike(@Path("id") reviewId: String): ReviewLikeResponse

    @GET("api/blogs/{id}/likers")
    suspend fun getBlogLikers(@Path("id") blogId: Int): BlogLikersResponse
}

interface ProvinceApi {
    @GET("https://provinces.open-api.vn/api/v2/p/")
    suspend fun getProvinces(): List<ProvinceDto>

    @GET("https://provinces.open-api.vn/api/v2/p/{code}?depth=2")
    suspend fun getProvinceDetail(@Path("code") code: Int): ProvinceDto
}
