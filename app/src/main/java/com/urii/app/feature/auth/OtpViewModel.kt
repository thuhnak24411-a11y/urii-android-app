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

data class OtpUiState(
    val email: String = "",
    val otp: String = "",
    val countdownSeconds: Int = AuthValidators.OTP_RESEND_SECONDS,
    val isVerifying: Boolean = false,
    val isResending: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val verifiedMessage: String? = null
)

@HiltViewModel
class OtpViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OtpUiState())
    val uiState: StateFlow<OtpUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    fun init(email: String) {
        if (_uiState.value.email == email && timerJob != null) return
        _uiState.update { it.copy(email = email) }
        startCountdown()
    }

    fun onOtpChange(value: String) {
        val digits = value.filter { it.isDigit() }.take(AuthValidators.OTP_LENGTH)
        _uiState.update { it.copy(otp = digits, errorMessage = null) }
    }

    fun verifyOtp() {
        val state = _uiState.value
        val otpErr = AuthValidators.validateOtp(state.otp)
        if (otpErr != null) {
            _uiState.update { it.copy(errorMessage = otpErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isVerifying = true, errorMessage = null, successMessage = null) }
            when (val result = authRepository.verifyOtp(state.email, state.otp)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isVerifying = false,
                        successMessage = result.data,
                        verifiedMessage = result.data
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isVerifying = false, errorMessage = result.message)
                }
            }
        }
    }

    fun resendOtp() {
        val state = _uiState.value
        if (state.countdownSeconds > 0 || state.isResending) return

        viewModelScope.launch {
            _uiState.update { it.copy(isResending = true, errorMessage = null, successMessage = null) }
            when (val result = authRepository.resendOtp(state.email)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isResending = false,
                            otp = "",
                            successMessage = result.data
                        )
                    }
                    startCountdown()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isResending = false, errorMessage = result.message)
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
