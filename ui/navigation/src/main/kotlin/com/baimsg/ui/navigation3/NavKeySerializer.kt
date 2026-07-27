package com.baimsg.ui.navigation3

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.baimsg.ui.navigation.Navigator
import kotlinx.serialization.KSerializer
import kotlin.reflect.KClass

/**
 * Create by Baimsg on 2026/6/17
 *
 */
public typealias NavKeyEntry = Pair<KClass<NavKey>, KSerializer<NavKey>>
public typealias ScreenEntryProvider = EntryProviderScope<NavKey>.(Navigator) -> Unit

public val NavKeyEntry.subclass: KClass<NavKey>
    get() = first

public val NavKeyEntry.serializer: KSerializer<NavKey>
    get() = second
