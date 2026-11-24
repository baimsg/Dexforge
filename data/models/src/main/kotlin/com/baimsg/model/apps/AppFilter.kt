package com.baimsg.model.apps

import com.baimsg.type.AppType
import com.baimsg.type.SortBy
import com.baimsg.type.SortOrder
import kotlinx.serialization.Serializable

/**
 * Create by Baimsg on 2025/12/12
 *
 */
@Serializable
public data class AppFilter(
    val sortOrder: SortOrder = SortOrder.Descending,
    val sortBy: SortBy = SortBy.DateAdded,
    val appTypes: Set<AppType> = setOf(AppType.User),
)
