package com.urii.app.feature.auth

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.urii.app.R
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiSoftBackdrop
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiTheme
import com.urii.app.core.network.NetworkConfig

@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onLoginSuccess: () -> Unit,
    onNavigateRegister: () -> Unit,
    onNavigateForgotPassword: () -> Unit,
    prefillEmail: String? = null,
    noticeMessage: String? = null,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingOAuthEvent by MobileOAuthBus.pendingEvent.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val launchBrowserFallback: () -> Unit = {
        val launched = GoogleCredentialHelper.launchGoogleBrowserOAuth(context, selectAccount = true)
        if (launched) {
            viewModel.onGoogleBrowserLaunched()
        } else {
            viewModel.onGoogleError("Không tìm thấy trình duyệt để mở trang đăng nhập Google.")
        }
    }
    val googleAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        when (val outcome = GoogleCredentialHelper.handleAuthorizationResult(
            context = context,
            resultCode = activityResult.resultCode,
            data = activityResult.data
        )) {
            is GoogleSignInOutcome.Success -> viewModel.submitGoogleToken(outcome.accessToken)
            GoogleSignInOutcome.FallbackToBrowser -> launchBrowserFallback()
            GoogleSignInOutcome.Cancelled -> viewModel.onGoogleCancelled()
            is GoogleSignInOutcome.Error -> viewModel.onGoogleError(outcome.message)
            is GoogleSignInOutcome.ResolutionRequired -> Unit
        }
    }

    LaunchedEffect(pendingOAuthEvent) {
        val event = pendingOAuthEvent ?: return@LaunchedEffect
        MobileOAuthBus.consume()
        viewModel.exchangeMobileOAuthTicket(event.provider, event.ticket)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (pendingOAuthEvent == null) {
            viewModel.onGoogleBrowserResumedWithoutTicket()
        }
    }

    LaunchedEffect(prefillEmail, noticeMessage) {
        if (!prefillEmail.isNullOrBlank() || !noticeMessage.isNullOrBlank()) {
            viewModel.applyPrefillMessage(prefillEmail, noticeMessage)
        }
    }

    LaunchedEffect(state.loginSuccess) {
        if (state.loginSuccess) {
            state.loggedInGoogleEmail?.let { email ->
                GoogleCredentialHelper.markGoogleAccountUsed(context, email)
            }
            onLoginSuccess()
        }
    }

    val anySocialBusy = state.isLoading || state.isGoogleLoading || state.isFacebookLoading

    UriiSoftBackdrop(showTopCheckerboard = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 20.dp, bottom = UriiSpacing.Sm)
                .padding(horizontal = UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(UriiSpacing.Md)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = UriiColors.Primary
                    )
                }
                Text(
                    text = "Đăng nhập",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = UriiColors.Primary
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.urii_logo_brand),
                    contentDescription = "Urii",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .widthIn(max = 158.dp)
                        .fillMaxWidth()
                        .height(82.dp)
                )
                Text(
                    text = "Chào mừng trở lại!",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = UriiColors.PrimaryDark
                )
                Text(
                    text = "Đăng nhập để mua hạt ủi, lưu map mẫu và theo dõi đơn hàng.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UriiColors.OnSurfaceVariant
                )
            }

            state.infoMessage?.let {
                UriiBannerNotice(message = it, tone = NoticeTone.SUCCESS)
            }
            state.errorMessage?.let {
                UriiBannerNotice(message = it, tone = NoticeTone.ERROR)
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = UriiColors.SurfaceCard,
                shadowElevation = 3.dp,
                border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(UriiSpacing.Md)
                ) {
            UriiFormField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = "Email",
                placeholder = "ban@example.com",
                errorText = state.emailError,
                enabled = !anySocialBusy,
                leadingIcon = Icons.Outlined.Email,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )
            )

            UriiFormField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                label = "Mật khẩu",
                placeholder = "Nhập mật khẩu",
                errorText = state.passwordError,
                enabled = !anySocialBusy,
                isPassword = true,
                passwordVisible = state.passwordVisible,
                onTogglePassword = viewModel::togglePasswordVisibility,
                leadingIcon = Icons.Outlined.Lock,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { viewModel.submitLogin() })
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onNavigateForgotPassword) {
                    Text(
                        text = "Quên mật khẩu?",
                        style = MaterialTheme.typography.labelMedium,
                        color = UriiColors.Primary
                    )
                }
            }

                UriiPrimaryButton(
                    text = "Đăng nhập",
                    onClick = viewModel::submitLogin,
                    loading = state.isLoading,
                    enabled = !state.isGoogleLoading && !state.isFacebookLoading
                )
                }
            }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UriiSpacing.Sm)
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = UriiColors.OutlineVariant)
            Text(
                text = "Hoặc tiếp tục với",
                style = MaterialTheme.typography.bodySmall,
                color = UriiColors.OnSurfaceVariant
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = UriiColors.OutlineVariant)
        }

        Column(verticalArrangement = Arrangement.spacedBy(UriiSpacing.Sm)) {
            SocialLoginChoicesRow(
                isGoogleLoading = state.isGoogleLoading,
                isFacebookLoading = state.isFacebookLoading,
                enabled = !anySocialBusy,
                facebookEnabled = NetworkConfig.enableFacebookLogin,
                onGoogleClick = {
                    viewModel.onGoogleStart()
                    GoogleCredentialHelper.startGoogleAccessTokenFlow(context) { outcome ->
                        when (outcome) {
                            is GoogleSignInOutcome.Success -> viewModel.submitGoogleToken(outcome.accessToken)
                            is GoogleSignInOutcome.ResolutionRequired -> {
                                runCatching {
                                    googleAuthLauncher.launch(outcome.intentSenderRequest)
                                }.onFailure {
                                    launchBrowserFallback()
                                }
                            }
                            GoogleSignInOutcome.FallbackToBrowser -> launchBrowserFallback()
                            GoogleSignInOutcome.Cancelled -> viewModel.onGoogleCancelled()
                            is GoogleSignInOutcome.Error -> viewModel.onGoogleError(outcome.message)
                        }
                    }
                },
                onFacebookClick = {
                    val launched = GoogleCredentialHelper.launchFacebookBrowserOAuth(context)
                    if (launched) {
                        viewModel.onFacebookBrowserLaunched()
                    } else {
                        viewModel.onFacebookError("Không tìm thấy trình duyệt để mở trang đăng nhập Facebook.")
                    }
                }
            )

            state.socialErrorMessage?.let { message ->
                UriiBannerNotice(message = message, tone = NoticeTone.ERROR)
            }
        }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = UriiSpacing.Lg),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Chưa có tài khoản?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UriiColors.OnSurfaceVariant
                )
                TextButton(onClick = onNavigateRegister) {
                    Text(
                        text = "Đăng ký ngay",
                        style = MaterialTheme.typography.labelLarge,
                        color = UriiColors.Primary
                    )
                }
            }
        }
    }
}

@Composable
internal fun SocialLoginChoicesRow(
    isGoogleLoading: Boolean,
    isFacebookLoading: Boolean,
    enabled: Boolean,
    facebookEnabled: Boolean,
    onGoogleClick: () -> Unit,
    onFacebookClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SocialLoginLogoTile(
            iconRes = R.drawable.ic_google_logo,
            label = "Google",
            loading = isGoogleLoading,
            enabled = enabled,
            onClick = onGoogleClick,
            modifier = Modifier.weight(1f)
        )
        SocialLoginLogoTile(
            iconRes = R.drawable.ic_facebook_logo,
            label = "Facebook",
            loading = isFacebookLoading,
            enabled = enabled && facebookEnabled,
            onClick = onFacebookClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SocialLoginLogoTile(
    @DrawableRes iconRes: Int,
    label: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    Surface(
        shape = shape,
        color = UriiColors.SurfaceCard,
        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
        shadowElevation = 3.dp,
        modifier = modifier
            .heightIn(min = 84.dp)
            .alpha(if (enabled || loading) 1f else 0.55f)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(30.dp),
                contentAlignment = Alignment.Center
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.2.dp,
                        color = UriiColors.Primary
                    )
                } else {
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = UriiColors.OnSurface,
                maxLines = 1
            )
        }
    }
}

@Preview(name = "Social Login Tiles (Google & Facebook)", widthDp = 390)
@Composable
private fun SocialLoginChoicesPreview() {
    UriiTheme {
        Box(
            modifier = Modifier
                .background(UriiColors.Surface)
                .padding(16.dp)
        ) {
            SocialLoginChoicesRow(
                isGoogleLoading = false,
                isFacebookLoading = false,
                enabled = true,
                facebookEnabled = true,
                onGoogleClick = {},
                onFacebookClick = {}
            )
        }
    }
}
