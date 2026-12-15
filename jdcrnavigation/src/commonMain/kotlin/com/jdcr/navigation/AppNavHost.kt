package com.jdcr.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.jdcr.navigation.command.dispatch
import com.jdcr.navigation.command.ExternalNavigationDispatcher
import com.jdcr.navigation.interceptor.NavigationInterceptor
import com.jdcr.navigation.interceptor.RouteGuard
import com.jdcr.navigation.route.BaseAppRoute

typealias DestinationRegistry =
        EntryProviderScope<NavKey>.(AppNavigator) -> Unit

typealias AppNavTransitionSpec =
        AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform

typealias AppNavPredictivePopTransitionSpec =
        AnimatedContentTransitionScope<Scene<NavKey>>.(Int) -> ContentTransform

@Composable
fun AppNavHost(
    startRoute: BaseAppRoute,
    savedStateConfiguration: SavedStateConfiguration,
    externalDispatcher: ExternalNavigationDispatcher? = null,
    interceptors: List<NavigationInterceptor> = emptyList(),
    backStackGuard: BackStackGuard = {
        BackStackGuardResult.Allow
    },
    guardPlaceholder: @Composable () -> Unit = {},
    // 普通前进：新页面从右侧进入
    transitionSpec: AppNavTransitionSpec = {
        slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Left,
            animationSpec = tween(300),
        ) togetherWith slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Left,
            animationSpec = tween(300),
        )
    },

    // 普通返回：当前页面向右退出
    popTransitionSpec: AppNavTransitionSpec = {
        slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Right,
            animationSpec = tween(300),
        ) togetherWith slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Right,
            animationSpec = tween(300),
        )
    },

    // 预测返回复用普通返回的完整位移曲线：取消时回到原位，
    // 确认时从当前手势进度继续向右退出，避免切换动画时发生跳变。
    predictivePopTransitionSpec: AppNavPredictivePopTransitionSpec = { _ ->
        popTransitionSpec(this)
    },
    transitionPolicy: AppNavTransitionPolicy? = null,
    destinations: DestinationRegistry,
) {

    val backStack = rememberNavBackStack(savedStateConfiguration, startRoute)
    val navigator = remember(backStack, interceptors) {
        DefaultAppNavigator(
            backStack = backStack,
            interceptors = interceptors,
        )
    }
    val guardResult = evaluateGuards(backStackGuard(backStack), backStack.lastOrNull(), interceptors)
    LaunchedEffect(guardResult, navigator) {
        when (val result = guardResult) {
            is BackStackGuardResult.Reset -> navigator.resetTo(result.route)
            is BackStackGuardResult.ReplaceTop -> navigator.replace(result.route)
            BackStackGuardResult.Allow, BackStackGuardResult.Pending -> Unit
        }
    }

    LaunchedEffect(externalDispatcher, navigator) {
        externalDispatcher?.commands?.collect(navigator::dispatch)
    }

    CompositionLocalProvider(
        LocalAppNavigator provides navigator,
    ) {
        val entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
            rememberPageStoreDecorator(),
        )

        val provider = remember(destinations, navigator, transitionPolicy != null) {
            val destinationProvider = entryProvider<NavKey> {
                destinations(navigator)
            }
            return@remember { key: NavKey ->
                val entry = destinationProvider(key)
                val route = key as? BaseAppRoute
                if (transitionPolicy == null || route == null) entry else entry.withRouteMetadata(route)
            }
        }

        val entries = rememberDecoratedNavEntries(
            backStack = backStack,
            entryDecorators = entryDecorators,
            entryProvider = provider,
        )
        if (guardResult != BackStackGuardResult.Allow) {
            guardPlaceholder()
            return@CompositionLocalProvider
        }

        NavDisplay(
            entries = entries,
            onBack = navigator::back,
            transitionSpec = {
                resolveAnimation(transitionPolicy)?.let { contentTransform(it, isPop = false) }
                    ?: transitionSpec(this)
            },
            popTransitionSpec = {
                resolveAnimation(transitionPolicy)?.let { contentTransform(it, isPop = true) }
                    ?: popTransitionSpec(this)
            },
            predictivePopTransitionSpec = { edge ->
                resolveAnimation(transitionPolicy)?.let { contentTransform(it, isPop = true) }
                    ?: predictivePopTransitionSpec(this, edge)
            },
        )
    }
}

@Composable
private fun evaluateGuards(
    appResult: BackStackGuardResult,
    top: NavKey?,
    interceptors: List<NavigationInterceptor>,
): BackStackGuardResult {
    if (appResult != BackStackGuardResult.Allow || top !is BaseAppRoute) return appResult
    for (interceptor in interceptors) {
        if (interceptor !is RouteGuard) continue
        val result = androidx.compose.runtime.key(interceptor) { interceptor.guard(top) }
        if (result != BackStackGuardResult.Allow) return result
    }
    return BackStackGuardResult.Allow
}

@Composable
internal expect fun rememberPageStoreDecorator(): NavEntryDecorator<NavKey>

sealed interface BackStackGuardResult {
    data object Allow : BackStackGuardResult
    data object Pending : BackStackGuardResult
    data class Reset(val route: BaseAppRoute) : BackStackGuardResult
    data class ReplaceTop(val route: BaseAppRoute) : BackStackGuardResult
}

typealias BackStackGuard = (backStack: List<NavKey>) -> BackStackGuardResult

private const val ROUTE_METADATA_KEY = "com.jdcr.navigation.route"

private fun NavEntry<NavKey>.withRouteMetadata(route: BaseAppRoute): NavEntry<NavKey> {
    val originalEntry = this
    return NavEntry(
        key = route,
        contentKey = contentKey,
        metadata = metadata + (ROUTE_METADATA_KEY to route),
    ) {
        originalEntry.Content()
    }
}

private fun AnimatedContentTransitionScope<Scene<NavKey>>.resolveAnimation(
    policy: AppNavTransitionPolicy?,
): AppNavAnimation? {
    if (policy == null) return null
    val fromRoute = initialState.route ?: return null
    val toRoute = targetState.route ?: return null
    return policy.resolve(fromRoute, toRoute)
}

private val Scene<NavKey>.route: BaseAppRoute?
    get() = entries.lastOrNull()
        ?.metadata
        ?.get(ROUTE_METADATA_KEY) as? BaseAppRoute
