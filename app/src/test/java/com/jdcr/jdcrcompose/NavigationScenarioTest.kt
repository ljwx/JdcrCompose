package com.jdcr.jdcrcompose

import com.jdcr.jdcrcompose.auth.DemoAuthService
import com.jdcr.jdcrcompose.navigation.*
import com.jdcr.navigation.BackStackGuardResult
import com.jdcr.navigation.common.CommonRoute
import com.jdcr.navigation.common.auth.*
import com.jdcr.navigation.interceptor.AuthNavigationInterceptor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class NavigationScenarioTest {
    @Test
    fun protectedDestinationIsPreservedAcrossLoginAndExpiry() = runBlocking {
        val service = DemoAuthService()
        val guard = AuthNavigationInterceptor(service)
        val detail = DemoRoute.ProductDetail(2)
        val stack = listOf(DemoRoute.Home, detail)
        fun decision() = evaluateDemoBackStack(stack, service.sessionState.value, service.unauthenticatedReason.value)

        assertEquals(BackStackGuardResult.Pending, decision())
        service.restoreSession()
        assertEquals(DemoRoute.Home, guard.intercept(DemoRoute.Home))
        val login = guard.intercept(detail) as CommonRoute.Login
        assertEquals(detail, login.returnTo)
        assertEquals(LoginReason.ProtectedRoute, login.options.reason)
        assertTrue(service.login(AuthLoginType.Account("demo", "wrong")).isFailure)
        assertFalse(service.isLoggedIn)
        service.login(AuthLoginType.Social(DemoAuthService.LOCAL_PROFILE)).getOrThrow()
        assertTrue(service.isLoggedIn)
        assertEquals(detail, guard.intercept(detail))
        assertEquals(BackStackGuardResult.Allow, decision())
        service.expireSession()
        assertEquals(BackStackGuardResult.ReplaceTop(detail.toAccountLogin(LoginReason.SessionExpired)), decision())
    }

    @Test
    fun bothFormMethodsCanReopenSavedItemsAfterLogout() = runBlocking {
        val service = DemoAuthService()
        val guard = AuthNavigationInterceptor(service)
        for (method in listOf(
            AuthLoginType.Account(DemoAuthService.DEMO_ACCOUNT, DemoAuthService.DEMO_PASSWORD),
            AuthLoginType.SMS(DemoAuthService.DEMO_PHONE, DemoAuthService.DEMO_CODE),
        )) {
            service.login(method).getOrThrow()
            assertEquals(DemoRoute.Saved, guard.intercept(DemoRoute.Saved))
            service.logout().getOrThrow()
            assertEquals(DemoRoute.Saved, (guard.intercept(DemoRoute.Saved) as CommonRoute.Login).returnTo)
        }
    }

    @Test
    fun retryStartupKeepsHomeAsTheDestination() = runBlocking {
        val startup = DemoSplashInitializer()
        startup.failNext()
        assertTrue(startup.initialize().isFailure)
        assertEquals(DemoRoute.Home, startup.initialize().getOrThrow())
    }
}
