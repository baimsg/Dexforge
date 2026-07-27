package com.baimsg.ui.theme

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.compose.serialization.serializers.SnapshotStateListSerializer
import androidx.savedstate.serialization.SavedStateConfiguration
import com.baimsg.ui.navigation.LocalNavigator
import com.baimsg.ui.navigation.rememberNavigator
import com.baimsg.ui.overlay.ContentWithOverlays
import com.baimsg.ui.sharedelements.PreviewSharedElementTransitionLayout
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.contextual
import kotlinx.serialization.modules.polymorphic

/**
 * Create by Baimsg on 2026/3/17
 *
 */

@Serializable
private data object PreviewNavKey : NavKey

@Composable
public fun DexforgePreviewTheme(
    content: @Composable () -> Unit,
) {

    val navigator =
        rememberNavigator(
            launcherKey = PreviewNavKey,
            topLevelRoutes = setOf(),
            configuration = SavedStateConfiguration {
                serializersModule = SerializersModule {
                    contextual(SnapshotStateListSerializer(PolymorphicSerializer(NavKey::class)))
                    polymorphic(baseClass = NavKey::class) {
                        subclass(
                            subclass = PreviewNavKey::class,
                            serializer = PreviewNavKey.serializer()
                        )
                    }
                }
            }, finishApp = {})

    Surface {
        CompositionLocalProvider(
            LocalDimension provides mediumDimension,
            LocalNavigator provides navigator
        ) {
            PreviewSharedElementTransitionLayout {
                ContentWithOverlays {
                    content()
                }
            }
        }
    }
}