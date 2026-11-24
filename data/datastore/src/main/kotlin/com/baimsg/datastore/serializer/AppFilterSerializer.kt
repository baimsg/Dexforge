package com.baimsg.datastore.serializer

import com.baimsg.model.apps.AppFilter

/**
 * Create by Baimsg on 2025/12/12
 *
 */
internal object AppFilterSerializer : OkioKSerializer<AppFilter>(AppFilter.serializer()) {
    override val fileName: String
        get() = "app_filter.pb"
    override val defaultValue: AppFilter
        get() = AppFilter.DEFAULT
}