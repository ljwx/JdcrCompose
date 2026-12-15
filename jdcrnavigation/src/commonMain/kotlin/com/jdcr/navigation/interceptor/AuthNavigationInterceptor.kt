package com.jdcr.navigation.interceptor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import com.jdcr.navigation.BackStackGuardResult
import com.jdcr.navigation.route.BaseAppRoute
import com.jdcr.navigation.common.CommonRoute
import com.jdcr.navigation.common.auth.AuthService
import com.jdcr.navigation.common.auth.AuthSessionState
import com.jdcr.navigation.common.auth.LoginOptions
import com.jdcr.navigation.common.auth.LoginReason
import com.jdcr.navigation.route.RequiresLogin

class AuthNavigationInterceptor(
    private val authService: AuthService,
    private val loginOptions: (BaseAppRoute) -> LoginOptions = {
        LoginOptions(reason = LoginReason.ProtectedRoute)
    },
) : RouteGuard {
    override fun intercept(route: BaseAppRoute): BaseAppRoute =
        if (route is RequiresLogin && authService.sessionState.value == AuthSessionState.Unauthenticated) {
            login(route)
        } else route

    @Composable
    override fun guard(route: BaseAppRoute): BackStackGuardResult {
        if (route !is RequiresLogin) return BackStackGuardResult.Allow
        return evaluate(route, authService.sessionState.collectAsState().value)
    }

    internal fun evaluate(route: BaseAppRoute, session: AuthSessionState): BackStackGuardResult =
        when (session) {
            AuthSessionState.Checking -> BackStackGuardResult.Pending
            AuthSessionState.Authenticated -> BackStackGuardResult.Allow
            AuthSessionState.Unauthenticated -> BackStackGuardResult.ReplaceTop(login(route))
        }

    private fun login(route: BaseAppRoute) = CommonRoute.Login(
        returnTo = route,
        options = loginOptions(route).copy(reason = LoginReason.ProtectedRoute),
    )
}
