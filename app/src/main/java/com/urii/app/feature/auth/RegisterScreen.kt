package com.urii.app.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiSpacing

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    onNavigateOtp: (String) -> Unit,
    onNavigateLogin: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.otpRequiredEmail) {
        val target = state.otpRequiredEmail
        if (!target.isNullOrBlank()) {
            viewModel.consumeOtpNavigation()
            onNavigateOtp(target)
        }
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
                text = "Đăng ký",
                style = MaterialTheme.typography.titleMedium,
                color = UriiColors.OnSurfaceVariant
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(UriiSpacing.Xs)) {
            Text(
                text = "Tạo tài khoản Urii",
                style = MaterialTheme.typography.headlineLarge,
                color = UriiColors.OnSurface
            )
            Text(
                text = "Sau khi đăng ký, hệ thống sẽ gửi mã OTP 6 chữ số đến email của bạn (hiệu lực 60 giây).",
                style = MaterialTheme.typography.bodyMedium,
                color = UriiColors.OnSurfaceVariant
            )
        }

        state.errorMessage?.let {
            UriiBannerNotice(message = it, tone = NoticeTone.ERROR)
        }

        Column(verticalArrangement = Arrangement.spacedBy(UriiSpacing.Md)) {
            UriiFormField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                label = "Họ và tên",
                placeholder = "Nguyễn Minh Anh",
                errorText = state.nameError,
                enabled = !state.isLoading,
                leadingIcon = Icons.Outlined.Person,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )
            UriiFormField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = "Email",
                placeholder = "ban@example.com",
                errorText = state.emailError,
                enabled = !state.isLoading,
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
                placeholder = "Tối thiểu 8 ký tự",
                errorText = state.passwordError,
                enabled = !state.isLoading,
                isPassword = true,
                passwordVisible = state.passwordVisible,
                onTogglePassword = viewModel::togglePasswordVisibility,
                leadingIcon = Icons.Outlined.Lock,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next
                )
            )
            UriiFormField(
                value = state.confirmPassword,
                onValueChange = viewModel::onConfirmPasswordChange,
                label = "Xác nhận mật khẩu",
                placeholder = "Nhập lại mật khẩu",
                errorText = state.confirmPasswordError,
                enabled = !state.isLoading,
                isPassword = true,
                passwordVisible = state.passwordVisible,
                onTogglePassword = viewModel::togglePasswordVisibility,
                leadingIcon = Icons.Outlined.Lock,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { viewModel.submitRegister() })
            )

            UriiPrimaryButton(
                text = "Gửi mã xác thực OTP",
                onClick = viewModel::submitRegister,
                loading = state.isLoading
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = UriiSpacing.Lg),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Đã có tài khoản?",
                style = MaterialTheme.typography.bodyMedium,
                color = UriiColors.OnSurfaceVariant
            )
            TextButton(onClick = onNavigateLogin) {
                Text(
                    text = "Đăng nhập",
                    style = MaterialTheme.typography.labelLarge,
                    color = UriiColors.Primary
                )
            }
        }
    }
}
