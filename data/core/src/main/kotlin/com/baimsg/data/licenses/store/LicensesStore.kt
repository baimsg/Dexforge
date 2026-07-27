package com.baimsg.data.licenses.store

import com.baimsg.data.licenses.LicenseItem


public interface LicensesStore {
    public suspend fun getLicenses(): List<LicenseItem>
}
