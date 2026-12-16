@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.jdcr.jdcrmultistate

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import kotlin.test.Test
import kotlin.test.assertEquals

class MultiStateDefaultsTest {
    @Test
    fun eachSlotInheritsIndependentlyAndRestoresTheParentWhenOverrideIsRemoved() {
        val selected = mutableStateOf(MultiState.Empty)
        val usePage = mutableStateOf(true)
        val useAlternate = mutableStateOf(false)
        var rendered = ""
        var sibling = ""
        fun page(id: String): MultiStatePage = {
            SideEffect { rendered = id }
        }
        val scene = ImageComposeScene(240, 160) {
            ProvideMultiStateDefaults(
                loading = page("loading"),
                content = page("content"),
                empty = { SideEffect { sibling = "global empty" } },
                offline = page(if (useAlternate.value) "alternate" else "offline"),
                error = page("error"),
                extra = page("extra"),
                custom = page("custom"),
            ) {
                ProvideMultiStateDefaults(empty = page("feature empty")) {
                    JdcrMultiState(
                        selected.value,
                        empty = if (usePage.value) page("page empty") else null,
                    )
                }
                JdcrMultiState(MultiState.Empty)
            }
        }
        try {
            fun checkPage(state: MultiState, expected: String) {
                selected.value = state
                scene.render().close()
                assertEquals(expected, rendered)
                assertEquals("global empty", sibling)
            }
            checkPage(MultiState.Empty, "page empty")
            usePage.value = false
            checkPage(MultiState.Empty, "feature empty")
            for (state in MultiState.entries - MultiState.Empty) {
                checkPage(state, state.name.lowercase())
            }
            useAlternate.value = true
            checkPage(MultiState.Offline, "alternate")
        } finally {
            scene.close()
        }
    }

    @Test
    fun sharedPageUsesOnlyTheClickedContainersCurrentCallback() {
        val calls = mutableListOf<String>()
        val updated = mutableStateOf(false)
        val scene = ImageComposeScene(240, 160) {
            ProvideMultiStateDefaults(offline = {
                Box(Modifier.fillMaxSize().clickable(onClick = checkNotNull(action)))
            }) {
                Row(Modifier.fillMaxSize()) {
                    val id = if (updated.value) "new" else "old"
                    JdcrMultiState(MultiState.Offline, Modifier.weight(1f), onAction = { calls.add("$id $it") })
                    JdcrMultiState(MultiState.Offline, Modifier.weight(1f), onAction = { calls.add("right $it") })
                }
            }
        }
        try {
            scene.render().close()
            assertEquals(emptyList(), calls)
            scene.tap(60f)
            updated.value = true
            scene.render().close()
            scene.tap(180f)
            scene.tap(60f)
            assertEquals(listOf("old Offline", "right Offline", "new Offline"), calls)
        } finally {
            scene.close()
        }
    }

    @Test
    fun retryAndBusinessActionAreIndependentInEveryState() {
        val current = mutableStateOf(MultiState.Content)
        val enabled = mutableStateOf(true)
        var retries = 0
        val actions = mutableListOf<MultiState>()
        val page: MultiStatePage = {
            Row(Modifier.fillMaxSize()) {
                retry?.let { Box(Modifier.weight(1f).fillMaxSize().clickable(onClick = it)) }
                action?.let { Box(Modifier.weight(1f).fillMaxSize().clickable(onClick = it)) }
            }
        }
        val scene = ImageComposeScene(240, 160) {
            ProvideMultiStateDefaults(
                loading = page,
                content = page,
                empty = page,
                error = page,
                offline = page,
                extra = page,
                custom = page,
            ) {
                JdcrMultiState(
                    state = current.value,
                    onRetry = if (enabled.value) ({ retries++ }) else null,
                    onAction = if (enabled.value) ({ actions.add(it) }) else null,
                )
            }
        }
        try {
            for ((index, state) in MultiState.entries.withIndex()) {
                current.value = state
                scene.render().close()
                scene.tap(60f)
                assertEquals(index + 1, retries)
                assertEquals(index, actions.size)
                scene.tap(180f)
                assertEquals(index + 1, retries)
                assertEquals(MultiState.entries.take(index + 1), actions)
            }
            enabled.value = false
            scene.render().close()
            scene.tap(60f)
            scene.tap(180f)
            assertEquals(MultiState.entries.size, retries)
            assertEquals(MultiState.entries.toList(), actions)
        } finally {
            scene.close()
        }
    }

    @Test
    fun builtInFailuresOfferRetryOnlyWhenBound() {
        val current = mutableStateOf(MultiState.Error)
        val enabled = mutableStateOf(true)
        var retries = 0
        val scene = ImageComposeScene(320, 200) {
            JdcrMultiState(
                current.value,
                Modifier.fillMaxSize(),
                onRetry = if (enabled.value) ({ retries++ }) else null,
                onAction = { error("Retry must not trigger a business action") },
            )
        }
        try {
            for ((index, state) in listOf(MultiState.Error, MultiState.Offline).withIndex()) {
                current.value = state
                enabled.value = true
                scene.render().close()
                scene.tap(160f, 116f)
                assertEquals(index + 1, retries)
                enabled.value = false
                scene.render().close()
                scene.tap(160f, 116f)
                assertEquals(index + 1, retries)
            }
        } finally {
            scene.close()
        }
    }

    private fun ImageComposeScene.tap(x: Float, y: Float = 80f) {
        sendPointerEvent(PointerEventType.Press, Offset(x, y))
        sendPointerEvent(PointerEventType.Release, Offset(x, y))
        render().close()
    }
}
