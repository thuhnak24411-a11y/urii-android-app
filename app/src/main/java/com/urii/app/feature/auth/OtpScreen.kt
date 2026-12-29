package com.urii.app.feature.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiMonoStyle
import com.urii.app.core.designsystem.UriiSoftBackdrop
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.domain.validation.AuthValidators
import kotlinx.coroutines.delay

@Composable
fun OtpScreen(
    email: String,
    onBack: () -> Unit,
    onVerifiedToLogin: (email: String, message: String) -> Unit,
    viewModel: OtpViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(email) {
        viewModel.init(email)
    }

    LaunchedEffect(state.verifiedMessage) {
        val msg = state.verifiedMessage
        if (!msg.isNullOrBlank()) {
            delay(800)
            onVerifiedToLogin(state.email, msg)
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
                    text = "Xác thực OTP",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = UriiColors.Primary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(UriiSpacing.Xs)) {
                Text(
                    text = "Nhập mã xác thực 6 chữ số",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = UriiColors.Primary
                )
                Text(
                    text = "Mã đã được gửi tới ${state.email}. Vui lòng kiểm tra hộp thư (kể cả mục Spam).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UriiColors.OnSurfaceVariant
                )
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
                    OtpDigitBoxes(
                        otp = state.otp,
                        onOtpChange = viewModel::onOtpChange,
                        enabled = !state.isVerifying && state.verifiedMessage == null
                    )

                    if (state.countdownSeconds == 0 && state.verifiedMessage == null && state.errorMessage == null) {
                        UriiBannerNotice(
                            message = "Mã OTP đã hết hạn (quá 60 giây). Vui lòng bấm Gửi lại mã mới.",
                            tone = NoticeTone.WARNING
                        )
                    }
                    state.errorMessage?.let {
                        UriiBannerNotice(message = it, tone = NoticeTone.ERROR)
                    }
                    state.successMessage?.let {
                        UriiBannerNotice(message = it, tone = NoticeTone.SUCCESS)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.countdownSeconds > 0) {
                            Text(
                                text = "Gửi lại mã sau ${state.countdownSeconds}s",
                                style = MaterialTheme.typography.bodyMedium,
                                color = UriiColors.OnSurfaceVariant
                            )
                        } else {
                            TextButton(
                                onClick = viewModel::resendOtp,
                                enabled = !state.isResending && state.verifiedMessage == null
                            ) {
                                Text(
                                    text = if (state.isResending) "Đang gửi lại..." else "Gửi lại mã OTP mới",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = UriiColors.Primary
                                )
                            }
                        }
                    }

                    UriiPrimaryButton(
                        text = "Xác nhận",
                        onClick = viewModel::verifyOtp,
                        loading = state.isVerifying,
                        enabled = state.otp.length == AuthValidators.OTP_LENGTH && state.verifiedMessage == null
                    )
                }
            }
        }
    }
}

@Composable
fun OtpDigitBoxes(
    otp: String,
    onOtpChange: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val boxShape = RoundedCornerShape(16.dp)
    BasicTextField(
        value = otp,
        onValueChange = { raw ->
            onOtpChange(raw.filter { it.isDigit() }.take(AuthValidators.OTP_LENGTH))
        },
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        cursorBrush = SolidColor(UriiColors.Primary),
        modifier = modifier.fillMaxWidth(),
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(AuthValidators.OTP_LENGTH) { index ->
                    val char = otp.getOrNull(index)?.toString().orEmpty()
                    val isFocused = index == otp.length.coerceAtMost(AuthValidators.OTP_LENGTH - 1)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .background(
                                color = if (char.isNotEmpty()) UriiColors.PrimaryContainer.copy(alpha = 0.5f) else UriiColors.SoftInputBg,
                                shape = boxShape
                            )
                            .border(
                                width = if (isFocused && enabled) 1.6.dp else 1.dp,
                                color = if (isFocused && enabled) UriiColors.Primary else UriiColors.SoftCardBorder,
                                shape = boxShape
                            )
                    ) {
                        Text(
                            text = char.ifEmpty { "•" },
                            style = UriiMonoStyle.copy(fontSize = 20.sp, lineHeight = 24.sp),
                            color = if (char.isNotEmpty()) UriiColors.Primary else UriiColors.SoftDotMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    )
}
