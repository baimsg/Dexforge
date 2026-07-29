package com.baimsg.dexforge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.baimsg.dexforge.app.AppGraph
import com.baimsg.ui.tutorial.screen.TutorialScreen
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.navstack.rememberSaveableNavStack
import com.slack.circuit.foundation.rememberCircuitNavigator

class MainActivity : ComponentActivity() {
    private val appGraph: AppGraph by lazy {
        (application as DexforgeApplication).appGraph
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CircuitCompositionLocals(appGraph.circuit) {
                val navStack = rememberSaveableNavStack(root = TutorialScreen)
                val navigator = rememberCircuitNavigator(navStack = navStack) { finish() }
                NavigableCircuitContent(
                    navigator = navigator,
                    navStack = navStack,
                )
            }
        }
    }
}
