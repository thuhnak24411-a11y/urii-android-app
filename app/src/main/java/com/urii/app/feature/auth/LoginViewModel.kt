package com.urii.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.urii.app.core.common.ApiResult
import com.urii.app.core.datastore.SessionUser
import com.urii.app.domain.repository.AuthRepository
import com.urii.app.domain.validation.AuthValidators
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    val isGoogleLoading: Boolean = false,
    val awaitingBrowserGoogleAuth: Boolean = false,
    val isFacebookLoading: Boolean = false,
    val showFacebookDialog: Boolean = false,
    val errorMessage: String? = null,
    val socialErrorMessage: String? = null,
    val infoMessage: String? = null,
    val loginSuccess: Boolean = false,
    val loggedInGoogleEmail: String? = null
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        val rejected = authRepository.sessionRejectedCode.value
        if (rejected == "ACCOUNT_LOCKED") {
            _uiState.update {
                it.copy(errorMessage = "Tài khoản của bạn đã bị khóa. Vui lòng liên hệ cửa hàng để được hỗ trợ.")
            }
            authRepository.consumeSessionRejectedCode()
        } else if (rejected == "SESSION_REVOKED") {
            _uiState.update {
                it.copy(infoMessage = "Phiên đăng nhập đã kết thúc. Vui lòng đăng nhập lại.")
            }
            authRepository.consumeSessionRejectedCode()
        }
    }

    fun applyPrefillMessage(email: String?, message: String?) {
        _uiState.update { state ->
            state.copy(
                email = if (!email.isNullOrBlank() && state.email.isBlank()) email else state.email,
                infoMessage = message ?: state.infoMessage
            )
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, errorMessage = null, socialErrorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, errorMessage = null, socialErrorMessage = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun submitLogin() {
        val state = _uiState.value
        val emailErr = AuthValidators.validateEmail(state.email)
        val passErr = AuthValidators.validateLoginPassword(state.password)
        if (emailErr != null || passErr != null) {
            _uiState.update { it.copy(emailError = emailErr, passwordError = passErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    socialErrorMessage = null,
                    infoMessage = null
                )
            }
            when (val result = authRepository.login(state.email, state.password)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, loginSuccess = true)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    fun onGoogleStart() {
        _uiState.update {
            it.copy(
                isGoogleLoading = true,
                errorMessage = null,
                socialErrorMessage = null,
                infoMessage = null
            )
        }
    }

    fun onGoogleCancelled() {
        _uiState.update { it.copy(isGoogleLoading = false) }
    }

    fun submitGoogleToken(accessToken: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGoogleLoading = true,
                    errorMessage = null,
                    socialErrorMessage = null,
                    infoMessage = null
                )
            }
            when (val result = authRepository.loginWithGoogle(accessToken)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isGoogleLoading = false,
                        loginSuccess = true,
                        loggedInGoogleEmail = result.data.email
                    )
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isGoogleLoading = false, socialErrorMessage = result.message)
                    }
                }
            }
        }
    }

    fun onGoogleError(message: String) {
        _uiState.update {
            it.copy(
                isGoogleLoading = false,
                awaitingBrowserGoogleAuth = false,
                socialErrorMessage = message
            )
        }
    }

    fun onGoogleBrowserLaunched() {
        _uiState.update {
            it.copy(
                isGoogleLoading = true,
                awaitingBrowserGoogleAuth = true,
                socialErrorMessage = null
            )
        }
    }

    fun onGoogleBrowserResumedWithoutTicket() {
        _uiState.update {
            if (it.awaitingBrowserGoogleAuth) {
                it.copy(isGoogleLoading = false, awaitingBrowserGoogleAuth = false)
            } else {
                it
            }
        }
    }

    fun exchangeMobileOAuthTicket(provider: String, ticket: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGoogleLoading = provider != "facebook",
                    isFacebookLoading = provider == "facebook",
                    awaitingBrowserGoogleAuth = false,
                    errorMessage = null,
                    socialErrorMessage = null,
                    infoMessage = null
                )
            }
            when (val result = authRepository.exchangeMobileOAuthTicket(ticket)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isGoogleLoading = false,
                        isFacebookLoading = false,
                        loginSuccess = true,
                        loggedInGoogleEmail = if (provider == "google") result.data.email else it.loggedInGoogleEmail
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isGoogleLoading = false,
                        isFacebookLoading = false,
                        socialErrorMessage = result.message
                    )
                }
            }
        }
    }

    fun onFacebookStart() {
        _uiState.update {
            it.copy(
                isFacebookLoading = true,
                showFacebookDialog = true,
                errorMessage = null,
                socialErrorMessage = null,
                infoMessage = null
            )
        }
    }

    fun onFacebookDismiss() {
        _uiState.update {
            it.copy(isFacebookLoading = false, showFacebookDialog = false)
        }
    }

    fun onFacebookSuccess(token: String, user: SessionUser) {
        authRepository.completeOAuthLogin(token, user)
        _uiState.update {
            it.copy(
                isFacebookLoading = false,
                showFacebookDialog = false,
                loginSuccess = true
            )
        }
    }

    fun onFacebookError(message: String) {
        _uiState.update {
            it.copy(
                isFacebookLoading = false,
                showFacebookDialog = false,
                socialErrorMessage = message
            )
        }
    }
}
