package com.jdcr.jdcrpullrefresh

import androidx.compose.animation.core.spring
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlin.test.AfterTest
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.test.Test
import kotlin.coroutines.CoroutineContext

class PullRefreshStateTest {
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Unconfined + ImmediateFrameClock(),
    )

    @AfterTest
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun downwardPullUsesDragRateAndEntersReadyStateAtThreshold() {
        val state = newState()

        assertEquals(200f, state.consumeDownward(200f), 0.001f)
        assertEquals(PullRefreshStatus.ReadyToRefresh, state.status)
        assertEquals(1f, state.progress, 0.001f)
    }

    @Test
    fun customHeaderReflectsDistanceAndActiveRequest() {
        val state = newState(onRefresh = { kotlinx.coroutines.awaitCancellation() })
        val header = PullRefreshHeaderScope(state, Density(1f))
        assertEquals(0f, header.pullDistance.value)
        state.consumeDownward(200f)
        assertEquals(header.triggerDistance, header.pullDistance)
        assertEquals(state.maxPullDistance, header.maxPullDistance)
        assertEquals(1f, header.progress)
        assertEquals(PullRefreshStatus.ReadyToRefresh, header.status)
        state.refresh()
        assertTrue(header.isRefreshing)
        state.finishRefresh()
        assertEquals(PullRefreshStatus.Idle, header.status)
    }

    @Test
    fun configuredDragRateControlsPreThresholdResponsiveness() {
        val state = newState(dragRate = 0.65f)

        state.consumeDownward(100f)

        assertEquals(PullRefreshStatus.Pulling, state.status)
        assertEquals(0.65f, state.progress, 0.001f)
    }

    @Test
    fun pullIsCappedAtMaximumDistance() {
        val state = newState()

        assertEquals(600f, state.consumeDownward(600f), 0.001f)
        assertTrue(state.progress in 1.99f..2f)
        assertEquals(50f, state.consumeDownward(50f), 0.001f)
        assertTrue(state.progress <= 2f)
    }

    @Test
    fun upwardDragFirstClosesHeaderAndReturnsOnlyTheRemainder() {
        val state = newState()
        state.consumeDownward(160f) // 对应 80 像素的可见下拉距离

        assertEquals(-160f, state.consumePreScroll(-200f), 0.001f)
        assertEquals(PullRefreshStatus.Idle, state.status)
        assertEquals(0f, state.progress, 0.001f)
    }

    @Test
    fun resistanceStartsOnlyAfterRefreshThreshold() {
        val state = newState()
        state.updateContainerHeight(1_000f)

        state.consumeDownward(200f)
        assertEquals(1f, state.progress, 0.001f)

        state.consumeDownward(200f)

        assertTrue(state.progress in 1.36f..1.38f)
    }

    @Test
    fun refreshingHeaderCanCollapseWhileRefreshContinues() {
        val refreshGate = CompletableDeferred<Unit>()
        val state = newState(onRefresh = { refreshGate.await() })
        state.consumeDownward(200f)

        state.refresh()
        val consumed = state.consumePreScroll(-80f)

        assertEquals(PullRefreshStatus.Refreshing, state.status)
        assertEquals(-80f, consumed, 0.001f)
        assertTrue(state.progress < 1f)
        refreshGate.complete(Unit)
    }

    @Test
    fun refreshingUpwardFlingIsPassedToContentWhileHeaderCloses() {
        val refreshGate = CompletableDeferred<Unit>()
        val state = newState(onRefresh = { refreshGate.await() })
        state.consumeDownward(200f)
        state.refresh()

        val consumed = state.release(velocityY = -1_000f)

        assertEquals(false, consumed)
        assertEquals(PullRefreshStatus.Refreshing, state.status)
        assertEquals(0f, state.progress, 0.001f)
        refreshGate.complete(Unit)
    }

    @Test
    fun secondPullDuringRefreshOnlyRevealsTheCurrentHeader() {
        val refreshGate = CompletableDeferred<Unit>()
        var refreshCount = 0
        val state = newState(
            onRefresh = {
                refreshCount++
                refreshGate.await()
            },
        )
        state.consumeDownward(200f)
        state.refresh()
        state.consumePreScroll(-200f)

        state.consumeDownward(100f)
        val releaseConsumed = state.release(velocityY = 0f)

        assertTrue(releaseConsumed)
        assertEquals(1, refreshCount)
        assertEquals(PullRefreshStatus.Refreshing, state.status)
        assertEquals(1f, state.progress, 0.001f)
        refreshGate.complete(Unit)
    }

    @Test
    fun refreshingContentCanBeLockedExplicitly() {
        val refreshGate = CompletableDeferred<Unit>()
        val state = newState(
            contentScrollableWhileRefreshing = false,
            onRefresh = { refreshGate.await() },
        )
        state.consumeDownward(200f)
        state.refresh()
        val progressBeforeScroll = state.progress

        val consumed = state.consumePreScroll(-80f)

        assertEquals(-80f, consumed, 0.001f)
        assertEquals(progressBeforeScroll, state.progress, 0.001f)
        refreshGate.complete(Unit)
    }

    @Test
    fun refreshExceptionIsReported() {
        val expected = IllegalStateException("refresh failed")
        var reported: Throwable? = null
        val state = newState(
            onRefresh = { throw expected },
            onRefreshError = { reported = it },
        )

        state.refresh()

        assertSame(expected, reported)
    }

    @Test
    fun cancellationAllowsImmediateRetry() {
        var attempts = 0
        val state = newState(onRefresh = {
            if (++attempts == 1) throw kotlinx.coroutines.CancellationException()
        })
        state.refresh()
        assertEquals(PullRefreshStatus.Idle, state.status)
        state.refresh()
        assertEquals(2, attempts)
    }

    @Test
    fun manualFinishReleasesOnlyTheActiveRefresh() {
        var starts = 0
        val state = newState(onRefresh = {
            starts++
            kotlinx.coroutines.awaitCancellation()
        })
        state.finishRefresh()
        state.refresh()
        state.refresh()
        assertTrue(state.isRefreshing)
        assertEquals(1, starts)
        state.finishRefresh(PullRefreshResult.Failure)
        assertEquals(PullRefreshStatus.Idle, state.status)
        state.refresh()
        assertEquals(2, starts)
        state.finishRefresh()
        assertEquals(PullRefreshStatus.Idle, state.status)
    }

    @Test
    fun twoListsInOneScopeKeepTheirRefreshesIndependent() {
        lateinit var firstCallback: PullRefreshCallbackScope
        val first = newState(onRefresh = {
            firstCallback = this
            kotlinx.coroutines.awaitCancellation()
        })
        val second = newState(onRefresh = { kotlinx.coroutines.awaitCancellation() })
        first.refresh()
        second.refresh()
        first.dispose()
        firstCallback.finish(PullRefreshResult.Failure)
        assertTrue(second.isRefreshing)
        second.finishRefresh()
        assertEquals(PullRefreshStatus.Idle, second.status)
    }

    @Test
    fun lateFinishCannotCompleteNextRequest() {
        val calls = mutableListOf<PullRefreshCallbackScope>()
        val state = newState(onRefresh = {
            calls += this
            kotlinx.coroutines.awaitCancellation()
        })
        state.refresh()
        state.refresh()
        assertEquals(1, calls.size)
        calls.first().finish()
        state.refresh()
        assertEquals(2, calls.size)
        calls.first().finish(PullRefreshResult.Failure)
        assertTrue(state.isRefreshing)
        calls.last().finish()
        assertEquals(PullRefreshStatus.Idle, state.status)
    }

    @Test
    fun disposingCancelsRequestAndIgnoresLateResult() {
        lateinit var callback: PullRefreshCallbackScope
        var cancelled = false
        val state = newState(onRefresh = {
            callback = this
            try { kotlinx.coroutines.awaitCancellation() } finally { cancelled = true }
        })
        state.refresh()
        state.dispose()
        callback.finish()
        assertTrue(cancelled)
        assertEquals(PullRefreshStatus.Idle, state.status)
    }

    @Test
    fun replacedStateCannotStartWorkInTheSurvivingPageScope() {
        var requests = 0
        val old = newState(onRefresh = { requests++ })
        old.dispose()
        old.refresh()
        assertEquals(0, requests)
        assertEquals(PullRefreshStatus.Idle, old.status)

        val current = newState(onRefresh = { requests++ })
        current.refresh()
        assertEquals(1, requests)
    }

    private fun newState(
        triggerPx: Float = 100f,
        maxPullPx: Float = 200f,
        dragRate: Float = 0.5f,
        contentScrollableWhileRefreshing: Boolean = true,
        onRefresh: suspend PullRefreshCallbackScope.() -> Unit = {},
        onRefreshError: (Throwable) -> Unit = {},
    ): PullRefreshState = PullRefreshState(
        onRefresh = onRefresh,
        onRefreshError = onRefreshError,
        scope = scope,
        triggerDistancePx = triggerPx,
        maxPullDistancePx = maxPullPx,
        dragRate = dragRate,
        triggerDistance = with(Density(1f)) { triggerPx.toDp() },
        maxPullDistance = with(Density(1f)) { maxPullPx.toDp() },
        contentScrollableWhileRefreshing = contentScrollableWhileRefreshing,
        finishDelayMillis = 0,
        reboundSpec = spring(),
    )

    private class ImmediateFrameClock : MonotonicFrameClock {
        private var frameTimeNanos = 0L

        override val key: CoroutineContext.Key<*>
            get() = MonotonicFrameClock

        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            frameTimeNanos += 16_000_000L
            return onFrame(frameTimeNanos)
        }
    }
}
