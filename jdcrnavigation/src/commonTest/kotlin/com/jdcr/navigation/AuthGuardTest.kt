package com.jdcr.navigation

import com.jdcr.navigation.common.CommonRoute
import com.jdcr.navigation.common.auth.AuthLoginType
import com.jdcr.navigation.common.auth.AuthService
import com.jdcr.navigation.common.auth.AuthSessionState
import com.jdcr.navigation.common.auth.LoginReason
import com.jdcr.navigation.interceptor.AuthNavigationInterceptor
import com.jdcr.navigation.route.BaseAppRoute
import com.jdcr.navigation.route.RequiresLogin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class AuthGuardTest {
    private object Private : BaseAppRoute, RequiresLogin
    private val auth = object : AuthService {
        override val sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Checking)
        override suspend fun login(data: AuthLoginType) = Result.success(Unit)
        override suspend fun logout() = Result.success(Unit)
    }
    private val guard = AuthNavigationInterceptor(auth)

    @Test
    fun pendingRouteWaitsForSession() {
        assertEquals(Private, guard.intercept(Private))
        assertEquals(BackStackGuardResult.Pending, guard.evaluate(Private, auth.sessionState.value))
        assertEquals(BackStackGuardResult.Allow, guard.evaluate(Private, AuthSessionState.Authenticated))
    }

    @Test
    fun restoredRouteAndNewNavigationUseSameLogin() {
        auth.sessionState.value = AuthSessionState.Unauthenticated
        val login = assertIs<CommonRoute.Login>(guard.intercept(Private))
        assertEquals(Private, login.returnTo)
        assertEquals(LoginReason.ProtectedRoute, login.options.reason)
        assertEquals(BackStackGuardResult.ReplaceTop(login), guard.evaluate(Private, auth.sessionState.value))
        assertEquals(login, guard.intercept(login))
    }
}
