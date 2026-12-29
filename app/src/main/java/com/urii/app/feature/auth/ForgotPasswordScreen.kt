package com.urii.app.feature.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiSoftBackdrop
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.domain.validation.AuthValidators
import kotlinx.coroutines.delay

@Composable
fun ForgotPasswordScreen(
    onBack: () -> Unit,
    onResetSuccessToLogin: (email: String, message: String) -> Unit,
    viewModel: ForgotPasswordViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.resetDoneMessage) {
        val msg = state.resetDoneMessage
        if (!msg.isNullOrBlank()) {
            delay(800)
            onResetSuccessToLogin(state.email, msg)
        }
    }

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
                    text = "Đặt lại mật khẩu",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = UriiColors.Primary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(UriiSpacing.Sm)) {
                StepChip("1. Email", active = state.step == ForgotStep.EMAIL)
                StepChip("2. OTP", active = state.step == ForgotStep.OTP)
                StepChip("3. Mật khẩu mới", active = state.step == ForgotStep.NEW_PASSWORD)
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
                    when (state.step) {
                        ForgotStep.EMAIL -> {
                            Text(
                                text = "Nhập email đã đăng ký để nhận mã OTP khôi phục mật khẩu (hiệu lực 60 giây).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = UriiColors.OnSurfaceVariant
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
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { viewModel.sendResetOtp() })
                            )
                            UriiPrimaryButton(
                                text = "Gửi mã OTP",
                                onClick = viewModel::sendResetOtp,
                                loading = state.isLoading
                            )
                        }

                        ForgotStep.OTP -> {
                            Text(
                                text = "Nhập mã OTP 6 chữ số đã gửi tới ${state.email}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = UriiColors.OnSurfaceVariant
                            )
                            OtpDigitBoxes(
                                otp = state.otp,
                                onOtpChange = viewModel::onOtpChange,
                                enabled = !state.isLoading
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                if (state.countdownSeconds > 0) {
                                    Text(
                                        text = "Gửi lại mã sau ${state.countdownSeconds}s",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = UriiColors.OnSurfaceVariant
                                    )
                                } else {
                                    TextButton(onClick = viewModel::sendResetOtp, enabled = !state.isLoading) {
                                        Text(
                                            text = "Gửi lại mã OTP",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = UriiColors.Primary
                                        )
                                    }
                                }
                            }
                            UriiPrimaryButton(
                                text = "Xác thực OTP",
                                onClick = viewModel::verifyResetOtp,
                                loading = state.isLoading,
                                enabled = state.otp.length == AuthValidators.OTP_LENGTH
                            )
                        }

                        ForgotStep.NEW_PASSWORD -> {
                            Text(
                                text = "Tạo mật khẩu mới có ít nhất 8 ký tự, gồm chữ hoa, chữ thường và chữ số.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = UriiColors.OnSurfaceVariant
                            )
                            UriiFormField(
                                value = state.newPassword,
                                onValueChange = viewModel::onNewPasswordChange,
                                label = "Mật khẩu mới",
                                placeholder = "Ít nhất 8 ký tự (Aa1...)",
                                errorText = state.passwordError,
                                enabled = !state.isLoading && state.resetDoneMessage == null,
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
                                label = "Xác nhận mật khẩu mới",
                                placeholder = "Nhập lại mật khẩu mới",
                                enabled = !state.isLoading && state.resetDoneMessage == null,
                                isPassword = true,
                                passwordVisible = state.passwordVisible,
                                onTogglePassword = viewModel::togglePasswordVisibility,
                                leadingIcon = Icons.Outlined.Lock,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { viewModel.submitNewPassword() })
                            )
                            UriiPrimaryButton(
                                text = "Cập nhật mật khẩu",
                                onClick = viewModel::submitNewPassword,
                                loading = state.isLoading,
                                enabled = state.resetDoneMessage == null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepChip(label: String, active: Boolean) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (active) UriiColors.Primary else UriiColors.PrimaryContainer,
        border = if (active) null else BorderStroke(0.8.dp, UriiColors.SoftTaglineBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (active) UriiColors.OnPrimary else UriiColors.Primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
