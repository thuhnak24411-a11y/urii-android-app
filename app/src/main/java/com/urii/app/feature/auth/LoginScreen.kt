package com.urii.app.feature.auth

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.urii.app.R
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.network.NetworkConfig
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onLoginSuccess: () -> Unit,
    onNavigateRegister: () -> Unit,
    onNavigateForgotPassword: () -> Unit,
    prefillEmail: String? = null,
    noticeMessage: String? = null,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val googleAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        when (val outcome = GoogleCredentialHelper.handleAuthorizationResult(
            context = context,
            resultCode = activityResult.resultCode,
            data = activityResult.data
        )) {
            is GoogleSignInOutcome.Success -> viewModel.submitGoogleToken(outcome.accessToken)
            GoogleSignInOutcome.Cancelled -> viewModel.onGoogleCancelled()
            is GoogleSignInOutcome.Error -> viewModel.onGoogleError(outcome.message)
            is GoogleSignInOutcome.ResolutionRequired -> Unit
        }
    }

    LaunchedEffect(prefillEmail, noticeMessage) {
        if (!prefillEmail.isNullOrBlank() || !noticeMessage.isNullOrBlank()) {
            viewModel.applyPrefillMessage(prefillEmail, noticeMessage)
        }
    }

    LaunchedEffect(state.loginSuccess) {
        if (state.loginSuccess) onLoginSuccess()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UriiColors.Surface)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = UriiSpacing.PageMargin, vertical = UriiSpacing.Md),
        verticalArrangement = Arrangement.spacedBy(UriiSpacing.Lg)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = UriiColors.OnSurface
                )
            }
            Text(
                text = "Đăng nhập",
                style = MaterialTheme.typography.titleMedium,
                color = UriiColors.OnSurfaceVariant
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UriiSpacing.Xs)
        ) {
            Image(
                painter = painterResource(id = R.drawable.urii_logo_full),
                contentDescription = "Urii",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = 175.dp)
                    .fillMaxWidth()
                    .height(102.dp)
            )
            Text(
                text = "Chào mừng trở lại!",
                style = MaterialTheme.typography.headlineLarge,
                color = UriiColors.OnSurface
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

        Column(verticalArrangement = Arrangement.spacedBy(UriiSpacing.Md)) {
            UriiFormField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = "Email",
                placeholder = "ban@example.com",
                errorText = state.emailError,
                enabled = !state.isLoading && !state.isGoogleLoading,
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
                enabled = !state.isLoading && !state.isGoogleLoading,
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
                enabled = !state.isGoogleLoading
            )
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
            OutlinedButton(
                onClick = {
                    viewModel.onGoogleStart()
                    GoogleCredentialHelper.startGoogleAccessTokenFlow(context) { outcome ->
                        when (outcome) {
                            is GoogleSignInOutcome.Success -> viewModel.submitGoogleToken(outcome.accessToken)
                            is GoogleSignInOutcome.ResolutionRequired -> {
                                runCatching {
                                    googleAuthLauncher.launch(outcome.intentSenderRequest)
                                }.onFailure { err ->
                                    viewModel.onGoogleError(
                                        err.message?.takeIf { it.isNotBlank() }
                                            ?: "Không thể mở màn hình chọn tài khoản Google."
                                    )
                                }
                            }
                            GoogleSignInOutcome.Cancelled -> viewModel.onGoogleCancelled()
                            is GoogleSignInOutcome.Error -> viewModel.onGoogleError(outcome.message)
                        }
                    }
                },
                enabled = !state.isLoading && !state.isGoogleLoading,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, UriiColors.Outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = UriiColors.SurfaceCard,
                    contentColor = UriiColors.OnSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = UriiSpacing.MinTouchTarget)
            ) {
                if (state.isGoogleLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = UriiColors.Primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = "Đăng nhập bằng Google",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            // Facebook Login disabled intentionally (Backend only supports web popup OAuth callback).
            OutlinedButton(
                onClick = {},
                enabled = NetworkConfig.enableFacebookLogin,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, UriiColors.OutlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    disabledContainerColor = UriiColors.SurfaceContainer,
                    disabledContentColor = UriiColors.OnSurfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = UriiSpacing.MinTouchTarget)
            ) {
                Text(
                    text = "Đăng nhập Facebook",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = UriiColors.Cream
                ) {
                    Text(
                        text = stringResource(R.string.coming_soon),
                        style = MaterialTheme.typography.labelSmall,
                        color = UriiColors.OnCream,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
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
