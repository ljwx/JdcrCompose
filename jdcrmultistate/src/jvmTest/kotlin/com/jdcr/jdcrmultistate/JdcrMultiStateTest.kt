@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.jdcr.jdcrmultistate

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import kotlin.test.Test
import kotlin.test.assertEquals

class JdcrMultiStateTest {
    @Test
    fun allTransitionsKeepOnlyTheSelectedPageActiveAndClickable() {
        val selected = mutableStateOf(MultiState.Loading)
        val active = mutableListOf<MultiState>()
        val clicks = mutableListOf<MultiState>()
        var mounts = 0

        @Composable
        fun Page(id: MultiState) {
            DisposableEffect(Unit) {
                mounts++
                active.add(id)
                onDispose { active.remove(id) }
            }
            Box(Modifier.fillMaxSize().clickable { clicks.add(id) })
        }

        val scene = ImageComposeScene(200, 120) {
            JdcrMultiState(
                state = selected.value,
                modifier = Modifier.fillMaxSize(),
                loading = { Page(MultiState.Loading) },
                content = { Page(MultiState.Content) },
                empty = { Page(MultiState.Empty) },
                error = { Page(MultiState.Error) },
                offline = { Page(MultiState.Offline) },
                extra = { Page(MultiState.Extra) },
                custom = { Page(MultiState.Custom) },
            )
        }
        try {
            for (from in MultiState.entries) {
                for (to in MultiState.entries) {
                    selected.value = from
                    scene.render().close()
                    assertEquals(listOf(from), active)
                    val previous = mounts
                    selected.value = to
                    scene.render().close()
                    assertEquals(listOf(to), active, "$from → $to")
                    assertEquals(previous + if (from == to) 0 else 1, mounts)
                    assertEquals(emptyList(), clicks)
                    scene.sendPointerEvent(PointerEventType.Press, Offset(100f, 60f))
                    scene.sendPointerEvent(PointerEventType.Release, Offset(100f, 60f))
                    scene.render().close()
                    assertEquals(listOf(to), clicks, "$from → $to")
                    clicks.clear()
                }
            }
        } finally {
            scene.close()
        }
        assertEquals(emptyList(), active)
    }

    @Test
    fun twoStatesUsingTheSameComposableHaveIndependentLifetimes() {
        val selected = mutableStateOf(MultiState.Extra)
        var mounts = 0
        var disposals = 0
        val shared: MultiStatePage = {
            DisposableEffect(Unit) {
                mounts++
                onDispose { disposals++ }
            }
        }
        val scene = ImageComposeScene(200, 120) {
            JdcrMultiState(selected.value, extra = shared, custom = shared) {}
        }
        try {
            scene.render().close()
            selected.value = MultiState.Custom
            scene.render().close()
            assertEquals(2, mounts)
            assertEquals(1, disposals)
        } finally {
            scene.close()
        }
        assertEquals(2, disposals)
    }

    @Test
    fun defaultPlaceholdersDoNotComposeContent() {
        val selected = mutableStateOf(MultiState.Loading)
        var visible = false
        val scene = ImageComposeScene(320, 180) {
            JdcrMultiState(selected.value) {
                DisposableEffect(Unit) {
                    visible = true
                    onDispose { visible = false }
                }
                JdcrStateMessage("Content", detail = "Details")
            }
        }
        try {
            for (state in MultiState.entries) {
                selected.value = state
                scene.render().close()
                assertEquals(state == MultiState.Content, visible, state.name)
            }
        } finally {
            scene.close()
        }
    }
}
