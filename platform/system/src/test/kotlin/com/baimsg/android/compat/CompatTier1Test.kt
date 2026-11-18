package com.baimsg.android.compat

import org.junit.Assert.assertNotNull
import org.junit.Test

@Suppress("DEPRECATION")
class CompatTier1Test {

    @Test
    fun testDomainVerificationManagerCompatNotNull() {
        assertNotNull(DomainVerificationManagerCompat)
    }

    @Test
    fun testOverlayManagerCompactNotNull() {
        assertNotNull(OverlayManagerCompact)
        assertNotNull(OverlayManagerCompat)
    }

    @Test
    fun testPackageInfoCompat2NotNull() {
        assertNotNull(PackageInfoOverlayCompat)
        assertNotNull(PackageInfoCompat2)
    }

    @Test
    fun testUsageStatsManagerCompatNotNull() {
        assertNotNull(UsageStatsManagerCompat)
        assertNotNull(UsageStatsManagerCompat.USAGE_STATS_SERVICE_NAME)
    }

    @Test
    fun testConnectivityManagerCompatNotNull() {
        assertNotNull(ConnectivityManagerCompat)
    }
}
