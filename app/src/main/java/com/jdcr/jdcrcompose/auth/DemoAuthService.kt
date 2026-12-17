package com.jdcr.jdcrcompose.auth

import com.jdcr.navigation.common.auth.AuthLoginType
import com.jdcr.navigation.common.auth.AuthService
import com.jdcr.navigation.common.auth.AuthSessionState
import com.jdcr.navigation.common.auth.LoginReason
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DemoAuthService : AuthService {
    private val mutableSessionState =
        MutableStateFlow<AuthSessionState>(AuthSessionState.Checking)

    override val sessionState: StateFlow<AuthSessionState> =
        mutableSessionState.asStateFlow()

    private val mutableUnauthenticatedReason =
        MutableStateFlow(LoginReason.UserInitiated)

    val unauthenticatedReason: StateFlow<LoginReason> =
        mutableUnauthenticatedReason.asStateFlow()

    suspend fun restoreSession() {
        if (mutableSessionState.value !is AuthSessionState.Checking) return

        delay(300)
        mutableUnauthenticatedReason.value = LoginReason.UserInitiated
        mutableSessionState.value = AuthSessionState.Unauthenticated
    }

    override suspend fun login(data: AuthLoginType): Result<Unit> {
        delay(LOGIN_DELAY_MILLIS)

        val accepted = when (data) {
            is AuthLoginType.Account -> data.account == DEMO_ACCOUNT && data.password == DEMO_PASSWORD
            is AuthLoginType.SMS -> data.phoneNumber == DEMO_PHONE && data.code == DEMO_CODE
            is AuthLoginType.Social -> data.token == LOCAL_PROFILE
            else -> false
        }

        return if (accepted) {
            mutableSessionState.value = AuthSessionState.Authenticated
            Result.success(Unit)
        } else {
            Result.failure(IllegalArgumentException("演示信息不匹配，请核对后重试"))
        }
    }

    override suspend fun logout(): Result<Unit> {
        mutableUnauthenticatedReason.value = LoginReason.UserInitiated
        mutableSessionState.value = AuthSessionState.Unauthenticated
        return Result.success(Unit)
    }

    fun expireSession() {
        mutableUnauthenticatedReason.value = LoginReason.SessionExpired
        mutableSessionState.value = AuthSessionState.Unauthenticated
    }

    companion object {
        const val DEMO_ACCOUNT = "ljwx"
        const val DEMO_PASSWORD = "123456"
        const val DEMO_PHONE = "10000000000"
        const val DEMO_CODE = "246810"
        const val LOCAL_PROFILE = "local-demo"
        private const val LOGIN_DELAY_MILLIS = 650L
    }
}
