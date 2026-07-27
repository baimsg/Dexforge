@file:Suppress("unused")

package com.baimsg.ui.tutorial.di

import com.baimsg.ui.navigation.asEntry
import com.baimsg.ui.navigation3.NavKeyEntry
import com.baimsg.ui.navigation3.ScreenEntryProvider
import com.baimsg.ui.tutorial.navigation.TutorialNevKey
import com.baimsg.ui.tutorial.navigation.tutorialEntry
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Qualifier
import org.koin.core.annotation.Singleton

/**
 * Create by Baimsg on 2026/1/30
 *
 */
@Module
@Configuration("feature")
@ComponentScan("com.baimsg.ui.tutorial")
internal object TutorialModule {

    @Singleton
    @Qualifier(TutorialNevKey::class)
    fun provideTutorialNavKeySubclassMap(): Set<NavKeyEntry> =
        setOf(TutorialNevKey.serializer().asEntry())

    @Singleton
    @Qualifier(TutorialNevKey::class)
    fun provideTutorialNavKeyEntry(): ScreenEntryProvider = { navigator ->
        tutorialEntry(navigator)
    }
}
