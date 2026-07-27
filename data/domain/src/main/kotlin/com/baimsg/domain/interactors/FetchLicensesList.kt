package com.baimsg.domain.interactors

import com.baimsg.data.licenses.LicenseItem
import com.baimsg.data.licenses.store.LicensesStore
import com.baimsg.domain.Interactor
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

/**
 * Create by Baimsg on 2025/1/4
 *
 */
@Factory
public class FetchLicensesList(
    @Provided
    private val licensesStore: LicensesStore,
) : Interactor<Unit, List<LicenseItem>>() {

    override suspend fun doWork(params: Unit): List<LicenseItem> {
        return licensesStore.getLicenses()
    }
}
