package com.jdcr.jdcrcompose.navigation

import com.jdcr.navigation.common.splash.SplashUiInitializer
import com.jdcr.navigation.route.BaseAppRoute
import kotlinx.coroutines.delay

class DemoSplashInitializer : SplashUiInitializer {
    private var fail = false

    fun failNext() { fail = true }

    override suspend fun initialize(): Result<BaseAppRoute> {
        delay(550)
        if (fail) {
            fail = false
            return Result.failure(IllegalStateException("无法读取商品目录"))
        }
        return Result.success(DemoRoute.Home)
    }
}
