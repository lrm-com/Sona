// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Process-wide best-effort internet reachability; request failures remain authoritative. */
class NetworkMonitor(context: Context) {
    private val manager = context.applicationContext.getSystemService(ConnectivityManager::class.java)
    private val mutableOnline = MutableStateFlow(readOnline())
    val online: StateFlow<Boolean> = mutableOnline.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refresh()
        override fun onLost(network: Network) = refresh()
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) = refresh()
    }

    init {
        runCatching { manager.registerDefaultNetworkCallback(callback) }
        refresh()
    }

    fun close() {
        runCatching { manager.unregisterNetworkCallback(callback) }
    }

    private fun refresh() {
        mutableOnline.value = readOnline()
    }

    private fun readOnline(): Boolean {
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        // VALIDATED is only Android's latest probe result. Treating a pending/failed probe as
        // offline blocks requests on captive portals, VPNs and some newly connected networks.
        // INTERNET means the network is configured for internet access; actual API failures are
        // handled by the request layer instead of being guessed from this capability.
        return networkSupportsInternetRequests(
            hasInternetCapability = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
        )
    }
}

internal fun networkSupportsInternetRequests(hasInternetCapability: Boolean): Boolean = hasInternetCapability
