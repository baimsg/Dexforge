package com.baimsg.data.licenses.fetcher

import com.baimsg.data.licenses.LicenseItem


public interface LicensesFetcher {
    public suspend operator fun invoke(): List<LicenseItem>
}
