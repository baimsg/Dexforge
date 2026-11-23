package com.baimsg.ui.ktx.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign

/**
 * Create by Baimsg on 2024/2/3
 *
 **/
public fun TextStyle.style(style: FontStyle): TextStyle = copy(fontStyle = style)

public fun TextStyle.weight(weight: FontWeight): TextStyle = copy(fontWeight = weight)

public fun TextStyle.align(align: TextAlign): TextStyle = copy(textAlign = align)

public fun TextStyle.color(color: Color): TextStyle = copy(color = color)

public inline val TextStyle.medium: TextStyle
    get() = weight(FontWeight.Medium)

public inline val TextStyle.semiBold: TextStyle
    get() = weight(FontWeight.SemiBold)

public inline val TextStyle.bold: TextStyle
    get() = weight(FontWeight.Bold)

public inline val TextStyle.center: TextStyle
    get() = align(TextAlign.Center)

public inline val TextStyle.end: TextStyle
    get() = align(TextAlign.End)