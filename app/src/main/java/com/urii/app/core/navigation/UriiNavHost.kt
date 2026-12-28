package com.urii.app.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.urii.app.core.designsystem.NunitoRoundedFontFamily
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.feature.account.AboutPoliciesScreen
import com.urii.app.feature.account.AccountHubScreen
import com.urii.app.feature.account.AddressBookScreen
import com.urii.app.feature.account.MyReviewsScreen
import com.urii.app.feature.account.NotificationsScreen
import com.urii.app.feature.account.ProfileEditScreen
import com.urii.app.feature.account.VouchersScreen
import com.urii.app.feature.auth.ForgotPasswordScreen
import com.urii.app.feature.auth.GuestAuthBottomSheet
import com.urii.app.feature.auth.LoginScreen
import com.urii.app.feature.auth.OtpScreen
import com.urii.app.feature.auth.RegisterScreen
import com.urii.app.feature.auth.WelcomeScreen
import com.urii.app.feature.blog.BlogCreateScreen
import com.urii.app.feature.blog.BlogDetailScreen
import com.urii.app.feature.blog.BlogListScreen
import com.urii.app.feature.catalog.ProductDetailScreen
import com.urii.app.feature.catalog.ProductListScreen
import com.urii.app.feature.commerce.CartScreen
import com.urii.app.feature.commerce.CheckoutScreen
import com.urii.app.feature.commerce.OrderDetailScreen
import com.urii.app.feature.commerce.OrdersScreen
import com.urii.app.feature.commerce.VietQrPaymentScreen
import com.urii.app.feature.customorder.CustomOrderDetailScreen
import com.urii.app.feature.customorder.CustomOrderFormScreen
import com.urii.app.feature.customorder.CustomOrderHistoryScreen
import com.urii.app.feature.home.HomeScreen
import com.urii.app.feature.maps.CreateMapScreen
import com.urii.app.feature.maps.MapDetailScreen
import com.urii.app.feature.maps.SampleMapsScreen
import com.urii.app.feature.pixelstudio.PixelStudioScreen
import com.urii.app.feature.splash.SplashScreen
import com.urii.app.feature.support.SupportChatScreen
import kotlinx.coroutines.launch

@Composable
fun UriiNavHost(
    sessionViewModel: SessionViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentUser by sessionViewModel.currentUser.collectAsStateWithLifecycle()
    val rejectedCode by sessionViewModel.sessionRejectedCode.collectAsStateWithLifecycle()
    var showGuestAuthSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val showMessage: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }
    val requireAuth: () -> Unit = { showGuestAuthSheet = true }

    val showBottomBar = BottomNavTab.entries.any { tab ->
        currentDestination?.hasRoute(tab.route::class) == true
    }

    LaunchedEffect(rejectedCode) {
        if (rejectedCode == "ACCOUNT_LOCKED" || rejectedCode == "SESSION_REVOKED") {
            if (currentDestination?.hasRoute<UriiRoute.Login>() != true) {
                navController.navigate(UriiRoute.Login()) { launchSingleTop = true }
            }
        }
    }

    if (showGuestAuthSheet) {
        GuestAuthBottomSheet(
            onDismiss = { showGuestAuthSheet = false },
            onLoginClick = {
                showGuestAuthSheet = false
                navController.navigate(UriiRoute.Login()) { launchSingleTop = true }
            },
            onRegisterClick = {
                showGuestAuthSheet = false
                navController.navigate(UriiRoute.Register) { launchSingleTop = true }
            }
        )
    }

    Scaffold(
        containerColor = UriiColors.Surface,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                Surface(
                    color = UriiColors.SurfaceCard,
                    tonalElevation = 0.dp,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.navigationBarsPadding()) {
                        HorizontalDivider(thickness = 1.dp, color = UriiColors.OutlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BottomNavTab.entries.forEach { tab ->
                                val selected = currentDestination?.hasRoute(tab.route::class) == true
                                val label = stringResource(tab.labelRes)
                                val interactionSource = remember { MutableInteractionSource() }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = null
                                        ) {
                                            if (tab.requiresAuth && currentUser == null) {
                                                showGuestAuthSheet = true
                                            } else {
                                                navController.navigate(tab.route) {
                                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        }
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(50.dp)
                                            .height(28.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (selected) UriiColors.PrimaryContainer else androidx.compose.ui.graphics.Color.Transparent
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label,
                                            tint = if (selected) UriiColors.Primary else UriiColors.OnSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Text(
                                        text = label,
                                        fontFamily = NunitoRoundedFontFamily,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 10.sp,
                                        lineHeight = 13.sp,
                                        letterSpacing = (-0.1).sp,
                                        color = if (selected) UriiColors.Primary else UriiColors.OnSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = UriiRoute.Splash,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable<UriiRoute.Splash> {
                SplashScreen(
                    onFinish = {
                        val dest = if (sessionViewModel.isLoggedIn()) UriiRoute.Home else UriiRoute.Welcome
                        navController.navigate(dest) { popUpTo<UriiRoute.Splash> { inclusive = true } }
                    }
                )
            }
            composable<UriiRoute.Welcome> {
                WelcomeScreen(
                    onLoginClick = { navController.navigate(UriiRoute.Login()) },
                    onRegisterClick = { navController.navigate(UriiRoute.Register) },
                    onContinueAsGuest = {
                        navController.navigate(UriiRoute.Home) { popUpTo<UriiRoute.Welcome> { inclusive = true } }
                    }
                )
            }
            composable<UriiRoute.Login> { entry ->
                val args = entry.toRoute<UriiRoute.Login>()
                LoginScreen(
                    prefillEmail = args.prefillEmail,
                    noticeMessage = args.noticeMessage,
                    onBack = {
                        if (!navController.popBackStack()) {
                            navController.navigate(UriiRoute.Home) { popUpTo<UriiRoute.Login> { inclusive = true } }
                        }
                    },
                    onLoginSuccess = {
                        navController.navigate(UriiRoute.Home) { popUpTo(0) { inclusive = true } }
                    },
                    onNavigateRegister = { navController.navigate(UriiRoute.Register) },
                    onNavigateForgotPassword = { navController.navigate(UriiRoute.ForgotPassword) }
                )
            }
            composable<UriiRoute.Register> {
                RegisterScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateOtp = { email -> navController.navigate(UriiRoute.VerifyOtp(email)) },
                    onNavigateLogin = { navController.navigate(UriiRoute.Login()) { launchSingleTop = true } }
                )
            }
            composable<UriiRoute.VerifyOtp> { entry ->
                val args = entry.toRoute<UriiRoute.VerifyOtp>()
                OtpScreen(
                    email = args.email,
                    onBack = { navController.popBackStack() },
                    onVerifiedToLogin = { verifiedEmail, msg ->
                        navController.navigate(UriiRoute.Login(verifiedEmail, msg)) {
                            popUpTo<UriiRoute.Register> { inclusive = true }
                        }
                    }
                )
            }
            composable<UriiRoute.ForgotPassword> {
                ForgotPasswordScreen(
                    onBack = { navController.popBackStack() },
                    onResetSuccessToLogin = { email, msg ->
                        navController.navigate(UriiRoute.Login(email, msg)) {
                            popUpTo<UriiRoute.ForgotPassword> { inclusive = true }
                        }
                    }
                )
            }

            composable<UriiRoute.Home> {
                HomeScreen(
                    isLoggedIn = currentUser != null,
                    onNeedAuth = requireAuth,
                    onOpenCart = { navController.navigate(UriiRoute.Cart) },
                    onOpenNotifications = { navController.navigate(UriiRoute.Notifications) },
                    onOpenCategory = { cat -> navController.navigate(UriiRoute.Products(categoryId = cat)) },
                    onOpenProduct = { id -> navController.navigate(UriiRoute.ProductDetail(id)) },
                    onOpenMapDetail = { id -> navController.navigate(UriiRoute.MapDetail(id)) },
                    onOpenMaps = { navController.navigate(UriiRoute.Maps()) },
                    onOpenCreateMap = { navController.navigate(UriiRoute.CreateMap) },
                    onOpenCustomOrder = {
                        if (currentUser != null) navController.navigate(UriiRoute.CustomOrderForm) else requireAuth()
                    },
                    onOpenBlogList = { navController.navigate(UriiRoute.BlogList("all")) },
                    onOpenBlogDetail = { slug -> navController.navigate(UriiRoute.BlogDetail(slug)) },
                    onOpenSupportChat = { navController.navigate(UriiRoute.SupportChat) },
                    onOpenPixelStudio = { navController.navigate(UriiRoute.PixelStudio) },
                    onShowMessage = showMessage
                )
            }
            composable<UriiRoute.Products> { entry ->
                val args = entry.toRoute<UriiRoute.Products>()
                ProductListScreen(
                    initialCategory = args.categoryId,
                    favoritesOnly = args.favoritesOnly,
                    onBack = if (args.favoritesOnly) ({ navController.popBackStack() }) else null,
                    onNeedAuth = requireAuth,
                    onOpenProduct = { id -> navController.navigate(UriiRoute.ProductDetail(id)) },
                    onShowMessage = showMessage
                )
            }
            composable<UriiRoute.ProductDetail> { entry ->
                val args = entry.toRoute<UriiRoute.ProductDetail>()
                ProductDetailScreen(
                    productId = args.productId,
                    onBack = { navController.popBackStack() },
                    onNeedAuth = requireAuth,
                    onOpenCart = { if (currentUser != null) navController.navigate(UriiRoute.Cart) else requireAuth() },
                    onShowMessage = showMessage
                )
            }
            composable<UriiRoute.Cart> {
                CartScreen(
                    onBack = { navController.popBackStack() },
                    onCheckout = { navController.navigate(UriiRoute.Checkout) },
                    onShowMessage = showMessage
                )
            }
            composable<UriiRoute.Checkout> {
                CheckoutScreen(
                    onBack = { navController.popBackStack() },
                    onOpenOrderDetail = { slug ->
                        navController.navigate(UriiRoute.OrderDetail(slug)) {
                            popUpTo<UriiRoute.Cart> { inclusive = true }
                        }
                    },
                    onOpenVietQr = { orderId ->
                        navController.navigate(UriiRoute.VietQr(orderId)) {
                            popUpTo<UriiRoute.Cart> { inclusive = true }
                        }
                    }
                )
            }
            composable<UriiRoute.VietQr> { entry ->
                val args = entry.toRoute<UriiRoute.VietQr>()
                VietQrPaymentScreen(
                    orderId = args.orderId,
                    onDoneToOrders = {
                        navController.navigate(UriiRoute.Orders) { popUpTo<UriiRoute.Home>() }
                    },
                    onShowMessage = showMessage
                )
            }
            composable<UriiRoute.Orders> {
                OrdersScreen(onOpenOrderDetail = { slug -> navController.navigate(UriiRoute.OrderDetail(slug)) })
            }
            composable<UriiRoute.OrderDetail> { entry ->
                val args = entry.toRoute<UriiRoute.OrderDetail>()
                OrderDetailScreen(
                    slug = args.slug,
                    onBack = { navController.popBackStack() },
                    onOpenVietQr = { orderId -> navController.navigate(UriiRoute.VietQr(orderId)) },
                    onOpenReviews = { navController.navigate(UriiRoute.MyReviews) },
                    onShowMessage = showMessage
                )
            }
            composable<UriiRoute.Maps> { entry ->
                val args = entry.toRoute<UriiRoute.Maps>()
                SampleMapsScreen(
                    savedOnly = args.savedOnly,
                    onBack = if (args.savedOnly) ({ navController.popBackStack() }) else null,
                    onNeedAuth = requireAuth,
                    onOpenMapDetail = { id -> navController.navigate(UriiRoute.MapDetail(id)) },
                    onOpenCreateMap = { navController.navigate(UriiRoute.CreateMap) },
                    onShowMessage = showMessage
                )
            }
            composable<UriiRoute.MapDetail> { entry ->
                val args = entry.toRoute<UriiRoute.MapDetail>()
                MapDetailScreen(
                    mapId = args.mapId,
                    onBack = { navController.popBackStack() },
                    onNeedAuth = requireAuth,
                    onOpenCustomOrder = {
                        if (currentUser != null) navController.navigate(UriiRoute.CustomOrderForm) else requireAuth()
                    },
                    onShowMessage = showMessage
                )
            }
            composable<UriiRoute.CreateMap> {
                CreateMapScreen(onBack = { navController.popBackStack() }, onShowMessage = showMessage)
            }
            composable<UriiRoute.CustomOrderForm> {
                CustomOrderFormScreen(
                    onBack = { navController.popBackStack() },
                    onOpenHistory = { navController.navigate(UriiRoute.CustomOrderHistory) },
                    onShowMessage = showMessage
                )
            }
            composable<UriiRoute.CustomOrderHistory> {
                CustomOrderHistoryScreen(
                    onBack = { navController.popBackStack() },
                    onOpenDetail = { id -> navController.navigate(UriiRoute.CustomOrderDetail(id)) }
                )
            }
            composable<UriiRoute.CustomOrderDetail> { entry ->
                val args = entry.toRoute<UriiRoute.CustomOrderDetail>()
                CustomOrderDetailScreen(
                    id = args.id,
                    onBack = { navController.popBackStack() },
                    onShowMessage = showMessage
                )
            }
            composable<UriiRoute.BlogList> { entry ->
                val args = entry.toRoute<UriiRoute.BlogList>()
                BlogListScreen(
                    mode = args.mode,
                    onBack = { navController.popBackStack() },
                    onNeedAuth = requireAuth,
                    onOpenDetail = { slug -> navController.navigate(UriiRoute.BlogDetail(slug)) },
                    onOpenCreate = { navController.navigate(UriiRoute.BlogCreate) },
                    onShowMessage = showMessage
                )
            }
            composable<UriiRoute.BlogDetail> { entry ->
                val args = entry.toRoute<UriiRoute.BlogDetail>()
                BlogDetailScreen(
                    slug = args.slug,
                    onBack = { navController.popBackStack() },
                    onNeedAuth = requireAuth,
                    onShowMessage = showMessage
                )
            }
            composable<UriiRoute.BlogCreate> {
                BlogCreateScreen(onBack = { navController.popBackStack() }, onShowMessage = showMessage)
            }
            composable<UriiRoute.Account> {
                AccountHubScreen(
                    user = currentUser,
                    onOpenProfile = { navController.navigate(UriiRoute.ProfileEdit) },
                    onOpenAddressBook = { navController.navigate(UriiRoute.AddressBook) },
                    onOpenFavorites = { navController.navigate(UriiRoute.Products(favoritesOnly = true)) },
                    onOpenSavedMaps = { navController.navigate(UriiRoute.Maps(savedOnly = true)) },
                    onOpenCustomOrders = { navController.navigate(UriiRoute.CustomOrderHistory) },
                    onOpenVouchers = { navController.navigate(UriiRoute.Vouchers) },
                    onOpenReviews = { navController.navigate(UriiRoute.MyReviews) },
                    onOpenNotifications = { navController.navigate(UriiRoute.Notifications) },
                    onOpenMyBlogs = { navController.navigate(UriiRoute.BlogList("mine")) },
                    onOpenSavedBlogs = { navController.navigate(UriiRoute.BlogList("saved")) },
                    onOpenSupport = { navController.navigate(UriiRoute.SupportChat) },
                    onOpenAbout = { navController.navigate(UriiRoute.About) },
                    onOpenPixelStudio = { navController.navigate(UriiRoute.PixelStudio) },
                    onLogout = {
                        sessionViewModel.logout()
                        navController.navigate(UriiRoute.Welcome) { popUpTo(0) { inclusive = true } }
                    }
                )
            }
            composable<UriiRoute.ProfileEdit> {
                ProfileEditScreen(onBack = { navController.popBackStack() }, onShowMessage = showMessage)
            }
            composable<UriiRoute.AddressBook> {
                AddressBookScreen(onBack = { navController.popBackStack() }, onShowMessage = showMessage)
            }
            composable<UriiRoute.Vouchers> {
                VouchersScreen(onBack = { navController.popBackStack() }, onShowMessage = showMessage)
            }
            composable<UriiRoute.MyReviews> {
                MyReviewsScreen(onBack = { navController.popBackStack() }, onShowMessage = showMessage)
            }
            composable<UriiRoute.Notifications> {
                NotificationsScreen(onBack = { navController.popBackStack() })
            }
            composable<UriiRoute.About> {
                AboutPoliciesScreen(onBack = { navController.popBackStack() })
            }
            composable<UriiRoute.SupportChat> {
                SupportChatScreen(onBack = { navController.popBackStack() })
            }
            composable<UriiRoute.PixelStudio> {
                PixelStudioScreen(onBack = { navController.popBackStack() }, onShowMessage = showMessage)
            }
        }
    }
}
