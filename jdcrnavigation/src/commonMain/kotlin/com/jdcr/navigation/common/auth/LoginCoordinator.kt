package com.jdcr.navigation.common.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

sealed interface AuthLoginState {
    object Idle : AuthLoginState
    object Loading : AuthLoginState
    object Success : AuthLoginState
    data class Error(val throwable: Throwable) : AuthLoginState
}

internal class LoginMainCoordinator(private val authService: AuthService) : ViewModel() {

    private val mutableState: MutableStateFlow<AuthLoginState> = MutableStateFlow(AuthLoginState.Idle)
    val state: StateFlow<AuthLoginState> = mutableState.asStateFlow()

    fun login(data: AuthLoginType) {
        if (state.value == AuthLoginState.Loading || state.value == AuthLoginState.Success) return
        mutableState.value = AuthLoginState.Loading
        viewModelScope.launch {
            try {
                authService.login(data).getOrThrow()
                ensureActive()
                mutableState.value = AuthLoginState.Success
            } catch (cancel: CancellationException) {
                if (viewModelScope.isActive) mutableState.value = AuthLoginState.Idle
                throw cancel
            } catch (failure: Exception) {
                if (viewModelScope.isActive) mutableState.value = AuthLoginState.Error(failure)
            }
        }
    }
}
