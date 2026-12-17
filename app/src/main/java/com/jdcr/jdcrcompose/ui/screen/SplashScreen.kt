package com.jdcr.jdcrcompose.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.jdcr.jdcrcompose.ui.component.Primary
import com.jdcr.jdcrmultistate.JdcrStateMessage
import com.jdcr.navigation.common.splash.SplashUiState

@Composable
internal fun SplashScreen(state: SplashUiState, onRetry: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.Center) {
            if (state is SplashUiState.Failed) {
                JdcrStateMessage("无法打开小店", detail = state.throwable.message) {
                    Primary("重新尝试", onClick = onRetry)
                }
            } else JdcrStateMessage("日用精选", detail = "正在准备商品", loading = true)
        }
    }
}
