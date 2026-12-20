package com.jdcr.navigation.common.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jdcr.navigation.route.BaseAppRoute
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

interface SplashUiInitializer {
    suspend fun initialize(): Result<BaseAppRoute>
}

sealed interface SplashUiState {
    object Initializing : SplashUiState
    data class Completed(val destination: BaseAppRoute) : SplashUiState
    data class Failed(val throwable: Throwable) : SplashUiState
}

internal class SplashCoordinator(
    private val stateInitializer: SplashUiInitializer,
) : ViewModel() {

    private val mutableState =
        MutableStateFlow<SplashUiState>(SplashUiState.Initializing)

    val state: StateFlow<SplashUiState> = mutableState.asStateFlow()

    init {
        initialize()
    }

    fun retry() {
        if (state.value is SplashUiState.Failed) initialize()
    }

    private fun initialize() {
        // 重试前同步离开 Failed，避免主线程连续点击启动两个任务。
        mutableState.value = SplashUiState.Initializing
        viewModelScope.launch {
            try {
                val destination = stateInitializer.initialize().getOrThrow()
                ensureActive()
                mutableState.value = SplashUiState.Completed(destination)
            } catch (cancel: CancellationException) {
                // 初始化器单独取消时页面仍可重试，退出页面则不再交付状态。
                if (viewModelScope.isActive) mutableState.value = SplashUiState.Failed(cancel)
                throw cancel
            } catch (failure: Exception) {
                if (viewModelScope.isActive) mutableState.value = SplashUiState.Failed(failure)
            }
        }
    }
}
