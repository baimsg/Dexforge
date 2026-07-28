package com.baimsg.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

@Suppress("UnusedReceiverParameter")
public val DebuggingIcons.Android: ImageVector
    get() {
        if (_Android1 != null) {
            return _Android1!!
        }
        _Android1 = ImageVector.Builder(
            name = "Android1",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color(0xFF22191A))) {
                moveTo(2f, 5f)
                horizontalLineTo(4f)
                verticalLineTo(7f)
                horizontalLineTo(2f)
                verticalLineTo(5f)
                close()
                moveTo(6f, 9f)
                horizontalLineTo(4f)
                verticalLineTo(7f)
                horizontalLineTo(6f)
                verticalLineTo(9f)
                close()
                moveTo(8f, 9f)
                horizontalLineTo(6f)
                verticalLineTo(11f)
                horizontalLineTo(4f)
                verticalLineTo(13f)
                horizontalLineTo(2f)
                verticalLineTo(19f)
                horizontalLineTo(22f)
                verticalLineTo(13f)
                horizontalLineTo(20f)
                verticalLineTo(11f)
                horizontalLineTo(18f)
                verticalLineTo(9f)
                horizontalLineTo(20f)
                verticalLineTo(7f)
                horizontalLineTo(22f)
                verticalLineTo(5f)
                horizontalLineTo(20f)
                verticalLineTo(7f)
                horizontalLineTo(18f)
                verticalLineTo(9f)
                horizontalLineTo(16f)
                verticalLineTo(7f)
                horizontalLineTo(8f)
                verticalLineTo(9f)
                close()
                moveTo(8f, 9f)
                horizontalLineTo(16f)
                verticalLineTo(11f)
                horizontalLineTo(18f)
                verticalLineTo(13f)
                horizontalLineTo(20f)
                verticalLineTo(17f)
                horizontalLineTo(4f)
                verticalLineTo(13f)
                horizontalLineTo(6f)
                verticalLineTo(11f)
                horizontalLineTo(8f)
                verticalLineTo(9f)
                close()
                moveTo(10f, 13f)
                horizontalLineTo(8f)
                verticalLineTo(15f)
                horizontalLineTo(10f)
                verticalLineTo(13f)
                close()
                moveTo(14f, 13f)
                horizontalLineTo(16f)
                verticalLineTo(15f)
                horizontalLineTo(14f)
                verticalLineTo(13f)
                close()
            }
        }.build()

        return _Android1!!
    }

@Suppress("ObjectPropertyName")
private var _Android1: ImageVector? = null
