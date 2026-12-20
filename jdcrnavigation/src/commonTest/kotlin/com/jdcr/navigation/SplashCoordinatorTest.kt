@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.jdcr.navigation

import androidx.lifecycle.viewModelScope
import com.jdcr.navigation.common.splash.SplashCoordinator
import com.jdcr.navigation.common.splash.SplashUiInitializer
import com.jdcr.navigation.common.splash.SplashUiState
import com.jdcr.navigation.route.BaseAppRoute
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

class SplashCoordinatorTest {
    private object Home : BaseAppRoute

    @Test fun eitherFormOfCancellationAllowsOneRetryAndSuccessIsFinal() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var attempts = 0
            val cancel = CancellationException("interrupted")
            val failure = IllegalStateException("unavailable")
            val splash = SplashCoordinator(object : SplashUiInitializer {
                override suspend fun initialize(): Result<BaseAppRoute> = when (++attempts) {
                    1 -> throw cancel
                    2 -> Result.failure(cancel)
                    3 -> Result.failure(failure)
                    else -> Result.success(Home)
                }
            })
            runCurrent()
            for (cause in listOf(cancel, cancel, failure)) {
                assertSame(cause, assertIs<SplashUiState.Failed>(splash.state.value).throwable)
                splash.retry()
                splash.retry()
                assertSame(SplashUiState.Initializing, splash.state.value)
                runCurrent()
            }
            splash.retry()
            runCurrent()
            assertEquals(SplashUiState.Completed(Home), splash.state.value)
            assertEquals(4, attempts)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test fun leavingPageCancelsWithoutPublishingFailure() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var cleanup = false
            val splash = SplashCoordinator(object : SplashUiInitializer {
                override suspend fun initialize(): Result<BaseAppRoute> {
                    try {
                        awaitCancellation()
                    } finally {
                        cleanup = true
                    }
                }
            })
            runCurrent()
            splash.viewModelScope.cancel()
            runCurrent()
            assertTrue(cleanup)
            assertSame(SplashUiState.Initializing, splash.state.value)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
