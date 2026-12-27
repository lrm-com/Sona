// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 lrm-com

package com.sona.music.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkMonitorTest {
    @Test fun unvalidatedInternetNetworkStillAllowsRequests() {
        // INTERNET can be present while Android's connectivity probe has not validated the route.
        assertTrue(networkSupportsInternetRequests(hasInternetCapability = true))
    }

    @Test fun networkWithoutInternetCapabilityIsUnavailable() {
        assertFalse(networkSupportsInternetRequests(hasInternetCapability = false))
    }
}
