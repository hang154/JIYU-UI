package ai.decisionos.nubi.ui.compose

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight, crisp SF/Lucide-style 24dp vector icons matching Muse's thin-stroke aesthetic.
 * Replaces `material-icons-extended` (~30MB, 4000+ icons) to keep APK tiny and builds <10s.
 */
object MuseIcons {
    private val White = SolidColor(Color.White)

    private fun strokeIcon(
        name: String,
        strokeWidth: Float = 1.85f,
        block: PathBuilder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = White,
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }.build()

    private fun fillIcon(
        name: String,
        block: PathBuilder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = White, pathBuilder = block)
    }.build()

    val Group: ImageVector by lazy {
        strokeIcon("Group", 1.75f) {
            moveTo(12.5f, 8f)
            arcToRelative(3.5f, 3.5f, 0f, true, true, -7f, 0f)
            arcToRelative(3.5f, 3.5f, 0f, true, true, 7f, 0f)
            moveTo(2f, 20f); curveTo(2f, 12.5f, 16f, 12.5f, 16f, 20f)
            moveTo(16f, 4.8f); curveTo(20f, 5.6f, 20f, 10.4f, 16f, 11.2f)
            moveTo(18f, 14.8f); curveTo(20.4f, 15.4f, 22f, 17f, 22f, 20f)
        }
    }

    val DragHandle: ImageVector by lazy {
        strokeIcon("DragHandle", 2.0f) {
            moveTo(4f, 9.5f); lineTo(20f, 9.5f)
            moveTo(4f, 14.5f); lineTo(20f, 14.5f)
        }
    }

    val Add: ImageVector by lazy {
        strokeIcon("Add", 2.1f) {
            moveTo(12f, 5f); lineTo(12f, 19f)
            moveTo(5f, 12f); lineTo(19f, 12f)
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("Close", 2.1f) {
            moveTo(6f, 6f); lineTo(18f, 18f)
            moveTo(18f, 6f); lineTo(6f, 18f)
        }
    }

    val ArrowUp: ImageVector by lazy {
        strokeIcon("ArrowUp", 2.2f) {
            moveTo(12f, 19f); lineTo(12f, 5f)
            moveTo(6f, 11f); lineTo(12f, 5f); lineTo(18f, 11f)
        }
    }

    val Stop: ImageVector by lazy {
        fillIcon("Stop") {
            moveTo(7.5f, 6f); lineTo(16.5f, 6f)
            quadTo(18f, 6f, 18f, 7.5f); lineTo(18f, 16.5f)
            quadTo(18f, 18f, 16.5f, 18f); lineTo(7.5f, 18f)
            quadTo(6f, 18f, 6f, 16.5f); lineTo(6f, 7.5f)
            quadTo(6f, 6f, 7.5f, 6f); close()
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check", 2.2f) {
            moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("ChevronRight", 2.0f) {
            moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
        }
    }

    val MoreHoriz: ImageVector by lazy {
        fillIcon("MoreHoriz") {
            moveTo(6f, 12f); arcTo(1.5f, 1.5f, 0f, true, true, 6.01f, 12f)
            moveTo(12f, 12f); arcTo(1.5f, 1.5f, 0f, true, true, 12.01f, 12f)
            moveTo(18f, 12f); arcTo(1.5f, 1.5f, 0f, true, true, 18.01f, 12f)
        }
    }

    val MoreVert: ImageVector by lazy {
        fillIcon("MoreVert") {
            moveTo(12f, 6f); arcTo(1.4f, 1.4f, 0f, true, true, 12.01f, 6f)
            moveTo(12f, 12f); arcTo(1.4f, 1.4f, 0f, true, true, 12.01f, 12f)
            moveTo(12f, 18f); arcTo(1.4f, 1.4f, 0f, true, true, 12.01f, 18f)
        }
    }

    val ChatOutline: ImageVector by lazy {
        strokeIcon("ChatOutline") {
            moveTo(21f, 11.5f)
            curveTo(21f, 16.19f, 16.97f, 20f, 12f, 20f)
            curveTo(10.56f, 20f, 9.2f, 19.68f, 8f, 19.12f)
            lineTo(3.5f, 20.5f)
            lineTo(4.78f, 16.56f)
            curveTo(3.66f, 15.17f, 3f, 13.42f, 3f, 11.5f)
            curveTo(3f, 6.81f, 7.03f, 3f, 12f, 3f)
            curveTo(16.97f, 3f, 21f, 6.81f, 21f, 11.5f)
            close()
        }
    }

    val ChatFilled: ImageVector by lazy {
        fillIcon("ChatFilled") {
            moveTo(21f, 11.5f)
            curveTo(21f, 16.19f, 16.97f, 20f, 12f, 20f)
            curveTo(10.56f, 20f, 9.2f, 19.68f, 8f, 19.12f)
            lineTo(3.5f, 20.5f)
            lineTo(4.78f, 16.56f)
            curveTo(3.66f, 15.17f, 3f, 13.42f, 3f, 11.5f)
            curveTo(3f, 6.81f, 7.03f, 3f, 12f, 3f)
            curveTo(16.97f, 3f, 21f, 6.81f, 21f, 11.5f)
            close()
        }
    }

    val BellOutline: ImageVector by lazy {
        strokeIcon("BellOutline") {
            moveTo(18f, 8f); curveTo(18f, 4.69f, 15.31f, 2f, 12f, 2f)
            curveTo(8.69f, 2f, 6f, 4.69f, 6f, 8f)
            curveTo(6f, 15f, 3f, 17f, 3f, 17f); lineTo(21f, 17f)
            curveTo(21f, 17f, 18f, 15f, 18f, 8f); close()
            moveTo(13.73f, 21f); curveTo(13.38f, 21.6f, 12.74f, 22f, 12f, 22f)
            curveTo(11.26f, 22f, 10.62f, 21.6f, 10.27f, 21f)
        }
    }

    val BellFilled: ImageVector by lazy {
        fillIcon("BellFilled") {
            moveTo(18f, 8f); curveTo(18f, 4.69f, 15.31f, 2f, 12f, 2f)
            curveTo(8.69f, 2f, 6f, 4.69f, 6f, 8f)
            curveTo(6f, 14.5f, 3f, 16.8f, 3f, 17.5f); lineTo(21f, 17.5f)
            curveTo(21f, 16.8f, 18f, 14.5f, 18f, 8f); close()
            moveTo(10f, 19.5f); lineTo(14f, 19.5f)
            curveTo(14f, 20.88f, 13.1f, 22f, 12f, 22f)
            curveTo(10.9f, 22f, 10f, 20.88f, 10f, 19.5f); close()
        }
    }

    val PhoneOutline: ImageVector by lazy {
        strokeIcon("PhoneOutline") {
            moveTo(22f, 16.92f); lineTo(22f, 19.92f)
            curveTo(22f, 21.02f, 21.11f, 21.92f, 20.01f, 21.92f)
            curveTo(11.16f, 21.45f, 4.08f, 14.37f, 3.61f, 5.52f)
            curveTo(3.61f, 4.42f, 4.51f, 3.52f, 5.61f, 3.52f); lineTo(8.61f, 3.52f)
            curveTo(9.55f, 3.52f, 10.35f, 4.19f, 10.52f, 5.11f); lineTo(11.07f, 8.01f)
            curveTo(11.2f, 8.71f, 10.91f, 9.42f, 10.33f, 9.83f); lineTo(8.56f, 11.09f)
            curveTo(9.88f, 13.45f, 11.82f, 15.39f, 14.18f, 16.71f); lineTo(15.44f, 14.94f)
            curveTo(15.85f, 14.36f, 16.56f, 14.07f, 17.26f, 14.2f); lineTo(20.16f, 14.75f)
            curveTo(21.23f, 14.96f, 22f, 15.85f, 22f, 16.92f); close()
        }
    }

    val PhoneFilled: ImageVector by lazy {
        fillIcon("PhoneFilled") {
            moveTo(21f, 16.5f); lineTo(21f, 19.5f)
            curveTo(21f, 20.6f, 20.1f, 21.5f, 19f, 21.5f)
            curveTo(10.6f, 21f, 4f, 14.4f, 3.5f, 6f)
            curveTo(3.5f, 4.9f, 4.4f, 4f, 5.5f, 4f); lineTo(8.5f, 4f)
            curveTo(9.4f, 4f, 10.15f, 4.65f, 10.3f, 5.55f); lineTo(10.8f, 8.2f)
            curveTo(10.9f, 8.9f, 10.6f, 9.55f, 10.05f, 9.95f); lineTo(8.5f, 11.1f)
            curveTo(9.8f, 13.3f, 11.7f, 15.2f, 13.9f, 16.5f); lineTo(15.05f, 14.95f)
            curveTo(15.45f, 14.4f, 16.1f, 14.1f, 16.8f, 14.2f); lineTo(19.45f, 14.7f)
            curveTo(20.35f, 14.85f, 21f, 15.6f, 21f, 16.5f); close()
        }
    }

    val CheckSquareOutline: ImageVector by lazy {
        strokeIcon("CheckSquareOutline") {
            moveTo(5f, 3f); lineTo(19f, 3f); quadTo(21f, 3f, 21f, 5f)
            lineTo(21f, 19f); quadTo(21f, 21f, 19f, 21f)
            lineTo(5f, 21f); quadTo(3f, 21f, 3f, 19f)
            lineTo(3f, 5f); quadTo(3f, 3f, 5f, 3f); close()
            moveTo(8f, 12.2f); lineTo(10.8f, 15f); lineTo(16.2f, 9.4f)
        }
    }

    val CheckSquareFilled: ImageVector by lazy {
        ImageVector.Builder("CheckSquareFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = White,
                pathFillType = PathFillType.EvenOdd,
            ) {
                // Outer rounded square
                moveTo(5f, 3f); lineTo(19f, 3f); quadTo(21f, 3f, 21f, 5f)
                lineTo(21f, 19f); quadTo(21f, 21f, 19f, 21f)
                lineTo(5f, 21f); quadTo(3f, 21f, 3f, 19f)
                lineTo(3f, 5f); quadTo(3f, 3f, 5f, 3f); close()
                // Inner cutout checkmark polygon (EvenOdd punches clean hole through fill)
                moveTo(10.6f, 16.4f)
                lineTo(6.9f, 12.7f)
                lineTo(8.3f, 11.3f)
                lineTo(10.6f, 13.6f)
                lineTo(15.7f, 8.5f)
                lineTo(17.1f, 9.9f)
                close()
            }
        }.build()
    }

    val GridOutline: ImageVector by lazy {
        strokeIcon("GridOutline") {
            moveTo(4f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(4f, 10f); close()
            moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(14f, 10f); close()
            moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(4f, 20f); close()
            moveTo(14f, 14f); lineTo(20f, 14f); lineTo(20f, 20f); lineTo(14f, 20f); close()
        }
    }

    val GridFilled: ImageVector by lazy {
        fillIcon("GridFilled") {
            moveTo(4f, 4f); lineTo(10.5f, 4f); lineTo(10.5f, 10.5f); lineTo(4f, 10.5f); close()
            moveTo(13.5f, 4f); lineTo(20f, 4f); lineTo(20f, 10.5f); lineTo(13.5f, 10.5f); close()
            moveTo(4f, 13.5f); lineTo(10.5f, 13.5f); lineTo(10.5f, 20f); lineTo(4f, 20f); close()
            moveTo(13.5f, 13.5f); lineTo(20f, 13.5f); lineTo(20f, 20f); lineTo(13.5f, 20f); close()
        }
    }

    val Plug: ImageVector by lazy {
        strokeIcon("Plug") {
            moveTo(12f, 22f); lineTo(12f, 17f)
            moveTo(9f, 8f); lineTo(9f, 3f)
            moveTo(15f, 8f); lineTo(15f, 3f)
            moveTo(6f, 8f); lineTo(18f, 8f); lineTo(18f, 12f)
            curveTo(18f, 14.76f, 15.76f, 17f, 13f, 17f); lineTo(11f, 17f)
            curveTo(8.24f, 17f, 6f, 14.76f, 6f, 12f); close()
        }
    }

    val AddBox: ImageVector by lazy {
        strokeIcon("AddBox") {
            moveTo(5f, 3f); lineTo(19f, 3f); quadTo(21f, 3f, 21f, 5f)
            lineTo(21f, 19f); quadTo(21f, 21f, 19f, 21f)
            lineTo(5f, 21f); quadTo(3f, 21f, 3f, 19f)
            lineTo(3f, 5f); quadTo(3f, 3f, 5f, 3f); close()
            moveTo(12f, 8f); lineTo(12f, 16f)
            moveTo(8f, 12f); lineTo(16f, 12f)
        }
    }

    val Settings: ImageVector by lazy {
        strokeIcon("Settings") {
            moveTo(12f, 15f); arcTo(3f, 3f, 0f, true, true, 12.01f, 15f)
            moveTo(19.4f, 15f); lineTo(21f, 13.2f); lineTo(21f, 10.8f); lineTo(19.4f, 9f)
            lineTo(20f, 6.8f); lineTo(18.2f, 5f); lineTo(16f, 5.6f); lineTo(14.2f, 4f)
            lineTo(11.8f, 4f); lineTo(10f, 5.6f); lineTo(7.8f, 5f); lineTo(6f, 6.8f)
            lineTo(6.6f, 9f); lineTo(5f, 10.8f); lineTo(5f, 13.2f); lineTo(6.6f, 15f)
            lineTo(6f, 17.2f); lineTo(7.8f, 19f); lineTo(10f, 18.4f); lineTo(11.8f, 20f)
            lineTo(14.2f, 20f); lineTo(16f, 18.4f); lineTo(18.2f, 19f); lineTo(20f, 17.2f); close()
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            moveTo(11f, 18f); arcTo(7f, 7f, 0f, true, true, 11.01f, 18f)
            moveTo(16.2f, 16.2f); lineTo(20.5f, 20.5f)
        }
    }

    val ComposeNote: ImageVector by lazy {
        strokeIcon("ComposeNote") {
            moveTo(11f, 4f); lineTo(5f, 4f); quadTo(3f, 4f, 3f, 6f)
            lineTo(3f, 19f); quadTo(3f, 21f, 5f, 21f)
            lineTo(18f, 21f); quadTo(20f, 21f, 20f, 19f); lineTo(20f, 13f)
            moveTo(18.5f, 2.5f); lineTo(21.5f, 5.5f); lineTo(12f, 15f)
            lineTo(8.5f, 15.5f); lineTo(9f, 12f); close()
        }
    }

    val Edit: ImageVector by lazy {
        strokeIcon("Edit") {
            moveTo(16.5f, 3.5f); lineTo(20.5f, 7.5f); lineTo(8f, 20f)
            lineTo(4f, 20f); lineTo(4f, 16f); close()
        }
    }

    val Share: ImageVector by lazy {
        strokeIcon("Share") {
            moveTo(12f, 3f); lineTo(12f, 15f)
            moveTo(7.5f, 7.5f); lineTo(12f, 3f); lineTo(16.5f, 7.5f)
            moveTo(5f, 13f); lineTo(5f, 19f); quadTo(5f, 21f, 7f, 21f)
            lineTo(17f, 21f); quadTo(19f, 21f, 19f, 19f); lineTo(19f, 13f)
        }
    }

    val ListBullet: ImageVector by lazy {
        strokeIcon("ListBullet") {
            moveTo(8f, 6f); lineTo(20f, 6f)
            moveTo(8f, 12f); lineTo(20f, 12f)
            moveTo(8f, 18f); lineTo(20f, 18f)
            moveTo(4f, 6f); lineTo(4.01f, 6f)
            moveTo(4f, 12f); lineTo(4.01f, 12f)
            moveTo(4f, 18f); lineTo(4.01f, 18f)
        }
    }

    val ShieldCheck: ImageVector by lazy {
        strokeIcon("ShieldCheck") {
            moveTo(12f, 2.5f); lineTo(19.5f, 5.5f); lineTo(19.5f, 11.5f)
            curveTo(19.5f, 16.5f, 16.2f, 20f, 12f, 21.5f)
            curveTo(7.8f, 20f, 4.5f, 16.5f, 4.5f, 11.5f); lineTo(4.5f, 5.5f); close()
            moveTo(9f, 12f); lineTo(11.2f, 14.2f); lineTo(15.5f, 9.8f)
        }
    }

    val Desktop: ImageVector by lazy {
        strokeIcon("Desktop") {
            moveTo(4f, 4f); lineTo(20f, 4f); quadTo(21.5f, 4f, 21.5f, 5.5f)
            lineTo(21.5f, 15.5f); quadTo(21.5f, 17f, 20f, 17f)
            lineTo(4f, 17f); quadTo(2.5f, 17f, 2.5f, 15.5f)
            lineTo(2.5f, 5.5f); quadTo(2.5f, 4f, 4f, 4f); close()
            moveTo(8f, 21f); lineTo(16f, 21f)
            moveTo(12f, 17f); lineTo(12f, 21f)
        }
    }

    val Calendar: ImageVector by lazy {
        strokeIcon("Calendar") {
            moveTo(4f, 5f); lineTo(20f, 5f); quadTo(21f, 5f, 21f, 6f)
            lineTo(21f, 19f); quadTo(21f, 21f, 19f, 21f)
            lineTo(5f, 21f); quadTo(3f, 21f, 3f, 19f)
            lineTo(3f, 6f); quadTo(3f, 5f, 4f, 5f); close()
            moveTo(3f, 10f); lineTo(21f, 10f)
            moveTo(8f, 3f); lineTo(8f, 7f)
            moveTo(16f, 3f); lineTo(16f, 7f)
        }
    }

    val SparklesOutline: ImageVector by lazy {
        strokeIcon("SparklesOutline") {
            moveTo(12f, 3f); lineTo(14.1f, 9.2f); lineTo(20.5f, 11.5f)
            lineTo(14.1f, 13.8f); lineTo(12f, 20f); lineTo(9.9f, 13.8f)
            lineTo(3.5f, 11.5f); lineTo(9.9f, 9.2f); close()
        }
    }

    val SparklesFilled: ImageVector by lazy {
        fillIcon("SparklesFilled") {
            moveTo(12f, 2.5f); lineTo(14.4f, 9.1f); lineTo(21f, 11.5f)
            lineTo(14.4f, 13.9f); lineTo(12f, 20.5f); lineTo(9.6f, 13.9f)
            lineTo(3f, 11.5f); lineTo(9.6f, 9.1f); close()
        }
    }

    val Mic: ImageVector by lazy {
        strokeIcon("Mic") {
            moveTo(12f, 3f); quadTo(15f, 3f, 15f, 6f); lineTo(15f, 11f)
            quadTo(15f, 14f, 12f, 14f); quadTo(9f, 14f, 9f, 11f)
            lineTo(9f, 6f); quadTo(9f, 3f, 12f, 3f); close()
            moveTo(5.5f, 11f); curveTo(5.5f, 14.59f, 8.41f, 17.5f, 12f, 17.5f)
            curveTo(15.59f, 17.5f, 18.5f, 14.59f, 18.5f, 11f)
            moveTo(12f, 17.5f); lineTo(12f, 21f)
            moveTo(9f, 21f); lineTo(15f, 21f)
        }
    }

    val Camera: ImageVector by lazy {
        strokeIcon("Camera") {
            moveTo(4f, 7f); lineTo(7.5f, 7f); lineTo(9.2f, 4.5f); lineTo(14.8f, 4.5f)
            lineTo(16.5f, 7f); lineTo(20f, 7f); quadTo(21.5f, 7f, 21.5f, 8.5f)
            lineTo(21.5f, 18.5f); quadTo(21.5f, 20f, 20f, 20f)
            lineTo(4f, 20f); quadTo(2.5f, 20f, 2.5f, 18.5f)
            lineTo(2.5f, 8.5f); quadTo(2.5f, 7f, 4f, 7f); close()
            moveTo(12f, 16.5f); arcTo(3.5f, 3.5f, 0f, true, true, 12.01f, 16.5f)
        }
    }

    val Image: ImageVector by lazy {
        strokeIcon("Image") {
            moveTo(5f, 4f); lineTo(19f, 4f); quadTo(21f, 4f, 21f, 6f)
            lineTo(21f, 18f); quadTo(21f, 20f, 19f, 20f)
            lineTo(5f, 20f); quadTo(3f, 20f, 3f, 18f)
            lineTo(3f, 6f); quadTo(3f, 4f, 5f, 4f); close()
            moveTo(3.5f, 16.5f); lineTo(8.5f, 11.5f); lineTo(13f, 16f)
            lineTo(16f, 13f); lineTo(20.5f, 17.5f)
            moveTo(8.5f, 9f); arcTo(1.2f, 1.2f, 0f, true, true, 8.51f, 9f)
        }
    }

    val PlayCircle: ImageVector by lazy {
        strokeIcon("PlayCircle") {
            moveTo(12f, 21f); arcTo(9f, 9f, 0f, true, true, 12.01f, 21f)
            moveTo(10f, 8.5f); lineTo(16f, 12f); lineTo(10f, 15.5f); close()
        }
    }

    val AttachFile: ImageVector by lazy {
        strokeIcon("AttachFile") {
            moveTo(20.5f, 10.5f); lineTo(11.3f, 19.7f)
            curveTo(9.1f, 21.9f, 5.5f, 21.9f, 3.3f, 19.7f)
            curveTo(1.1f, 17.5f, 1.1f, 13.9f, 3.3f, 11.7f)
            lineTo(13.2f, 1.8f)
            curveTo(14.7f, 0.3f, 17.1f, 0.3f, 18.6f, 1.8f)
            curveTo(20.1f, 3.3f, 20.1f, 5.7f, 18.6f, 7.2f)
            lineTo(9.4f, 16.4f)
            curveTo(8.6f, 17.2f, 7.4f, 17.2f, 6.6f, 16.4f)
            curveTo(5.8f, 15.6f, 5.8f, 14.4f, 6.6f, 13.6f)
            lineTo(14.5f, 5.7f)
        }
    }

    val Refresh: ImageVector by lazy {
        strokeIcon("Refresh") {
            moveTo(20f, 11f); curveTo(19.5f, 6.8f, 16f, 3.5f, 11.7f, 3.5f)
            curveTo(7.1f, 3.5f, 3.5f, 7.2f, 3.5f, 11.8f)
            curveTo(3.5f, 16.4f, 7.1f, 20f, 11.7f, 20f)
            curveTo(15.1f, 20f, 18f, 17.9f, 19.2f, 15f)
            moveTo(20.5f, 5.5f); lineTo(20.5f, 11f); lineTo(15f, 11f)
        }
    }

    val Folder: ImageVector by lazy {
        strokeIcon("Folder") {
            moveTo(3f, 7f); quadTo(3f, 5f, 5f, 5f); lineTo(9.5f, 5f)
            lineTo(11.5f, 7.5f); lineTo(19f, 7.5f); quadTo(21f, 7.5f, 21f, 9.5f)
            lineTo(21f, 18f); quadTo(21f, 20f, 19f, 20f)
            lineTo(5f, 20f); quadTo(3f, 20f, 3f, 18f); close()
        }
    }

    val Document: ImageVector by lazy {
        strokeIcon("Document") {
            moveTo(6f, 3f); lineTo(14f, 3f); lineTo(19f, 8f); lineTo(19f, 19f)
            quadTo(19f, 21f, 17f, 21f); lineTo(6f, 21f); quadTo(4f, 21f, 4f, 19f)
            lineTo(4f, 5f); quadTo(4f, 3f, 6f, 3f); close()
            moveTo(14f, 3f); lineTo(14f, 8f); lineTo(19f, 8f)
            moveTo(8f, 13f); lineTo(15f, 13f)
            moveTo(8f, 17f); lineTo(13f, 17f)
        }
    }

    val Globe: ImageVector by lazy {
        strokeIcon("Globe") {
            moveTo(12f, 21f); arcTo(9f, 9f, 0f, true, true, 12.01f, 21f)
            moveTo(3f, 12f); lineTo(21f, 12f)
            moveTo(12f, 3f); curveTo(14.6f, 5.8f, 16f, 8.8f, 16f, 12f)
            curveTo(16f, 15.2f, 14.6f, 18.2f, 12f, 21f)
            curveTo(9.4f, 18.2f, 8f, 15.2f, 8f, 12f)
            curveTo(8f, 8.8f, 9.4f, 5.8f, 12f, 3f); close()
        }
    }

    val Heart: ImageVector by lazy {
        strokeIcon("Heart") {
            moveTo(12f, 20.5f)
            curveTo(12f, 20.5f, 4f, 15.2f, 4f, 9.2f)
            curveTo(4f, 6.2f, 6.3f, 4f, 9f, 4f)
            curveTo(10.7f, 4f, 11.7f, 4.9f, 12f, 5.8f)
            curveTo(12.3f, 4.9f, 13.3f, 4f, 15f, 4f)
            curveTo(17.7f, 4f, 20f, 6.2f, 20f, 9.2f)
            curveTo(20f, 15.2f, 12f, 20.5f, 12f, 20.5f); close()
        }
    }

    val Person: ImageVector by lazy {
        strokeIcon("Person") {
            moveTo(12f, 11.5f); arcTo(3.8f, 3.8f, 0f, true, true, 12.01f, 11.5f)
            moveTo(4.5f, 20.5f); curveTo(4.5f, 16.8f, 7.8f, 14.5f, 12f, 14.5f)
            curveTo(16.2f, 14.5f, 19.5f, 16.8f, 19.5f, 20.5f)
        }
    }

    val Cloud: ImageVector by lazy {
        strokeIcon("Cloud") {
            moveTo(6.5f, 19f); lineTo(17.5f, 19f)
            curveTo(20f, 19f, 21.5f, 17.2f, 21.5f, 15f)
            curveTo(21.5f, 12.9f, 20f, 11.2f, 17.9f, 11f)
            curveTo(17.4f, 7.4f, 14.4f, 5f, 11f, 5f)
            curveTo(7.4f, 5f, 4.7f, 7.8f, 4.5f, 11.2f)
            curveTo(3f, 11.9f, 2.5f, 13.4f, 2.5f, 15f)
            curveTo(2.5f, 17.3f, 4.3f, 19f, 6.5f, 19f); close()
        }
    }

    val Clock: ImageVector by lazy {
        strokeIcon("Clock") {
            moveTo(12f, 21f); arcTo(9f, 9f, 0f, true, true, 12.01f, 21f)
            moveTo(12f, 7f); lineTo(12f, 12f); lineTo(15.5f, 14f)
        }
    }

    val Fingerprint: ImageVector by lazy {
        strokeIcon("Fingerprint") {
            moveTo(7f, 10.5f); curveTo(7f, 7.5f, 9.2f, 5.2f, 12f, 5.2f)
            curveTo(14.8f, 5.2f, 17f, 7.5f, 17f, 10.5f)
            curveTo(17f, 14.5f, 15.8f, 17.5f, 14f, 20f)
            moveTo(10f, 11f); curveTo(10f, 9.6f, 10.9f, 8.6f, 12f, 8.6f)
            curveTo(13.1f, 8.6f, 14f, 9.6f, 14f, 11f)
            curveTo(14f, 14.5f, 12.8f, 17.2f, 11f, 19.5f)
            moveTo(12f, 11.5f); curveTo(12f, 14f, 10.7f, 16.5f, 8.8f, 18.5f)
        }
    }
}
