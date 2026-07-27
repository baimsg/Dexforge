package com.baimsg.ui.tutorial.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.baimsg.ui.navigation.Navigator
import com.baimsg.ui.navigation.entryScreen
import com.baimsg.ui.tutorial.TutorialUiRoot
import kotlinx.serialization.Serializable

/**
 * Create by Baimsg on 2025/11/16
 *
 */
@Serializable
public data object TutorialNevKey : NavKey

internal fun EntryProviderScope<NavKey>.tutorialEntry(navigator: Navigator) {
    entryScreen<TutorialNevKey>() {
        TutorialUiRoot(onComplete = navigator::goBack)
    }
}