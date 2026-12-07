package com.sildeag.sound2text.uicommon.viewmodels

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NavigationViewModel(
    initialRoute: String = ""
) {
    private val backStack = ArrayDeque<String>().apply {
        if (initialRoute.isNotBlank()) addLast(initialRoute)
    }
    private val _route = MutableStateFlow(initialRoute)
    val route: StateFlow<String> = _route.asStateFlow()
    private val _canGoBack = MutableStateFlow(false)
    val canGoBack: StateFlow<Boolean> = _canGoBack.asStateFlow()
    /**
     * Switches top-level tabs without building an infinite tab backstack.
     */
    fun selectTab(newRoute: String) {
        if (newRoute.isBlank() || newRoute == _route.value) return
        backStack.clear()
        backStack.addLast(newRoute)
        syncState()
    }
    /**
     * Pushes a sub-route onto the back-stack (enables the Toolbar
    back button).
     */
    fun navigateTo(newRoute: String) {
        if (newRoute.isBlank() || newRoute == _route.value) return
        backStack.addLast(newRoute)
        syncState()
    }
    /**
     * Pops the top route when canGoBack is true.
     */
    fun pop(): Boolean {
        if (backStack.size <= 1) return false
        backStack.removeLast()
        syncState()
        return true
    }
    private fun syncState() {
        _route.value = backStack.lastOrNull().orEmpty()
        _canGoBack.value = backStack.size > 1
    }
}
/*
package com.sildeag.wac2wav.uicommon.viewmodels


import com.sildeag.wac2wav.uicommon.state.NavigationState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
class NavigationViewModel(
    initial: String = "home"
) {
    private val nav = NavigationState(initial)
    private val _route = MutableStateFlow(nav.current)
    val route: StateFlow<String> = _route

    private val _canGoBack = MutableStateFlow(nav.canGoBack)
    val canGoBack: StateFlow<Boolean> = _canGoBack

    private fun updateState() {
        _route.update { nav.current }
        _canGoBack.update { nav.canGoBack }
    }

    fun push(route: String) {
        nav.push(route)
        updateState()
    }

    fun pop() {
        nav.pop()
        updateState()
    }

    fun replace(route: String) {
        nav.replace(route)
        updateState()
    }

    fun reset(route: String) {
        nav.reset(route)
        updateState()
    }

    fun selectTab(route: String) {
        nav.reset(route)
        updateState()
    }
}

 */