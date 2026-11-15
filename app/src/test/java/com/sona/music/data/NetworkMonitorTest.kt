package com.sona.music.data

import android.net.NetworkCapabilities
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 31, 36])
class NetworkMonitorTest {
    @Test fun unvalidatedInternetNetworkStillAllowsRequests() {
        val capabilities = NetworkCapabilities().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)

        assertFalse(capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
        assertTrue(capabilities.hasConfiguredInternet())
    }

    @Test fun networkWithoutInternetCapabilityIsUnavailable() {
        val capabilities = NetworkCapabilities().addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED)

        assertFalse(capabilities.hasConfiguredInternet())
    }
}
