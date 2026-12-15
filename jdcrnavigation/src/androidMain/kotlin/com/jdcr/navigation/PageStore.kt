package com.jdcr.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator

@Composable
internal actual fun rememberPageStoreDecorator(): NavEntryDecorator<NavKey> =
    rememberViewModelStoreNavEntryDecorator()
