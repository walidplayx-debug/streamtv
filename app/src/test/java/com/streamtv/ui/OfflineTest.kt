package com.streamtv.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The error card tells "no internet on the TV" from "the channel does not answer" (owner, 18 Dec). */
class OfflineTest {
    @Test fun noNetworkIsOffline() = assertTrue(tvOffline(hasInternet = false, validated = false, lookupFailed = false))
    @Test fun onlineIsTheChannel() = assertFalse(tvOffline(hasInternet = true, validated = true, lookupFailed = true))
    @Test fun notOnlineAndNoLookupIsOffline() = assertTrue(tvOffline(hasInternet = true, validated = false, lookupFailed = true))
    // Some networks are never marked online (blocked checks): without a failed lookup that is still the channel.
    @Test fun notMarkedOnlineAloneIsTheChannel() = assertFalse(tvOffline(hasInternet = true, validated = false, lookupFailed = false))
}
