package com.baimsg.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

@Suppress("UnusedReceiverParameter")
public val DebuggingIcons.Globe: ImageVector
    get() {
        if (_Globe != null) {
            return _Globe!!
        }
        _Globe = ImageVector.Builder(
            name = "Globe",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color(0xFF22191A)),
                strokeLineWidth = 2f
            ) {
                moveTo(12f, 21f)
                curveTo(16.971f, 21f, 21f, 16.971f, 21f, 12f)
                curveTo(21f, 7.029f, 16.971f, 3f, 12f, 3f)
                moveTo(12f, 21f)
                curveTo(7.029f, 21f, 3f, 16.971f, 3f, 12f)
                curveTo(3f, 7.029f, 7.029f, 3f, 12f, 3f)
                moveTo(12f, 21f)
                curveTo(9.825f, 21f, 8.063f, 16.971f, 8.063f, 12f)
                curveTo(8.063f, 7.029f, 9.825f, 3f, 12f, 3f)
                moveTo(12f, 21f)
                curveTo(14.175f, 21f, 15.938f, 16.971f, 15.938f, 12f)
                curveTo(15.938f, 7.029f, 14.175f, 3f, 12f, 3f)
                moveTo(4.688f, 16.374f)
                curveTo(6.336f, 15.43f, 9.076f, 14.813f, 12.176f, 14.813f)
                curveTo(15.412f, 14.813f, 18.255f, 15.485f, 19.875f, 16.5f)
                moveTo(4.688f, 7.626f)
                curveTo(6.336f, 8.57f, 9.076f, 9.188f, 12.176f, 9.188f)
                curveTo(15.412f, 9.188f, 18.255f, 8.515f, 19.875f, 7.5f)
            }
        }.build()

        return _Globe!!
    }

@Suppress("ObjectPropertyName")
private var _Globe: ImageVector? = null
