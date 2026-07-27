package com.baimsg.data.licenses.store

import com.baimsg.common.ktx.log.logE
import com.baimsg.data.licenses.LicenseItem
import com.baimsg.data.licenses.fetcher.LicensesFetcher
import org.koin.core.annotation.Singleton

@Singleton
internal class LicensesStoreImpl(
    private val fetcher: LicensesFetcher,
) : LicensesStore {
    private var licenses: List<LicenseItem>? = null

    override suspend fun getLicenses(): List<LicenseItem> {
        return licenses ?: try {
            fetcher.invoke()
                .filterNot(Companion::isKmpTargetDependency)
                .also { licenses = it }
        } catch (e: Exception) {
            e.printStackTrace()
            logE("Exception whilst fetching licenses")
            emptyList()
        }
    }

    private companion object {
        val TARGET_SUFFIXES = setOf(
            "iosarm64",
            "iossimulatorarm64",
            "android",
            "jvm",
        )

        fun isKmpTargetDependency(item: LicenseItem): Boolean {
            return TARGET_SUFFIXES.any { suffix ->
                item.artifactId.endsWith(suffix)
            }
        }
    }
}