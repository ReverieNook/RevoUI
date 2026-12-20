// SPDX-License-Identifier: GPL-3.0-or-later
package top.reverienook.revo.ui

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SnackbarQueueTest {
    @Test
    fun requestsWaitInOrderAndLateClicksCannotDismissTheNextMessage() = runBlocking {
        withTimeout(2000L) {
            val host = RevoSnackbarHostState()
            val first = async(start = CoroutineStart.UNDISPATCHED) { host.showSnackbar("One", "Undo") }
            val second = async(start = CoroutineStart.UNDISPATCHED) { host.showSnackbar("Two") }
            val entry = assertNotNull(host.current)
            assertEquals("One", entry.message)
            entry.result.complete(RevoSnackbarResult.ActionPerformed)
            assertEquals(RevoSnackbarResult.ActionPerformed, first.await())
            yield()
            assertEquals("Two", host.current?.message)
            assertFalse(entry.dismiss())
            host.dismiss()
            assertEquals(RevoSnackbarResult.Dismissed, second.await())
            assertNull(host.current)
        }
    }

    @Test
    fun cancellingActiveAndWaitingRequestsReleasesTheQueue() = runBlocking {
        withTimeout(2000L) {
            val host = RevoSnackbarHostState()
            val first = async(start = CoroutineStart.UNDISPATCHED) { host.showSnackbar("One") }
            val waiting = async(start = CoroutineStart.UNDISPATCHED) { host.showSnackbar("Two") }
            waiting.cancelAndJoin()
            assertEquals("One", host.current?.message)
            first.cancelAndJoin()
            assertNull(host.current)
            val next = async(start = CoroutineStart.UNDISPATCHED) { host.showSnackbar("Three", durationMillis = -1) }
            assertEquals(0L, host.current?.durationMillis)
            host.dismiss()
            assertEquals(RevoSnackbarResult.Dismissed, next.await())
        }
    }
}
