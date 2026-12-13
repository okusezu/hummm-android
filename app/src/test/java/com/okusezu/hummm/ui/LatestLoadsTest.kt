package com.okusezu.hummm.ui

import java.util.concurrent.CountDownLatch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Test

class LatestLoadsTest {
    private val scope = CoroutineScope(Dispatchers.Default)

    /** A slow network call: blocks an IO thread until [gate] opens, then returns [value]. */
    private suspend fun slow(gate: CountDownLatch, value: String) = withContext(Dispatchers.IO) { gate.await(); value }

    @Test fun cancelAllDropsALateResult() = runBlocking {
        val loads = LatestLoads<String>(scope)
        val gate = CountDownLatch(1)
        var written: String? = null
        loads.start("mine") { written = slow(gate, "account A's crates") }
        loads.cancelAll() // signed out while A's crates were still loading
        gate.countDown()
        Thread.sleep(300)
        assertEquals(null, written)
    }

    @Test fun restartKeepsOnlyTheNewestResult() = runBlocking {
        val loads = LatestLoads<String>(scope)
        val old = CountDownLatch(1)
        val written = mutableListOf<String>()
        loads.start("recs") { written += slow(old, "old") }
        loads.start("recs") { written += slow(CountDownLatch(0), "new") }
        Thread.sleep(300)
        old.countDown()
        Thread.sleep(300)
        assertEquals(listOf("new"), written)
    }
}
