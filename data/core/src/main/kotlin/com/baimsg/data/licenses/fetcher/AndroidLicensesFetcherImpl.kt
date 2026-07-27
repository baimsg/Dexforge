package com.baimsg.data.licenses.fetcher

import android.app.Application
import com.baimsg.common.coroutines.AppCoroutineDispatchers
import com.baimsg.data.licenses.LicenseItem
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton
internal class AndroidLicensesFetcherImpl(
    private val application: Application,
    @Provided
    private val dispatchers: AppCoroutineDispatchers,
    @Provided
    private val json: Json
) : LicensesFetcher {
    @ExperimentalSerializationApi
    override suspend fun invoke(): List<LicenseItem> = withContext(dispatchers.io) {
        json.decodeFromString(application.assets.open("artifacts.json").bufferedReader().readText())
    }
}
