package com.jdcr.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.jdcr.navigation.interceptor.NavigationInterceptor
import com.jdcr.navigation.common.finishLogin
import com.jdcr.navigation.route.BaseAppRoute
import kotlin.test.assertEquals
import kotlin.test.Test
import com.jdcr.navigation.command.ExternalNavigationCommand
import com.jdcr.navigation.command.dispatch

class AppNavigatorTest {

    @Test
    fun `singleTop 不重复添加相同页面`() {
        val backStack = NavBackStack<NavKey>(TestRoute.Root)
        val navigator = DefaultAppNavigator(backStack, emptyList())

        navigator.navigate(TestRoute.Detail)
        navigator.navigate(TestRoute.Detail)

        assertEquals(listOf<NavKey>(TestRoute.Root, TestRoute.Detail), backStack)
    }

    @Test
    fun `包含根页面的 popTo 仍保留根页面`() {
        val backStack = NavBackStack<NavKey>(
            TestRoute.Root,
            TestRoute.Detail,
        )
        val navigator = DefaultAppNavigator(backStack, emptyList())

        navigator.popTo(TestRoute.Root, inclusive = true)

        assertEquals(listOf<NavKey>(TestRoute.Root), backStack)
    }

    @Test
    fun `包含普通页面的 popTo 会移除目标及其后页面`() {
        val backStack = NavBackStack<NavKey>(
            TestRoute.Root,
            TestRoute.Detail,
            TestRoute.Settings,
        )
        val navigator = DefaultAppNavigator(backStack, emptyList())

        navigator.popTo(TestRoute.Detail, inclusive = true)

        assertEquals(listOf<NavKey>(TestRoute.Root), backStack)
    }

    @Test
    fun `导航策略按声明顺序转换目标`() {
        val backStack = NavBackStack<NavKey>(TestRoute.Root)
        val interceptors = listOf(
            intercept(TestRoute.Detail, TestRoute.Settings),
            intercept(TestRoute.Settings, TestRoute.Login),
        )
        val navigator = DefaultAppNavigator(backStack, interceptors)

        navigator.navigate(TestRoute.Detail)

        assertEquals(listOf<NavKey>(TestRoute.Root, TestRoute.Login), backStack)
    }

    @Test
    fun `replace 和 reset 保持预期返回栈`() {
        val backStack = NavBackStack<NavKey>(TestRoute.Root, TestRoute.Detail)
        val navigator = DefaultAppNavigator(backStack, emptyList())

        navigator.replace(TestRoute.Settings)
        assertEquals(listOf<NavKey>(TestRoute.Root, TestRoute.Settings), backStack)

        navigator.resetTo(TestRoute.Login)
        assertEquals(listOf<NavKey>(TestRoute.Login), backStack)
    }

    @Test
    fun externalCommandsShareStackRules() {
        val stack = NavBackStack<NavKey>(TestRoute.Root)
        val navigator = DefaultAppNavigator(stack, emptyList())
        navigator.dispatch(ExternalNavigationCommand.Navigate(TestRoute.Detail))
        navigator.dispatch(ExternalNavigationCommand.Navigate(TestRoute.Detail))
        navigator.dispatch(ExternalNavigationCommand.Replace(TestRoute.Settings))
        assertEquals(listOf<NavKey>(TestRoute.Root, TestRoute.Settings), stack)
        navigator.dispatch(ExternalNavigationCommand.Pop(TestRoute.Login, inclusive = true))
        assertEquals(2, stack.size)
        navigator.dispatch(ExternalNavigationCommand.Reset(TestRoute.Login))
        navigator.dispatch(ExternalNavigationCommand.Back)
        assertEquals(listOf<NavKey>(TestRoute.Login), stack)
    }

    @Test
    fun restoredLoginDiscardsUnknownDestinationAndRetainsValidHistory() {
        val stack = NavBackStack<NavKey>(TestRoute.Settings, TestRoute.Login)
        val navigator = DefaultAppNavigator(stack, emptyList())
        navigator.finishLogin(TestRoute.Detail, TestRoute.Root)
        assertEquals(listOf<NavKey>(TestRoute.Settings, TestRoute.Detail), stack)
        navigator.replace(TestRoute.Login)
        navigator.finishLogin(object : NavKey {}, TestRoute.Root)
        assertEquals(listOf<NavKey>(TestRoute.Root), stack)
        navigator.navigate(TestRoute.Login)
        navigator.finishLogin(null, TestRoute.Root)
        assertEquals(listOf<NavKey>(TestRoute.Root), stack)
    }

    private fun intercept(
        source: BaseAppRoute,
        target: BaseAppRoute,
    ) = object : NavigationInterceptor {
        override fun intercept(route: BaseAppRoute): BaseAppRoute =
            if (route == source) target else route
    }

    private sealed interface TestRoute : BaseAppRoute {
        data object Root : TestRoute
        data object Detail : TestRoute
        data object Settings : TestRoute
        data object Login : TestRoute
    }
}
