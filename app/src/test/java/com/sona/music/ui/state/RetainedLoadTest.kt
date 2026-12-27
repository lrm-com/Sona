// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.ui.state

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RetainedLoadTest {
    @Test fun successfulEmptyResultIsACacheHit() = runTest {
        val load = RetainedLoad<List<String>>()
        var calls = 0
        repeat(3) { load.load { calls++; emptyList() } }
        assertEquals(1, calls)
        assertTrue(load.snapshot.complete)
        assertEquals(emptyList<String>(), load.snapshot.data)
    }

    @Test fun cancellationRetainsPartialRowsButNotCompletion() = runTest {
        val load = RetainedLoad<List<String>>()
        try {
            load.load { publish -> publish(listOf("page-one")); throw CancellationException("navigate away") }
            fail("cancellation must propagate")
        } catch (_: CancellationException) { }
        assertEquals(listOf("page-one"), load.snapshot.data)
        assertEquals(LoadStatus.CANCELLED, load.snapshot.status)
        assertNull(load.snapshot.error)
        load.load { listOf("page-one", "page-two") }
        assertTrue(load.snapshot.complete)
        assertEquals(2, load.snapshot.data!!.size)
    }

    @Test fun failureIsNotCompleteAndRetryCanReplaceWithEmpty() = runTest {
        val load = RetainedLoad<List<String>>()
        load.load { publish -> publish(listOf("first")); error("page two failed") }
        assertFalse(load.snapshot.complete)
        assertEquals(LoadStatus.FAILED, load.snapshot.status)
        assertEquals(listOf("first"), load.snapshot.data)
        assertNull(load.begin()) // explicit retry, not an automatic spinner on every return
        load.invalidate()
        assertEquals(listOf("first"), load.snapshot.data)
        load.load { emptyList() }
        assertTrue(load.snapshot.complete)
        assertTrue(load.snapshot.data!!.isEmpty())
    }

    @Test fun refreshKeepsVisibleDataAndRejectsEveryOldPublication() = runTest {
        val load = RetainedLoad<List<String>>()
        load.load { listOf("cached") }
        load.invalidate()
        val obsolete = load.begin()!!
        load.invalidate()
        val current = load.begin()!!
        assertEquals(listOf("cached"), load.snapshot.data)
        load.publish(obsolete, listOf("stale partial"))
        load.succeed(obsolete, listOf("stale final"))
        load.fail(obsolete, IllegalStateException("stale error"))
        load.cancel(obsolete)
        assertTrue(load.snapshot.loading)
        load.succeed(current, listOf("new"))
        assertEquals(listOf("new"), load.snapshot.data)
        assertNull(load.snapshot.error)
    }

    @Test fun aLateNetworkResponseCannotUndoRefreshOrAccountInvalidation() = runTest {
        val load = RetainedLoad<String>()
        val gate = CompletableDeferred<String>()
        val old = launch { load.load { publish -> val value = gate.await(); publish(value); value } }
        runCurrent()
        load.invalidate(clear = true)
        assertNull(load.snapshot.data)
        load.load { "new account" }
        gate.complete("old account")
        old.join()
        assertEquals("new account", load.snapshot.data)
        assertTrue(load.snapshot.complete)
    }

    @Test fun refreshDoesNotShrinkRetainedListToFirstPageOrMixOldAndNewRows() = runTest {
        val load = RetainedLoad<List<Int>>()
        val original = (1..500).toList()
        load.load { original }
        load.invalidate()
        val token = load.begin()!!
        load.publish(token, (1..100).toList())
        assertEquals(original, load.snapshot.data)
        assertTrue(load.snapshot.loading)
        load.fail(token, IllegalStateException("second page failed"))
        assertEquals(original, load.snapshot.data)
        assertFalse(load.snapshot.complete)
        load.invalidate()
        load.load { emptyList() }
        assertEquals(emptyList<Int>(), load.snapshot.data)
        assertTrue(load.snapshot.complete)
    }

    @Test fun disposeAllowsQuickBackEvenBeforeBlockingClientFinishesCancelling() = runTest {
        val load = RetainedLoad<String>()
        val gate = CompletableDeferred<Unit>()
        val old = launch {
            load.load { publish ->
                withContext(NonCancellable) { gate.await(); publish("late partial"); "late final" }
            }
        }
        runCurrent()
        load.cancelActive() // the page effect's synchronous onDispose
        old.cancel()
        load.load { "quick back result" }
        gate.complete(Unit)
        old.join()
        assertEquals("quick back result", load.snapshot.data)
        assertTrue(load.snapshot.complete)
    }

    @Test fun cancelledTokenCannotWriteAfterAResumedLoad() {
        val load = RetainedLoad<String>()
        val old = load.begin()!!
        load.cancel(old)
        val resumed = load.begin()!!
        load.succeed(resumed, "resumed")
        load.publish(old, "wrong")
        load.succeed(old, "wrong")
        assertEquals("resumed", load.snapshot.data)
    }
}
