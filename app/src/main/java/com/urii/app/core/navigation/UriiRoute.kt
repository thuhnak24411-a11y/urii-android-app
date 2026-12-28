package com.urii.app.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.ui.graphics.vector.ImageVector
import com.urii.app.R
import kotlinx.serialization.Serializable

sealed interface UriiRoute {
    // Onboarding & Auth
    @Serializable data object Splash : UriiRoute
    @Serializable data object Welcome : UriiRoute
    @Serializable data class Login(val prefillEmail: String? = null, val noticeMessage: String? = null) : UriiRoute
    @Serializable data object Register : UriiRoute
    @Serializable data class VerifyOtp(val email: String) : UriiRoute
    @Serializable data object ForgotPassword : UriiRoute

    // Bottom nav roots
    @Serializable data object Home : UriiRoute
    @Serializable data class Products(val categoryId: String? = null, val favoritesOnly: Boolean = false) : UriiRoute
    @Serializable data class Maps(val savedOnly: Boolean = false) : UriiRoute
    @Serializable data object Orders : UriiRoute
    @Serializable data object Account : UriiRoute

    // Detail & Commerce
    @Serializable data class ProductDetail(val productId: String) : UriiRoute
    @Serializable data object Cart : UriiRoute
    @Serializable data object Checkout : UriiRoute
    @Serializable data class VietQr(val orderId: String) : UriiRoute
    @Serializable data class OrderDetail(val slug: String) : UriiRoute

    // Maps & Custom Order
    @Serializable data class MapDetail(val mapId: String) : UriiRoute
    @Serializable data object CreateMap : UriiRoute
    @Serializable data object CustomOrderForm : UriiRoute
    @Serializable data object CustomOrderHistory : UriiRoute
    @Serializable data class CustomOrderDetail(val id: String) : UriiRoute

    // Blog
    @Serializable data class BlogList(val mode: String = "all") : UriiRoute
    @Serializable data class BlogDetail(val slug: String) : UriiRoute
    @Serializable data object BlogCreate : UriiRoute

    // Account & Support & Pixel Studio
    @Serializable data object ProfileEdit : UriiRoute
    @Serializable data object AddressBook : UriiRoute
    @Serializable data object Vouchers : UriiRoute
    @Serializable data object MyReviews : UriiRoute
    @Serializable data object Notifications : UriiRoute
    @Serializable data object About : UriiRoute
    @Serializable data object SupportChat : UriiRoute
    @Serializable data object PixelStudio : UriiRoute
}

enum class BottomNavTab(
    val route: UriiRoute,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val requiresAuth: Boolean = false
) {
    HOME(UriiRoute.Home, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    PRODUCTS(UriiRoute.Products(), R.string.nav_products, Icons.Filled.Storefront, Icons.Outlined.Storefront),
    MAPS(UriiRoute.Maps(), R.string.nav_maps, Icons.Filled.GridView, Icons.Outlined.GridView),
    ORDERS(
        UriiRoute.Orders,
        R.string.nav_orders,
        Icons.AutoMirrored.Filled.ReceiptLong,
        Icons.AutoMirrored.Outlined.ReceiptLong,
        requiresAuth = true
    ),
    ACCOUNT(
        UriiRoute.Account,
        R.string.nav_account,
        Icons.Filled.Person,
        Icons.Outlined.Person,
        requiresAuth = true
    )
}
