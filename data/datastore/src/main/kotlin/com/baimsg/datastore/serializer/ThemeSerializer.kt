package com.baimsg.datastore.serializer

import com.baimsg.model.theme.Theme

/**
 * Create by Baimsg on 2025/11/24
 *
 */
internal object ThemeSerializer : OkioKSerializer<Theme>(Theme.serializer()) {
    override val fileName: String
        get() = "theme.pb"
    override val defaultValue: Theme
        get() = Theme.Default
}