@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.jdcr.navigation

import com.jdcr.navigation.common.auth.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import kotlin.test.*

class LoginCoordinatorTest {
    @Test
    fun cancelledLoginsCanRetryAndSuccessIsFinal() = runTest {
        var attempts = 0
        val failure = IllegalStateException("offline")
        val service = object : AuthService {
            override val sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Unauthenticated)
            override suspend fun logout() = Result.success(Unit)
            override suspend fun login(data: AuthLoginType): Result<Unit> {
                return when (++attempts) {
                    1 -> throw CancellationException()
                    2 -> Result.failure(CancellationException())
                    3 -> Result.failure(failure)
                    else -> {
                        sessionState.value = AuthSessionState.Authenticated
                        Result.success(Unit)
                    }
                }
            }
        }
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val coordinator = LoginMainCoordinator(service)
            fun submit(): AuthLoginState {
                coordinator.login(AuthLoginType.Social("example"))
                coordinator.login(AuthLoginType.Social("duplicate"))
                runCurrent()
                return coordinator.state.value
            }
            assertEquals(AuthLoginState.Idle, submit())
            assertEquals(AuthLoginState.Idle, submit())
            assertEquals(AuthLoginState.Error(failure), submit())
            assertEquals(AuthLoginState.Success, submit())
            assertEquals(AuthLoginState.Success, submit())
            assertEquals(4, attempts)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
