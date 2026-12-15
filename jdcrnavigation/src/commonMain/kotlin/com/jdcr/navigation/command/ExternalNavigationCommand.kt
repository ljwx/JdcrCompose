package com.jdcr.navigation.command

import com.jdcr.navigation.AppNavigator
import com.jdcr.navigation.route.BaseAppRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

internal sealed interface ExternalNavigationCommand {

    data class Navigate(val route: BaseAppRoute, val singleTop: Boolean = true) :
        ExternalNavigationCommand

    data class Replace(val route: BaseAppRoute) : ExternalNavigationCommand

    data class Reset(val route: BaseAppRoute) : ExternalNavigationCommand

    object Back : ExternalNavigationCommand

    data class Pop(val route: BaseAppRoute, val inclusive: Boolean = false) :
        ExternalNavigationCommand

}

class ExternalNavigationDispatcher {
    private val channel = Channel<ExternalNavigationCommand>(Channel.UNLIMITED)
    internal val commands = channel.receiveAsFlow()

    fun navigate(route: BaseAppRoute, singleTop: Boolean = true) {
        channel.trySend(ExternalNavigationCommand.Navigate(route, singleTop))
    }

    fun replace(route: BaseAppRoute) {
        channel.trySend(ExternalNavigationCommand.Replace(route))
    }

    fun reset(route: BaseAppRoute) {
        channel.trySend(ExternalNavigationCommand.Reset(route))
    }

    fun back() {
        channel.trySend(ExternalNavigationCommand.Back)
    }

    fun pop(route: BaseAppRoute, inclusive: Boolean = false) {
        channel.trySend(ExternalNavigationCommand.Pop(route, inclusive))
    }
}


internal fun AppNavigator.dispatch(command: ExternalNavigationCommand) {
    when (command) {
        is ExternalNavigationCommand.Navigate -> navigate(command.route, command.singleTop)
        is ExternalNavigationCommand.Replace -> replace(command.route)
        is ExternalNavigationCommand.Reset -> resetTo(command.route)
        is ExternalNavigationCommand.Pop -> popTo(command.route, command.inclusive)
        ExternalNavigationCommand.Back -> back()
    }
}
