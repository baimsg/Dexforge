package com.baimsg.ui.apps.home.strings

import com.baimsg.common.strings.Lang
import com.baimsg.common.strings.Strings
import com.baimsg.common.strings.StringsBindings

internal sealed class HomeStrings : Strings<HomeStrings>(Bindings) {
    data object TabDashboard : HomeStrings()
    data object TabApps : HomeStrings()
    data object TabTasks : HomeStrings()

    private data object Bindings : StringsBindings<HomeStrings>(
        Lang.SIMPLIFIED_CHINESE to { item, _ ->
            when (item) {
                TabDashboard -> "控制台"
                TabApps -> "应用"
                TabTasks -> "任务"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                TabDashboard -> "控制台"
                TabApps -> "應用"
                TabTasks -> "任務"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                TabDashboard -> "Dashboard"
                TabApps -> "Apps"
                TabTasks -> "Tasks"
            }
        },
    )
}
