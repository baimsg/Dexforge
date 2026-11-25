package com.baimsg.ui.composable.text

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.baimsg.ui.theme.DexforgePreviewTheme

/**
 * Create by Baimsg on 2024/9/24
 *
 */
@Composable
public fun HighlightText(
    text: String,
    modifier: Modifier = Modifier,
    highlightWord: String = "",
    style: TextStyle = LocalTextStyle.current,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    color: ColorProducer? = null,
    highlightWordColor: Color = MaterialTheme.colorScheme.onPrimary,
    highlightBackgroundColor: Color = MaterialTheme.colorScheme.primary,
) {
    val defaultTextColor = style.color.takeOrElse { LocalContentColor.current }
    val annotatedString = remember(
        text,
        highlightWordColor,
        highlightBackgroundColor,
        highlightWord,
    ) {
        buildAnnotatedContentString(
            text = text,
            highlightWord = highlightWord,
            highlightWordColor = highlightWordColor,
            highlightBackgroundColor = highlightBackgroundColor,
        )
    }

    BasicText(
        text = annotatedString,
        modifier = modifier,
        style = style.copy(color = defaultTextColor),
        onTextLayout = onTextLayout,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        color = color,
    )
}

private fun buildAnnotatedContentString(
    text: String,
    highlightWord: String,
    highlightWordColor: Color,
    highlightBackgroundColor: Color,
): AnnotatedString {
    return buildAnnotatedString {
        append(text)

        if (highlightWord.isEmpty()) return@buildAnnotatedString

        val highlightRanges = mutableListOf<IntRange>()
        var startIndex = 0
        while (true) {
            startIndex = text.indexOf(
                string = highlightWord,
                startIndex = startIndex,
                ignoreCase = true,
            )
            if (startIndex == -1) {
                break
            } else {
                highlightRanges += IntRange(
                    startIndex,
                    startIndex + highlightWord.length,
                )
                startIndex += highlightWord.length
            }
        }

        val highlightStyle = SpanStyle(
            textDecoration = TextDecoration.Underline,
            color = highlightWordColor,
            background = highlightBackgroundColor,
        )

        highlightRanges.forEach { range ->
            addStyle(
                style = highlightStyle,
                start = range.first,
                end = range.last,
            )
        }
    }
}


@Preview
@Composable
private fun TextPreview() {
    var use by remember {
        mutableStateOf(false)
    }
    DexforgePreviewTheme {
        Surface {
            Box(
                modifier = Modifier
                    .sizeIn(minHeight = 48.dp, minWidth = 48.dp)
                    .clickable {
                        use = use.not()
                    }
            ) {
                HighlightText(
                    text = "点击链接搜索",
                    highlightWord = "链接",
                )
            }
        }
    }
}