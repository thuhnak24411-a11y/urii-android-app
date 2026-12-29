package com.urii.app.core.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Lightweight reactive runtime i18n helper supporting instant Vietnamese / English switching
 * across the entire app without recreating the Activity or losing navigation state.
 */
object UriiStrings {
    var language by mutableStateOf("vi")
    val isEnglish: Boolean get() = language == "en"

    fun t(vi: String, en: String): String = if (isEnglish) en else vi

    private val dictionary: Map<String, String> = mapOf(
        // Navigation & Top Bars
        "Trang chủ" to "Home",
        "Sản phẩm" to "Shop",
        "Sản phẩm yêu thích" to "Wishlist",
        "Sáng tạo" to "Create",
        "Cộng đồng" to "Community",
        "Tài khoản" to "Account",
        "Cài đặt" to "Settings",
        "Giỏ hàng" to "Cart",
        "Thanh toán" to "Checkout",
        "Thanh toán VietQR" to "VietQR Payment",
        "Đơn hàng của tôi" to "My Orders",
        "Chi tiết đơn hàng" to "Order Details",
        "Hồ sơ cá nhân" to "Profile",
        "Sổ địa chỉ" to "Address Book",
        "Voucher của tôi" to "My Vouchers",
        "Đánh giá của tôi" to "My Reviews",
        "Thông báo" to "Notifications",
        "Giới thiệu về Urii" to "About Urii",
        "Chính sách & Điều khoản" to "Policies & Terms",
        "Thư viện map mẫu" to "Sample Maps",
        "Chi tiết map mẫu" to "Map Details",
        "Map đã lưu" to "Saved Maps",
        "Tạo map từ ảnh" to "Image to Bead Map",
        "Đặt làm theo yêu cầu" to "Custom Order",
        "Lịch sử đặt theo yêu cầu" to "Custom Order History",
        "Chi tiết đặt theo yêu cầu" to "Custom Order Details",
        "Viết bài mới" to "New Post",
        "Chi tiết bài viết" to "Post Details",
        "Cộng đồng Blog" to "Blog Community",
        "Blog của tôi" to "My Blogs",
        "Bài viết đã lưu" to "Saved Posts",
        "Lật Thẻ Tìm Cặp" to "Memory Match",
        "Hứng Hạt Nhựa" to "Bead Catcher",
        "Trung tâm hỗ trợ & Chat AI" to "Support & AI Chat",
        "Chi tiết sản phẩm" to "Product Details",
        // Common Actions & Badges
        "Thử lại" to "Retry",
        "Quay lại" to "Back",
        "Đóng" to "Close",
        "Hủy" to "Cancel",
        "Lưu" to "Save",
        "Xong" to "Done",
        "Áp dụng" to "Apply",
        "Đặt lại" to "Reset",
        "Xóa" to "Delete",
        "Sẵn hàng" to "In Stock",
        "Hết hàng" to "Out of Stock",
        "Tạm hết hàng" to "Sold Out",
        "Có sẵn" to "Available",
        "Sẵn sàng" to "Ready",
        "Đã dùng" to "Used",
        "Mới" to "New",
        "Hot" to "Hot",
        "Yêu thích" to "Liked",
        "Mặc định" to "Default",
        "Đánh giá" to "Review",
        "Đang tải..." to "Loading...",
        "Đang tải trang chủ..." to "Loading home...",
        "Ôi, có chút trục trặc!" to "Oops, something went wrong!",
        "Xem tất cả" to "See all",
        "Tất cả" to "All",
        "Dễ" to "Easy",
        "Trung bình" to "Medium",
        "Khó" to "Hard",
        "Xóa lọc" to "Clear filters",
        "Xóa lịch sử" to "Clear history",
        "Tìm kiếm gần đây" to "Recent searches",
        "Chưa có thông báo nào." to "No notifications yet.",
        "Bạn chưa lưu voucher nào." to "You haven't claimed any vouchers yet.",
        "Bạn chưa có đánh giá nào." to "You haven't written any reviews yet.",
        "Bạn chưa có sản phẩm yêu thích nào." to "Your wishlist is empty.",
        "Không tìm thấy sản phẩm phù hợp." to "No matching products found.",
        "Bạn chưa có yêu cầu đặt làm riêng nào." to "You have no custom orders yet.",
        // Order Statuses
        "Chờ xác nhận" to "Pending",
        "Chờ lấy hàng" to "Preparing",
        "Đang giao" to "Shipping",
        "Hoàn thành" to "Completed",
        "Đã hủy" to "Cancelled",
        "pending" to "Pending",
        "quoted" to "Quoted",
        "accepted" to "Accepted",
        "rejected" to "Rejected",
        "completed" to "Completed",
        "Map mẫu nổi bật" to "Featured Maps",
        "Map mẫu gợi ý" to "Suggested Maps",
        "Bài viết mới nhất" to "Latest Posts",
        "Cộng đồng sáng tạo" to "Creative Community",
        "Đang giảm giá" to "On Sale",
        "Phổ biến" to "Popular",
    )

    fun auto(text: String): String {
        if (!isEnglish) return text
        dictionary[text]?.let { return it }
        return text
            .replace("Xu Urii", "Urii Coins")
            .replace("Đơn hàng của tôi", "My Orders")
            .replace("Voucher của tôi", "My Vouchers")
            .replace("Tìm sản phẩm...", "Search products...")
            .replace("Tìm hạt ủi, kit DIY, map mẫu...", "Search beads, DIY kits, maps...")
    }
}
