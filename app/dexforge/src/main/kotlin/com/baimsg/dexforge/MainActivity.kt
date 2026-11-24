package com.baimsg.dexforge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import coil3.compose.setSingletonImageLoaderFactory
import com.baimsg.dexforge.app.AppGraph
import com.baimsg.ui.theme.DexforgeTheme
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.navstack.rememberSaveableNavStack
import com.slack.circuit.foundation.rememberCircuitNavigator
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val appGraph: AppGraph by lazy {
        (application as DexforgeApplication).appGraph
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        var waitingForInitialScreen = true
        splashScreen.setKeepOnScreenCondition { waitingForInitialScreen }

        lifecycleScope.launch {
            val initialScreen = appGraph.initialScreenResolver.resolve()

            setContent {
                setSingletonImageLoaderFactory { appGraph.imageLoader }

                val theme by appGraph.themeDataSource.collectAsState()

                DexforgeTheme(theme = theme) {

                    CircuitCompositionLocals(appGraph.circuit) {
                        val navStack = rememberSaveableNavStack(root = initialScreen)
                        val navigator = rememberCircuitNavigator(
                            navStack = navStack,
                            onRootPop = { finish() },
                            enableBackHandler = true,
                        )

                        NavigableCircuitContent(
                            navigator = navigator,
                            navStack = navStack,
                        )
                    }
                }
            }

            waitingForInitialScreen = false
        }
    }
}
