package com.baimsg.ui.apps.taskcenter.strings

import com.baimsg.common.strings.Lang
import com.baimsg.common.strings.Strings
import com.baimsg.common.strings.StringsBindings

/**
 * 任务中心 Tab 多语言文案。
 */
internal sealed class TasksStrings : Strings<TasksStrings>(Bindings) {
    data object Title : TasksStrings()
    data object PlaceholderTitle : TasksStrings()
    data object PlaceholderMessage : TasksStrings()

    private data object Bindings : StringsBindings<TasksStrings>(
        Lang.SIMPLIFIED_CHINESE to { item, _ ->
            when (item) {
                Title -> "任务中心"
                PlaceholderTitle -> "任务中心 (预留 Tab)"
                PlaceholderMessage -> "后续将在此汇总运行中任务、历史脱壳记录及产物管理"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                Title -> "任務中心"
                PlaceholderTitle -> "任務中心 (預留 Tab)"
                PlaceholderMessage -> "後續將在此彙總執行中任務、歷史脫殼記錄及產物管理"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                Title -> "Tasks"
                PlaceholderTitle -> "Tasks (coming soon)"
                PlaceholderMessage -> "Running tasks, unpacking history and artifacts will appear here"
            }
        },
    )
}
