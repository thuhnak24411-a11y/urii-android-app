package com.urii.app.core.navigation

import androidx.lifecycle.ViewModel
import com.urii.app.core.datastore.SessionUser
import com.urii.app.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class SessionViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {
    val currentUser: StateFlow<SessionUser?> = authRepository.currentUser
    val sessionRejectedCode: StateFlow<String?> = authRepository.sessionRejectedCode

    fun isLoggedIn(): Boolean = authRepository.isLoggedIn()

    fun logout() {
        authRepository.logout()
    }
}
