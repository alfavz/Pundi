package id.pundi.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import id.pundi.app.model.PresetIcon

object PundiIcons {
    private fun vector(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()
    }

    private fun ImageVector.Builder.strokePath(pathData: String) {
        // Not used directly; each icon uses typed path builder calls
    }

    val Home: ImageVector by lazy {
        vector("Home") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3f, 10.5f)
                lineTo(12f, 3f)
                lineTo(21f, 10.5f)
                moveTo(5f, 9.5f)
                verticalLineTo(20f)
                horizontalLineTo(19f)
                verticalLineTo(9.5f)
                moveTo(9.5f, 20f)
                verticalLineTo(14f)
                horizontalLineTo(14.5f)
                verticalLineTo(20f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        vector("Calendar") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 5.5f)
                horizontalLineTo(20f)
                verticalLineTo(20f)
                horizontalLineTo(4f)
                close()
                moveTo(8f, 3f)
                verticalLineTo(7f)
                moveTo(16f, 3f)
                verticalLineTo(7f)
                moveTo(4f, 10f)
                horizontalLineTo(20f)
                moveTo(9f, 14f)
                horizontalLineTo(9.01f)
                moveTo(12f, 14f)
                horizontalLineTo(12.01f)
                moveTo(15f, 14f)
                horizontalLineTo(15.01f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        vector("Bell") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(18f, 16f)
                verticalLineTo(10f)
                curveTo(18f, 6.7f, 15.3f, 4f, 12f, 4f)
                curveTo(8.7f, 4f, 6f, 6.7f, 6f, 10f)
                verticalLineTo(16f)
                lineTo(4f, 18f)
                horizontalLineTo(20f)
                close()
                moveTo(10f, 18f)
                curveTo(10f, 19.4f, 10.9f, 20.5f, 12f, 20.5f)
                curveTo(13.1f, 20.5f, 14f, 19.4f, 14f, 18f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        vector("Settings") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 15f)
                arcTo(3f, 3f, 0f, true, true, 12f, 9f)
                arcTo(3f, 3f, 0f, true, true, 12f, 15f)
                moveTo(12f, 3f)
                verticalLineTo(5f)
                moveTo(12f, 19f)
                verticalLineTo(21f)
                moveTo(3f, 12f)
                horizontalLineTo(5f)
                moveTo(19f, 12f)
                horizontalLineTo(21f)
                moveTo(5.6f, 5.6f)
                lineTo(7.1f, 7.1f)
                moveTo(16.9f, 16.9f)
                lineTo(18.4f, 18.4f)
                moveTo(18.4f, 5.6f)
                lineTo(16.9f, 7.1f)
                moveTo(7.1f, 16.9f)
                lineTo(5.6f, 18.4f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        vector("Plus") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 5f)
                verticalLineTo(19f)
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        vector("Minus") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }

    val ArrowBack: ImageVector by lazy {
        vector("ArrowBack") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(19f, 12f)
                horizontalLineTo(5f)
                moveTo(11f, 6f)
                lineTo(5f, 12f)
                lineTo(11f, 18f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        vector("ChevronLeft") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15f, 6f)
                lineTo(9f, 12f)
                lineTo(15f, 18f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        vector("ChevronRight") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 6f)
                lineTo(15f, 12f)
                lineTo(9f, 18f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        vector("ChevronDown") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
        }
    }

    val Sort: ImageVector by lazy {
        vector("Sort") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(4f, 7f)
                horizontalLineTo(20f)
                moveTo(4f, 12f)
                horizontalLineTo(15f)
                moveTo(4f, 17f)
                horizontalLineTo(10f)
            }
        }
    }

    val ArrowUp: ImageVector by lazy {
        vector("ArrowUp") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 19f)
                verticalLineTo(5f)
                moveTo(7f, 10f)
                lineTo(12f, 5f)
                lineTo(17f, 10f)
            }
        }
    }

    val ArrowDown: ImageVector by lazy {
        vector("ArrowDown") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 5f)
                verticalLineTo(19f)
                moveTo(7f, 14f)
                lineTo(12f, 19f)
                lineTo(17f, 14f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        vector("Edit") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 20f)
                horizontalLineTo(8f)
                lineTo(19f, 9f)
                lineTo(15f, 5f)
                lineTo(4f, 16f)
                close()
                moveTo(13.5f, 6.5f)
                lineTo(17.5f, 10.5f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        vector("Trash") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 7f)
                horizontalLineTo(20f)
                moveTo(9f, 7f)
                verticalLineTo(4f)
                horizontalLineTo(15f)
                verticalLineTo(7f)
                moveTo(6f, 7f)
                lineTo(7f, 20f)
                horizontalLineTo(17f)
                lineTo(18f, 7f)
            }
        }
    }

    val Check: ImageVector by lazy {
        vector("Check") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 12.5f)
                lineTo(10f, 17.5f)
                lineTo(19.5f, 7f)
            }
        }
    }

    val Close: ImageVector by lazy {
        vector("Close") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }
    }

    val Fingerprint: ImageVector by lazy {
        vector("Fingerprint") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(7f, 18f)
                curveTo(5.5f, 16f, 5f, 13.5f, 5f, 11f)
                curveTo(5f, 7.1f, 8.1f, 4f, 12f, 4f)
                curveTo(15.9f, 4f, 19f, 7.1f, 19f, 11f)
                curveTo(19f, 13.8f, 18.5f, 16f, 17.5f, 18f)
                moveTo(9f, 19.5f)
                curveTo(8f, 17f, 8f, 14f, 8f, 11f)
                curveTo(8f, 8.8f, 9.8f, 7f, 12f, 7f)
                curveTo(14.2f, 7f, 16f, 8.8f, 16f, 11f)
                curveTo(16f, 14f, 15.6f, 16.8f, 14.5f, 19.5f)
                moveTo(12f, 10f)
                verticalLineTo(20f)
            }
        }
    }

    val ThemePalette: ImageVector by lazy {
        vector("ThemePalette") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 12f, 21f)
                arcTo(9f, 9f, 0f, true, true, 12f, 3f)
                moveTo(12f, 3f)
                verticalLineTo(21f)
                moveTo(12f, 7f)
                lineTo(17f, 12f)
                moveTo(12f, 12f)
                lineTo(16f, 16f)
            }
        }
    }

    val Alarm: ImageVector by lazy {
        vector("Alarm") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 20f)
                arcTo(7f, 7f, 0f, true, true, 12f, 6f)
                arcTo(7f, 7f, 0f, true, true, 12f, 20f)
                moveTo(12f, 9.5f)
                verticalLineTo(13f)
                lineTo(14.5f, 14.5f)
                moveTo(4.5f, 6f)
                lineTo(7f, 3.5f)
                moveTo(19.5f, 6f)
                lineTo(17f, 3.5f)
            }
        }
    }

    val PdfDoc: ImageVector by lazy {
        vector("PdfDoc") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6f, 3f)
                horizontalLineTo(14f)
                lineTo(19f, 8f)
                verticalLineTo(21f)
                horizontalLineTo(6f)
                close()
                moveTo(14f, 3f)
                verticalLineTo(8f)
                horizontalLineTo(19f)
                moveTo(9f, 13f)
                horizontalLineTo(15f)
                moveTo(9f, 16.5f)
                horizontalLineTo(15f)
            }
        }
    }

    val Backup: ImageVector by lazy {
        vector("Backup") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 4f)
                verticalLineTo(15f)
                moveTo(8f, 11f)
                lineTo(12f, 15f)
                lineTo(16f, 11f)
                moveTo(4f, 16f)
                verticalLineTo(20f)
                horizontalLineTo(20f)
                verticalLineTo(16f)
            }
        }
    }

    val Restore: ImageVector by lazy {
        vector("Restore") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 15f)
                verticalLineTo(4f)
                moveTo(8f, 8f)
                lineTo(12f, 4f)
                lineTo(16f, 8f)
                moveTo(4f, 16f)
                verticalLineTo(20f)
                horizontalLineTo(20f)
                verticalLineTo(16f)
            }
        }
    }

    val Info: ImageVector by lazy {
        vector("Info") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 21f)
                arcTo(9f, 9f, 0f, true, true, 12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 12f, 21f)
                moveTo(12f, 11f)
                verticalLineTo(16f)
                moveTo(12f, 8f)
                verticalLineTo(8.1f)
            }
        }
    }

    val ImagePicker: ImageVector by lazy {
        vector("ImagePicker") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 5f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                horizontalLineTo(4f)
                close()
                moveTo(5f, 16f)
                lineTo(10f, 11f)
                lineTo(14f, 15f)
                lineTo(16.5f, 12.5f)
                lineTo(19f, 16f)
                moveTo(8.5f, 9.5f)
                arcTo(1f, 1f, 0f, true, true, 8.5f, 7.5f)
                arcTo(1f, 1f, 0f, true, true, 8.5f, 9.5f)
            }
        }
    }

    val Piggy: ImageVector by lazy {
        vector("Piggy") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 5.5f)
                arcTo(2.5f, 2.5f, 0f, true, true, 12f, 0.5f)
                arcTo(2.5f, 2.5f, 0f, true, true, 12f, 5.5f)
                moveTo(6f, 10f)
                horizontalLineTo(18f)
                verticalLineTo(12.5f)
                curveTo(19.5f, 13.7f, 20f, 15.2f, 20f, 16.5f)
                curveTo(20f, 19.2f, 16.4f, 20.5f, 12f, 20.5f)
                curveTo(7.6f, 20.5f, 4f, 19.2f, 4f, 16.5f)
                curveTo(4f, 15.2f, 4.5f, 13.7f, 6f, 12.5f)
                close()
                moveTo(9f, 13f)
                horizontalLineTo(15f)
            }
        }
    }

    val Camera: ImageVector by lazy {
        vector("Camera") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 7f)
                horizontalLineTo(7.5f)
                lineTo(9f, 4.5f)
                horizontalLineTo(15f)
                lineTo(16.5f, 7f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                horizontalLineTo(4f)
                close()
                moveTo(12f, 16f)
                arcTo(3f, 3f, 0f, true, true, 12f, 10f)
                arcTo(3f, 3f, 0f, true, true, 12f, 16f)
            }
        }
    }

    val Phone: ImageVector by lazy {
        vector("Phone") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(7f, 3f)
                horizontalLineTo(17f)
                verticalLineTo(21f)
                horizontalLineTo(7f)
                close()
                moveTo(11f, 18f)
                horizontalLineTo(13f)
            }
        }
    }

    val Laptop: ImageVector by lazy {
        vector("Laptop") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 5f)
                horizontalLineTo(19f)
                verticalLineTo(15f)
                horizontalLineTo(5f)
                close()
                moveTo(2.5f, 18.5f)
                horizontalLineTo(21.5f)
            }
        }
    }

    val Travel: ImageVector by lazy {
        vector("Travel") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                lineTo(15f, 10f)
                lineTo(21f, 12f)
                lineTo(15f, 14f)
                lineTo(12f, 21f)
                lineTo(9f, 14f)
                lineTo(3f, 12f)
                lineTo(9f, 10f)
                close()
            }
        }
    }

    val Vehicle: ImageVector by lazy {
        vector("Vehicle") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 14f)
                lineTo(6f, 8f)
                horizontalLineTo(18f)
                lineTo(20f, 14f)
                verticalLineTo(18f)
                horizontalLineTo(4f)
                close()
                moveTo(7.5f, 18f)
                verticalLineTo(20f)
                moveTo(16.5f, 18f)
                verticalLineTo(20f)
                moveTo(7f, 15f)
                horizontalLineTo(8f)
                moveTo(16f, 15f)
                horizontalLineTo(17f)
            }
        }
    }

    val Education: ImageVector by lazy {
        vector("Education") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 5f)
                horizontalLineTo(11f)
                verticalLineTo(19f)
                horizontalLineTo(4f)
                close()
                moveTo(13f, 5f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                horizontalLineTo(13f)
                close()
            }
        }
    }

    val Emergency: ImageVector by lazy {
        vector("Emergency") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                verticalLineTo(12f)
                curveTo(19f, 16.5f, 15.8f, 19.7f, 12f, 21f)
                curveTo(8.2f, 19.7f, 5f, 16.5f, 5f, 12f)
                verticalLineTo(6f)
                close()
                moveTo(12f, 9f)
                verticalLineTo(15f)
                moveTo(9f, 12f)
                horizontalLineTo(15f)
            }
        }
    }

    val Gift: ImageVector by lazy {
        vector("Gift") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 9f)
                horizontalLineTo(20f)
                verticalLineTo(12f)
                horizontalLineTo(4f)
                close()
                moveTo(5.5f, 12f)
                verticalLineTo(20f)
                horizontalLineTo(18.5f)
                verticalLineTo(12f)
                moveTo(12f, 9f)
                verticalLineTo(20f)
                moveTo(12f, 9f)
                curveTo(10f, 9f, 8.5f, 7.8f, 8.5f, 6.2f)
                curveTo(8.5f, 5f, 9.6f, 4.5f, 10.8f, 5.5f)
                lineTo(12f, 9f)
                curveTo(14f, 9f, 15.5f, 7.8f, 15.5f, 6.2f)
                curveTo(15.5f, 5f, 14.4f, 4.5f, 13.2f, 5.5f)
                close()
            }
        }
    }

    val CloudSync: ImageVector by lazy {
        vector("CloudSync") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(7.5f, 18f)
                horizontalLineTo(17.5f)
                curveTo(19.7f, 18f, 21.5f, 16.3f, 21.5f, 14.1f)
                curveTo(21.5f, 12.1f, 20f, 10.5f, 18f, 10.2f)
                curveTo(17.3f, 7.2f, 14.7f, 5f, 11.5f, 5f)
                curveTo(7.9f, 5f, 5f, 7.9f, 5f, 11.5f)
                curveTo(3.3f, 12f, 2.5f, 13.5f, 2.5f, 15.1f)
                curveTo(2.5f, 16.7f, 3.8f, 18f, 5.5f, 18f)
                close()
            }
        }
    }

    fun forPreset(presetIcon: PresetIcon): ImageVector = when (presetIcon) {
        PresetIcon.PIGGY -> Piggy
        PresetIcon.CAMERA -> Camera
        PresetIcon.PHONE -> Phone
        PresetIcon.LAPTOP -> Laptop
        PresetIcon.TRAVEL -> Travel
        PresetIcon.HOME -> Home
        PresetIcon.VEHICLE -> Vehicle
        PresetIcon.EDUCATION -> Education
        PresetIcon.EMERGENCY -> Emergency
        PresetIcon.GIFT -> Gift
    }
}
