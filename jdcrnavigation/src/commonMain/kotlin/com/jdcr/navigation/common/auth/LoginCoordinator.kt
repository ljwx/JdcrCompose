package com.jdcr.navigation.common.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private var loginJob: Job? = null

    fun login(data: AuthLoginType) {
        if (loginJob?.isActive == true || state.value is AuthLoginState.Success) return

        loginJob = viewModelScope.launch {
            mutableState.value = AuthLoginState.Loading

            try {
                authService.login(data).getOrThrow()
                mutableState.value = AuthLoginState.Success
            } catch (cancel: CancellationException) {
                mutableState.value = AuthLoginState.Idle
                throw cancel
            } catch (failure: Throwable) {
                mutableState.value = AuthLoginState.Error(failure)
            }
        }
    }
}
