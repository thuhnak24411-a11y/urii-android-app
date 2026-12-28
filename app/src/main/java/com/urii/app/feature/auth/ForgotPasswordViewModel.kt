package com.urii.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.urii.app.core.common.ApiResult
import com.urii.app.domain.repository.AuthRepository
import com.urii.app.domain.validation.AuthValidators
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ForgotStep { EMAIL, OTP, NEW_PASSWORD }

data class ForgotPasswordUiState(
    val step: ForgotStep = ForgotStep.EMAIL,
    val email: String = "",
    val otp: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val passwordVisible: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val countdownSeconds: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val resetDoneMessage: String? = null
)

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, errorMessage = null) }
    }

    fun onOtpChange(value: String) {
        val digits = value.filter { it.isDigit() }.take(AuthValidators.OTP_LENGTH)
        _uiState.update { it.copy(otp = digits, errorMessage = null) }
    }

    fun onNewPasswordChange(value: String) {
        _uiState.update { it.copy(newPassword = value, passwordError = null, errorMessage = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, passwordError = null, errorMessage = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun sendResetOtp() {
        val state = _uiState.value
        val emailErr = AuthValidators.validateEmail(state.email)
        if (emailErr != null) {
            _uiState.update { it.copy(emailError = emailErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (val result = authRepository.forgotPassword(state.email)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            step = ForgotStep.OTP,
                            otp = "",
                            infoMessage = result.data
                        )
                    }
                    startCountdown()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    fun verifyResetOtp() {
        val state = _uiState.value
        val otpErr = AuthValidators.validateOtp(state.otp)
        if (otpErr != null) {
            _uiState.update { it.copy(errorMessage = otpErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (val result = authRepository.verifyResetOtp(state.email, state.otp)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        step = ForgotStep.NEW_PASSWORD,
                        infoMessage = result.data
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    fun submitNewPassword() {
        val state = _uiState.value
        val passErr = AuthValidators.validateResetPassword(state.newPassword, state.confirmPassword)
        if (passErr != null) {
            _uiState.update { it.copy(passwordError = passErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (val result = authRepository.resetPassword(state.email, state.otp, state.newPassword)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        infoMessage = result.data,
                        resetDoneMessage = result.data
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    private fun startCountdown() {
        timerJob?.cancel()
        _uiState.update { it.copy(countdownSeconds = AuthValidators.OTP_RESEND_SECONDS) }
        timerJob = viewModelScope.launch {
            while (_uiState.value.countdownSeconds > 0) {
                delay(1000)
                _uiState.update { it.copy(countdownSeconds = (it.countdownSeconds - 1).coerceAtLeast(0)) }
            }
        }
    }
}
