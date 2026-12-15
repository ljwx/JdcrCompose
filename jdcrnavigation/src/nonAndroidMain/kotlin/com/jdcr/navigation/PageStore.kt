package com.jdcr.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider

@Composable
internal actual fun rememberPageStoreDecorator(): NavEntryDecorator<NavKey> {
    val stores = rememberViewModelStoreProvider()
    return remember(stores) {
        NavEntryDecorator(onPop = stores::clearKey) { entry ->
            val owner = rememberViewModelStoreOwner(entry.contentKey, stores)
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { entry.Content() }
        }
    }
}
