package com.tecnotactil.smartwms.outbox

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.SystemClock
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Watches default network and enqueues a one-shot outbox drain when connectivity
 * is restored after a period offline.
 *
 * Complements:
 * - in-process [com.tecnotactil.smartwms.infrastructure.db.OutboxSyncScheduler] (foreground)
 * - periodic WorkManager (15 min)
 *
 * Debounces rapid flaps so a single restore does not flood WorkManager.
 */
class OutboxNetworkMonitor(
    context: Context,
    private val onNetworkRestored: (Context) -> Unit = { OutboxWorkScheduler.enqueueOnce(it) },
) {
    private val appContext = context.applicationContext
    private val connectivity =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val registered = AtomicBoolean(false)
    private val wasOffline = AtomicBoolean(!isCurrentlyConnected())
    private val lastEnqueueElapsedMs = AtomicLong(0L)

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val offline = wasOffline.getAndSet(false)
            if (!offline) return
            val now = SystemClock.elapsedRealtime()
            val previous = lastEnqueueElapsedMs.get()
            if (now - previous < MIN_ENQUEUE_GAP_MS) return
            if (!lastEnqueueElapsedMs.compareAndSet(previous, now)) return
            onNetworkRestored(appContext)
        }

        override fun onLost(network: Network) {
            // Mark offline only when no other validated network remains.
            if (!isCurrentlyConnected()) {
                wasOffline.set(true)
            }
        }
    }

    fun start() {
        if (!registered.compareAndSet(false, true)) return
        wasOffline.set(!isCurrentlyConnected())
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivity.registerNetworkCallback(request, callback)
    }

    fun stop() {
        if (!registered.compareAndSet(true, false)) return
        runCatching { connectivity.unregisterNetworkCallback(callback) }
    }

    private fun isCurrentlyConnected(): Boolean {
        val network = connectivity.activeNetwork ?: return false
        val caps = connectivity.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    companion object {
        /** Ignore connectivity flaps closer than 5s. */
        const val MIN_ENQUEUE_GAP_MS = 5_000L
    }
}
