package com.baimsg.dexforge.app

import com.baimsg.common.coroutines.AppCoroutineDispatchers
import com.baimsg.data.user.UserDataSource
import com.baimsg.ui.routing.HomeScreen
import com.baimsg.ui.routing.TutorialEntryPoint
import com.baimsg.ui.routing.TutorialScreen
import com.slack.circuit.runtime.screen.Screen
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@Inject
internal class InitialScreenResolver(
    private val userDataSource: UserDataSource,
    private val dispatchers: AppCoroutineDispatchers
) {
    suspend fun resolve(): Screen = withContext(dispatchers.io) {
        val tutorialCompleted = try {
            userDataSource.doneTutorial.data.first() == true
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Throwable) {
            false
        }

        if (tutorialCompleted) {
            HomeScreen
        } else {
            TutorialScreen(entryPoint = TutorialEntryPoint.FIRST_RUN)
        }
    }
}
