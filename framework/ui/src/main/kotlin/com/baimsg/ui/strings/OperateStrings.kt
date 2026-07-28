package com.baimsg.ui.strings

import androidx.compose.runtime.Composable
import com.baimsg.type.EncodingType
import com.baimsg.type.Operate
import com.baimsg.ui.icon.DebuggingIcons
import com.baimsg.common.strings.CommonStrings

/**
 * Create by Baimsg on 2024/9/5
 *
 */
@Composable
public fun Operate.asString(): String = when (this) {
    Operate.Edit -> CommonStrings.Edit.asString()
    Operate.CopyAll -> CommonStrings.CopyAll.asString()
    Operate.FreeCopy -> CommonStrings.FreeCopy.asString()
    Operate.TextDecryption -> CommonStrings.TextDecryption.asString()
    Operate.PreviewHex -> CommonStrings.PreviewHex.asString()
    Operate.PreviewBase64 -> CommonStrings.PreviewBase64.asString()
    Operate.PreviewRaw -> CommonStrings.PreviewRaw.asString()
    Operate.PreviewPicture -> CommonStrings.PreviewPicture.asString()
    Operate.Save -> CommonStrings.Save.asString()
}

public fun Operate.asIcon(): Int = when (this) {
    Operate.Edit -> DebuggingIcons.edit
    Operate.PreviewHex -> DebuggingIcons.hexText
    Operate.PreviewBase64 -> DebuggingIcons.base64Text
    Operate.PreviewRaw -> DebuggingIcons.rawText
    Operate.PreviewPicture -> DebuggingIcons.picture
    Operate.Save -> DebuggingIcons.save
    else -> DebuggingIcons.copy
}

public fun EncodingType.asIcon(): Int = when (this) {
    EncodingType.Hex -> DebuggingIcons.hexText
    EncodingType.Base64 -> DebuggingIcons.base64Text
    EncodingType.Raw -> DebuggingIcons.rawText
}
