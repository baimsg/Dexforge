@file:Suppress("unused")

package com.baimsg.ui.tutorial.di

import com.baimsg.ui.navigation.asEntry
import com.baimsg.ui.navigation3.NavKeyEntry
import com.baimsg.ui.navigation3.ScreenEntryProvider
import com.baimsg.ui.tutorial.navigation.TutorialNevKey
import com.baimsg.ui.tutorial.navigation.tutorialEntry
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ElementsIntoSet
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

/**
 * Create by Baimsg on 2026/1/30
 *
 */
@BindingContainer
public object TutorialBindings {

    @Provides
    @ElementsIntoSet
    internal fun provideTutorialNavKeys(): Set<NavKeyEntry> =
        setOf(TutorialNevKey.serializer().asEntry())

    @Provides
    @IntoSet
    internal fun provideTutorialEntryProvider(): ScreenEntryProvider = { navigator ->
        tutorialEntry(navigator)
    }
}
