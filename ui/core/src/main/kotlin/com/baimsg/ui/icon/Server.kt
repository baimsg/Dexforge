package com.baimsg.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

@Suppress("UnusedReceiverParameter")
public val DebuggingIcons.Server: ImageVector
    get() {
        if (_Server != null) {
            return _Server!!
        }
        _Server = ImageVector.Builder(
            name = "Erver02",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color(0xFF22191A)),
                strokeLineWidth = 2f
            ) {
                moveTo(21.6f, 6.6f)
                curveTo(21.6f, 8.588f, 17.302f, 10.2f, 12f, 10.2f)
                curveTo(6.698f, 10.2f, 2.4f, 8.588f, 2.4f, 6.6f)
                moveTo(21.6f, 6.6f)
                curveTo(21.6f, 4.612f, 17.302f, 3f, 12f, 3f)
                curveTo(6.698f, 3f, 2.4f, 4.612f, 2.4f, 6.6f)
                moveTo(21.6f, 6.6f)
                verticalLineTo(17.4f)
                curveTo(21.6f, 19.388f, 17.302f, 21f, 12f, 21f)
                curveTo(6.698f, 21f, 2.4f, 19.388f, 2.4f, 17.4f)
                verticalLineTo(6.6f)
                moveTo(21.6f, 12f)
                curveTo(21.6f, 13.988f, 17.302f, 15.6f, 12f, 15.6f)
                curveTo(6.698f, 15.6f, 2.4f, 13.988f, 2.4f, 12f)
            }
        }.build()

        return _Server!!
    }

@Suppress("ObjectPropertyName")
private var _Server: ImageVector? = null
