package com.baimsg.ui.tutorial.strings

import com.baimsg.common.strings.Lang
import com.baimsg.common.strings.Strings
import com.baimsg.common.strings.StringsBindings

/**
 * Create by Baimsg on 2025/11/17
 *
 */
internal sealed class TutorialStrings : Strings<TutorialStrings>(Bindings) {
    object WelcomeTitle : TutorialStrings()
    object WelcomeMessage : TutorialStrings()
    object Next : TutorialStrings()
    object Done : TutorialStrings()
    private object Bindings : StringsBindings<TutorialStrings>(
        Lang.SIMPLIFIED_CHINESE to { item, _ ->
            when (item) {
                WelcomeTitle -> "欢迎您，亲爱的用户！"
                WelcomeMessage -> "看看这款应用能做什么"
                Next -> "下一步"
                Done -> "完成"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                WelcomeTitle -> "歡迎您，貴用戶！"
                WelcomeMessage -> "看看這款應用能做什麽"
                Next -> "下一步"
                Done -> "完成"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                WelcomeTitle -> "Welcome, dear user!"
                WelcomeMessage -> "See what you can do with this app."
                Next -> "Next"
                Done -> "Done"
            }
        }
    )
}