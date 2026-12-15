package com.jdcr.navigation.interceptor

import androidx.compose.runtime.Composable
import com.jdcr.navigation.BackStackGuardResult
import com.jdcr.navigation.route.BaseAppRoute

interface NavigationInterceptor {

    fun intercept(route: BaseAppRoute): BaseAppRoute

}

/** 在页面展示前重新检查栈顶，覆盖恢复、返回和异步状态变化。 */
interface RouteGuard : NavigationInterceptor {
    @Composable
    fun guard(route: BaseAppRoute): BackStackGuardResult
}
