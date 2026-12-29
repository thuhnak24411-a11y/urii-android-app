package com.urii.app.core.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.urii.app.R
import com.urii.app.core.designsystem.NunitoRoundedFontFamily
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiTheme
import com.urii.app.feature.account.AboutScreen
import com.urii.app.feature.account.AccountHubScreen
import com.urii.app.feature.account.PoliciesScreen
import com.urii.app.feature.account.AddressBookScreen
import com.urii.app.feature.account.MyReviewsScreen
import com.urii.app.feature.account.NotificationsScreen
import com.urii.app.feature.account.ProfileEditScreen
import com.urii.app.feature.account.SettingsScreen
import com.urii.app.feature.account.VouchersScreen
import com.urii.app.feature.auth.ForgotPasswordScreen
import com.urii.app.feature.auth.GoogleCredentialHelper
import com.urii.app.feature.auth.GuestAuthBottomSheet
import com.urii.app.feature.auth.LoginScreen
import com.urii.app.feature.auth.OtpScreen
import com.urii.app.feature.auth.RegisterScreen
import com.urii.app.feature.auth.WelcomeScreen
import com.urii.app.feature.blog.BlogCreateScreen
import com.urii.app.feature.search.GlobalSearchScreen
import com.urii.app.feature.blog.BlogDetailScreen
import com.urii.app.feature.blog.BlogListScreen
import com.urii.app.feature.catalog.ProductDetailScreen
import com.urii.app.feature.catalog.ProductListScreen
import com.urii.app.feature.commerce.CartScreen
import com.urii.app.feature.commerce.CheckoutScreen
import com.urii.app.feature.commerce.OrderDetailScreen
import com.urii.app.feature.commerce.OrdersScreen
import com.urii.app.feature.commerce.VietQrPaymentScreen
import com.urii.app.feature.create.CreateHubScreen
import com.urii.app.feature.customorder.CustomOrderDetailScreen
import com.urii.app.feature.customorder.CustomOrderFormScreen
import com.urii.app.feature.customorder.CustomOrderHistoryScreen
import com.urii.app.feature.home.HomeScreen
import com.urii.app.feature.maps.CreateMapScreen
import com.urii.app.feature.maps.MapDetailScreen
import com.urii.app.feature.maps.SampleMapsScreen
import com.urii.app.feature.pixelstudio.UriiGameEntryScreen
import com.urii.app.feature.splash.SplashScreen
import com.urii.app.feature.support.SupportChatScreen
import kotlinx.coroutines.launch

@Composable
fun UriiNavHost(
    sessionViewModel: SessionViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentUser by sessionViewModel.currentUser.collectAsStateWithLifecycle()
    val rejectedCode by sessionViewModel.sessionRejectedCode.collectAsStateWithLifecycle()
    var showGuestAuthSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val toastTone = remember {
        runCatching {
            android.media.ToneGenerator(android.media.AudioManager.STREAM_NOTIFICATION, 55)
        }.getOrNull()
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { runCatching { toastTone?.release() } }
    }

    val showMessage: (String) -> Unit = { msg ->
        runCatching { toastTone?.startTone(android.media.ToneGenerator.TONE_PROP_ACK, 120) }
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }
    val requireAuth: () -> Unit = { showGuestAuthSheet = true }

    val selectedTab: BottomNavTab? = when {
        currentDestination?.hasRoute<UriiRoute.Home>() == true -> BottomNavTab.HOME
        currentDestination?.hasRoute<UriiRoute.Products>() == true -> {
            val isFavorites = runCatching { backStackEntry?.toRoute<UriiRoute.Products>()?.favoritesOnly }.getOrNull() == true
            if (isFavorites) null else BottomNavTab.SHOP
        }
        currentDestination?.hasRoute<UriiRoute.Create>() == true -> BottomNavTab.CREATE
        currentDestination?.hasRoute<UriiRoute.BlogList>() == true -> {
            val mode = runCatching { backStackEntry?.toRoute<UriiRoute.BlogList>()?.mode }.getOrNull() ?: "all"
            if (mode == "all") BottomNavTab.COMMUNITY else null
        }
        currentDestination?.hasRoute<UriiRoute.Account>() == true -> BottomNavTab.ACCOUNT
        else -> null
    }
    val showBottomBar = selectedTab != null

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

    val showChatFab = selectedTab == BottomNavTab.HOME || selectedTab == BottomNavTab.CREATE

    Scaffold(
        containerColor = UriiColors.Surface,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFFCF3),
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.2.dp, UriiColors.Primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .fillMaxWidth()
                ) {
                    androidx.compose.foundation.layout.Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(UriiColors.Primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("!", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                            }
                            Text(
                                text = data.visuals.message,
                                color = Color(0xFF3E1A1E),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        com.urii.app.core.designsystem.UriiCheckerboardStrip(
                            rows = 1,
                            squareSize = 7.dp,
                            primaryColor = UriiColors.Primary,
                            secondaryColor = Color(0xFFFFF0C2)
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (showChatFab) {
                UriiChatbotFab(
                    onClick = { navController.navigate(UriiRoute.SupportChat) { launchSingleTop = true } }
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                UriiFloatingBottomBar(
                    selectedTab = selectedTab,
                    onTabSelected = { tab ->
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
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = UriiRoute.Splash,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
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
                    onOpenSearch = { navController.navigate(UriiRoute.Search("all")) },
                    onShowMessage = showMessage
                )
            }
            composable<UriiRoute.Search> { entry ->
                val args = entry.toRoute<UriiRoute.Search>()
                GlobalSearchScreen(
                    initialScope = args.initialScope,
                    onBack = { navController.popBackStack() },
                    onOpenProduct = { id -> navController.navigate(UriiRoute.ProductDetail(id)) },
                    onOpenMap = { id -> navController.navigate(UriiRoute.MapDetail(id)) }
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
            composable<UriiRoute.Create> {
                CreateHubScreen(
                    onOpenSampleMaps = { navController.navigate(UriiRoute.Maps()) },
                    onOpenCreateMap = { navController.navigate(UriiRoute.CreateMap) },
                    onOpenCustomOrder = {
                        if (currentUser != null) navController.navigate(UriiRoute.CustomOrderForm) else requireAuth()
                    },
                    onOpenPixelStudio = { navController.navigate(UriiRoute.PixelStudio) },
                    onOpenSavedMaps = {
                        if (currentUser != null) navController.navigate(UriiRoute.Maps(savedOnly = true)) else requireAuth()
                    },
                    onOpenCustomOrderHistory = {
                        if (currentUser != null) navController.navigate(UriiRoute.CustomOrderHistory) else requireAuth()
                    }
                )
            }
            composable<UriiRoute.ProductDetail> { entry ->
                val args = entry.toRoute<UriiRoute.ProductDetail>()
                ProductDetailScreen(
                    productId = args.productId,
                    onBack = { navController.popBackStack() },
                    onNeedAuth = requireAuth,
                    onOpenCart = { if (currentUser != null) navController.navigate(UriiRoute.Cart) else requireAuth() },
                    onShowMessage = showMessage,
                    onOpenSearch = { navController.navigate(UriiRoute.Search("products")) },
                    onOpenHome = {
                        navController.navigate(UriiRoute.Home) {
                            popUpTo<UriiRoute.Home> { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                    onOpenChat = { navController.navigate(UriiRoute.SupportChat) },
                    onBuyNowToCheckout = { if (currentUser != null) navController.navigate(UriiRoute.Checkout) else requireAuth() },
                    onOpenProduct = { id -> navController.navigate(UriiRoute.ProductDetail(id)) }
                )
            }
            composable<UriiRoute.Cart> {
                CartScreen(
                    onBack = { navController.popBackStack() },
                    onCheckout = { navController.navigate(UriiRoute.Checkout) },
                    onShowMessage = showMessage,
                    onOpenProduct = { id -> navController.navigate(UriiRoute.ProductDetail(id)) }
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
                    },
                    onOpenAddressBook = { navController.navigate(UriiRoute.AddressBook) }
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
                OrdersScreen(
                    onOpenOrderDetail = { slug -> navController.navigate(UriiRoute.OrderDetail(slug)) },
                    onBack = { navController.popBackStack() },
                    onOpenProduct = { id -> navController.navigate(UriiRoute.ProductDetail(id)) }
                )
            }
            composable<UriiRoute.OrderDetail> { entry ->
                val args = entry.toRoute<UriiRoute.OrderDetail>()
                OrderDetailScreen(
                    slug = args.slug,
                    onBack = { navController.popBackStack() },
                    onOpenVietQr = { orderId -> navController.navigate(UriiRoute.VietQr(orderId)) },
                    onOpenReviews = { navController.navigate(UriiRoute.MyReviews) },
                    onShowMessage = showMessage,
                    onOpenProduct = { id -> navController.navigate(UriiRoute.ProductDetail(id)) },
                    onOpenAddressBook = { navController.navigate(UriiRoute.AddressBook) }
                )
            }
            composable<UriiRoute.Maps> { entry ->
                val args = entry.toRoute<UriiRoute.Maps>()
                SampleMapsScreen(
                    savedOnly = args.savedOnly,
                    onBack = { navController.popBackStack() },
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
                    onShowMessage = showMessage,
                    onOpenSearch = { navController.navigate(UriiRoute.Search("maps")) }
                )
            }
            composable<UriiRoute.CreateMap> {
                CreateMapScreen(
                    onBack = { navController.popBackStack() },
                    onShowMessage = showMessage,
                    onOpenProduct = { id -> navController.navigate(UriiRoute.ProductDetail(id)) }
                )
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
                    onBack = if (args.mode == "all") null else ({ navController.popBackStack() }),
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
                    onOpenOrders = { navController.navigate(UriiRoute.Orders) },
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
                    onOpenPolicies = { navController.navigate(UriiRoute.Policies) },
                    onOpenPixelStudio = { navController.navigate(UriiRoute.PixelStudio) },
                    onOpenSettings = { navController.navigate(UriiRoute.Settings) },
                    onLogout = {
                        GoogleCredentialHelper.signOutForAccountSwitch(context, currentUser?.email)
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
                MyReviewsScreen(
                    onBack = { navController.popBackStack() },
                    onShowMessage = showMessage,
                    onOpenOrderDetail = { orderId -> navController.navigate(UriiRoute.OrderDetail(orderId)) }
                )
            }
            composable<UriiRoute.Notifications> {
                NotificationsScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateUrl = { rawUrl, categoryId ->
                        val url = android.net.Uri.decode(rawUrl.orEmpty().trim())
                        val cleanPath = url.substringBefore("?").trimEnd('/')
                        when {
                            cleanPath.startsWith("/account/orders/") -> {
                                val slug = cleanPath.removePrefix("/account/orders/")
                                if (slug.isNotBlank()) navController.navigate(UriiRoute.OrderDetail(slug))
                                else navController.navigate(UriiRoute.Orders)
                            }
                            cleanPath.startsWith("/orders/") -> {
                                val slug = cleanPath.removePrefix("/orders/")
                                if (slug.isNotBlank()) navController.navigate(UriiRoute.OrderDetail(slug))
                                else navController.navigate(UriiRoute.Orders)
                            }
                            cleanPath == "/orders" || categoryId == "order" -> navController.navigate(UriiRoute.Orders)
                            cleanPath.startsWith("/custom-order-list/") -> {
                                val id = cleanPath.removePrefix("/custom-order-list/")
                                if (id.isNotBlank()) navController.navigate(UriiRoute.CustomOrderDetail(id))
                                else navController.navigate(UriiRoute.CustomOrderHistory)
                            }
                            cleanPath.startsWith("/custom-orders/") -> {
                                val id = cleanPath.removePrefix("/custom-orders/")
                                if (id.isNotBlank()) navController.navigate(UriiRoute.CustomOrderDetail(id))
                                else navController.navigate(UriiRoute.CustomOrderHistory)
                            }
                            cleanPath.startsWith("/custom-order") || categoryId == "custom_order" -> navController.navigate(UriiRoute.CustomOrderHistory)
                            cleanPath.startsWith("/vouchers") || categoryId == "promotion" -> navController.navigate(UriiRoute.Vouchers)
                            cleanPath.startsWith("/chat") || cleanPath.startsWith("/chatbot") || cleanPath.startsWith("/support") || categoryId == "support" -> navController.navigate(UriiRoute.SupportChat)
                            cleanPath.startsWith("/blog-detail/") -> {
                                val slug = cleanPath.removePrefix("/blog-detail/")
                                if (slug.isNotBlank()) navController.navigate(UriiRoute.BlogDetail(slug))
                                else navController.navigate(UriiRoute.BlogList("all"))
                            }
                            cleanPath.startsWith("/blog") || categoryId == "community" -> navController.navigate(UriiRoute.BlogList("all"))
                            cleanPath.startsWith("/product-detail/") -> {
                                val id = cleanPath.removePrefix("/product-detail/")
                                if (id.isNotBlank()) navController.navigate(UriiRoute.ProductDetail(id))
                            }
                            cleanPath.startsWith("/products") || categoryId == "catalog" -> navController.navigate(UriiRoute.Products())
                            cleanPath.startsWith("/sample-maps-detail") -> {
                                val id = url.substringAfter("id=", "").substringBefore("&")
                                if (id.isNotBlank()) navController.navigate(UriiRoute.MapDetail(id))
                                else navController.navigate(UriiRoute.Maps())
                            }
                            cleanPath.startsWith("/sample-maps") -> navController.navigate(UriiRoute.Maps())
                            cleanPath.startsWith("/account") || categoryId == "account" -> navController.navigate(UriiRoute.ProfileEdit)
                            else -> navController.navigate(UriiRoute.Home)
                        }
                    }
                )
            }
            composable<UriiRoute.About> {
                AboutScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSupport = { navController.navigate(UriiRoute.SupportChat) }
                )
            }
            composable<UriiRoute.Policies> {
                PoliciesScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSupport = { navController.navigate(UriiRoute.SupportChat) }
                )
            }
            composable<UriiRoute.Settings> {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onShowMessage = showMessage,
                    onLogout = {
                        GoogleCredentialHelper.signOutForAccountSwitch(context, currentUser?.email)
                        sessionViewModel.logout()
                        navController.navigate(UriiRoute.Welcome) { popUpTo(0) { inclusive = true } }
                    }
                )
            }
            composable<UriiRoute.SupportChat> {
                SupportChatScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateTargetUrl = { rawUrl ->
                        val url = rawUrl.trim()
                        when {
                            url.startsWith("/product-detail/") -> {
                                val id = url.removePrefix("/product-detail/").substringBefore("?")
                                if (id.isNotBlank()) navController.navigate(UriiRoute.ProductDetail(id))
                            }
                            url.startsWith("/sample-maps-detail") -> {
                                val id = url.substringAfter("id=", "").substringBefore("&")
                                if (id.isNotBlank()) navController.navigate(UriiRoute.MapDetail(id))
                                else navController.navigate(UriiRoute.Maps())
                            }
                            url.startsWith("/sample-maps") -> navController.navigate(UriiRoute.Maps())
                            url.startsWith("/custom-order") -> navController.navigate(UriiRoute.CustomOrderForm)
                            url.startsWith("/orders") -> navController.navigate(UriiRoute.Orders)
                            url.startsWith("/vouchers") -> navController.navigate(UriiRoute.Vouchers)
                            url.startsWith("/blog-list") -> navController.navigate(UriiRoute.BlogList("all"))
                            url.startsWith("/checkout") -> navController.navigate(UriiRoute.Checkout)
                            url.startsWith("/products") -> {
                                val cat = url.substringAfter("category=", "").substringBefore("&").ifBlank { null }
                                navController.navigate(UriiRoute.Products(categoryId = cat))
                            }
                            url.startsWith("/support") -> navController.navigate(UriiRoute.About)
                        }
                    }
                )
            }
            composable<UriiRoute.PixelStudio> {
                UriiGameEntryScreen(onBack = { navController.popBackStack() }, onShowMessage = showMessage)
            }
        }
    }
}

/**
 * Floating AI Chatbot button using the official `urii_mascot_face` avatar.
 */
@Composable
private fun UriiChatbotFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = UriiColors.Cream,
        shadowElevation = 6.dp,
        border = BorderStroke(1.8.dp, UriiColors.Primary),
        modifier = modifier
            .size(56.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = R.drawable.urii_mascot_face),
            contentDescription = "Mở Trợ lý AI Urii",
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp)
        )
    }
}

/**
 * Adaptive Floating Capsule Bottom Navigation Bar:
 * - Unselected tabs collapse to icon-only (24dp, >=48x48dp touch target) to prevent truncation.
 * - Selected tab smoothly expands (220ms) into a soft blush rounded pill showing icon + full label.
 */
@Composable
fun UriiFloatingBottomBar(
    selectedTab: BottomNavTab,
    onTabSelected: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(33.dp),
            color = UriiColors.SurfaceCard,
            tonalElevation = 0.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BottomNavTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val label = when (tab) {
                    BottomNavTab.HOME -> com.urii.app.core.designsystem.UriiStrings.t("Trang chủ", "Home")
                    BottomNavTab.SHOP -> com.urii.app.core.designsystem.UriiStrings.t("Sản phẩm", "Shop")
                    BottomNavTab.CREATE -> com.urii.app.core.designsystem.UriiStrings.t("Sáng tạo", "Create")
                    BottomNavTab.COMMUNITY -> com.urii.app.core.designsystem.UriiStrings.t("Cộng đồng", "Community")
                    BottomNavTab.ACCOUNT -> com.urii.app.core.designsystem.UriiStrings.t("Tài khoản", "Account")
                }
                    val containerColor by animateColorAsState(
                        targetValue = if (isSelected) UriiColors.Cream else Color.Transparent,
                        animationSpec = tween(durationMillis = 200),
                        label = "navPillBg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) UriiColors.Primary else UriiColors.OnSurfaceVariant,
                        animationSpec = tween(durationMillis = 200),
                        label = "navPillContent"
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .height(50.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(containerColor)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onTabSelected(tab) }
                            )
                            .then(
                                if (isSelected) {
                                    Modifier.padding(start = 10.dp, end = 12.dp)
                                } else {
                                    Modifier.size(width = 48.dp, height = 50.dp)
                                }
                            )
                            .animateContentSize(
                                animationSpec = tween(durationMillis = 220)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = label,
                                tint = contentColor,
                                modifier = Modifier.size(23.dp)
                            )
                            AnimatedVisibility(
                                visible = isSelected,
                                enter = fadeIn(tween(180)) + expandHorizontally(tween(220)),
                                exit = fadeOut(tween(120)) + shrinkHorizontally(tween(180))
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = NunitoRoundedFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    color = contentColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Adaptive Nav - Home (360dp)", widthDp = 360)
@Composable
private fun UriiFloatingBottomBarSmallPreview() {
    var active by remember { mutableStateOf(BottomNavTab.HOME) }
    UriiTheme {
        Box(modifier = Modifier.background(UriiColors.Surface)) {
            UriiFloatingBottomBar(selectedTab = active, onTabSelected = { active = it })
        }
    }
}

@Preview(name = "Adaptive Nav - Create (412dp)", widthDp = 412)
@Composable
private fun UriiFloatingBottomBarCreatePreview() {
    var active by remember { mutableStateOf(BottomNavTab.CREATE) }
    UriiTheme {
        Box(modifier = Modifier.background(UriiColors.Surface)) {
            UriiFloatingBottomBar(selectedTab = active, onTabSelected = { active = it })
        }
    }
}

@Preview(name = "Adaptive Nav - Community (360dp, 1.25x font)", widthDp = 360, fontScale = 1.25f)
@Composable
private fun UriiFloatingBottomBarCommunityPreview() {
    var active by remember { mutableStateOf(BottomNavTab.COMMUNITY) }
    UriiTheme {
        Box(modifier = Modifier.background(UriiColors.Surface)) {
            UriiFloatingBottomBar(selectedTab = active, onTabSelected = { active = it })
        }
    }
}
