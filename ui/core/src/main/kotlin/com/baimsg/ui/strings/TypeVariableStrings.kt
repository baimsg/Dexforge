package com.baimsg.ui.strings

import androidx.compose.runtime.Composable
import com.baimsg.type.TypeVariable
import com.baimsg.common.strings.CommonStrings

@Composable
public fun TypeVariable.asString(): String = when (this) {
    TypeVariable.Key -> CommonStrings.Key.asString()
    TypeVariable.Iv -> CommonStrings.Iv.asString()
    TypeVariable.AAD -> CommonStrings.Iv.asString()
    TypeVariable.Tag -> CommonStrings.Tag.asString()
    TypeVariable.Message -> CommonStrings.Message.asString()
}