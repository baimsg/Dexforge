package com.baimsg.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

@Suppress("UnusedReceiverParameter")
public val DebuggingIcons.Cursor: ImageVector
    get() {
        if (_Cursor != null) {
            return _Cursor!!
        }
        _Cursor = ImageVector.Builder(
            name = "Cursor06",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color(0xFF22191A)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.6f, 19.633f)
                horizontalLineTo(4.57f)
                curveTo(3.372f, 19.633f, 2.4f, 18.668f, 2.4f, 17.479f)
                verticalLineTo(4.554f)
                curveTo(2.4f, 3.364f, 3.372f, 2.4f, 4.57f, 2.4f)
                horizontalLineTo(17.591f)
                curveTo(18.789f, 2.4f, 19.761f, 3.364f, 19.761f, 4.554f)
                verticalLineTo(8.4f)
                moveTo(17.351f, 15.977f)
                lineTo(21.065f, 14.72f)
                curveTo(21.761f, 14.485f, 21.784f, 13.53f, 21.1f, 13.262f)
                lineTo(11.893f, 9.658f)
                curveTo(11.252f, 9.407f, 10.612f, 10.018f, 10.852f, 10.651f)
                lineTo(14.359f, 19.893f)
                curveTo(14.616f, 20.568f, 15.591f, 20.569f, 15.85f, 19.895f)
                lineTo(17.351f, 15.977f)
                close()
            }
        }.build()

        return _Cursor!!
    }

@Suppress("ObjectPropertyName")
private var _Cursor: ImageVector? = null
