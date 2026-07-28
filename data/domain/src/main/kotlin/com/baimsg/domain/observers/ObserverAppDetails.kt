package com.baimsg.domain.observers

import com.baimsg.data.apps.AppDataRepository
import com.baimsg.domain.SubjectInteractor
import com.baimsg.model.AppInfo
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

/**
 * Create by Baimsg on 2025/3/10
 *
 */
@Inject
public class ObserverAppDetails(
    private val appDataRepository: AppDataRepository
) : SubjectInteractor<ObserverAppDetails.Prams, AppInfo?>() {

    override fun createObservable(params: Prams): Flow<AppInfo?> =
        appDataRepository.getApp(packageName = params.packageName)

    public data class Prams(val packageName: String)
}