package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Iconos de trazo de las láminas C, sobre una rejilla de 24. */
internal object CaseteIcons {
    val Down = stroke("M6 9.5l6 6 6-6")
    val Back = stroke("M14.5 6l-6 6 6 6")
    val Up = stroke("M6 14.5l6-6 6 6")
    val Heart = stroke(HEART)
    val HeartFilled = filled(HEART)
    val Previous = filled("M18 6v12l-9-6z", "M6 6v12")
    val Next = filled("M6 6v12l9-6z", "M18 6v12")
    val Play = filled("M8 5.5v13l11-6.5z")
    val Pause = stroke("M8 5v14M16 5v14", width = 4f)
    val Repeat = stroke("M4 11V9.5A2.5 2.5 0 0 1 6.5 7H19M16.5 4.5L19 7l-2.5 2.5M20 13v1.5a2.5 2.5 0 0 1-2.5 2.5H5M7.5 19.5L5 17l2.5-2.5")
    val Shuffle = stroke("M3 7h3.5c5 0 6 10 11 10H21M3 17h3.5c1.6 0 2.8-1 3.8-2.4M13.7 9.4C14.7 8 15.9 7 17.5 7H21M18.5 4.5L21 7l-2.5 2.5M18.5 14.5L21 17l-2.5 2.5")
    val Lyrics = stroke("M4 6h16M4 11h10M4 16h13")
    val Mic = stroke("M12 3.5a3 3 0 0 1 3 3V11a3 3 0 0 1-6 0V6.5a3 3 0 0 1 3-3zM5.5 11.5a6.5 6.5 0 0 0 13 0M12 18v3")
    val Sleep = stroke("M19 14.5A7.5 7.5 0 1 1 10 5a6 6 0 0 0 9 9.5z")
    val Queue = stroke("M4 6h16M4 11h16M4 16h8M16 14.5v5l4-2.5z")
    val Search = stroke("M4.5 11a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0-13 0M16 16l4.5 4.5")
    val Clock = stroke("M4 12a8 8 0 1 0 16 0a8 8 0 1 0-16 0M12 7.5V12l3 2")
    val Check = stroke("M5 12.5l4.5 4.5L19 7.5")
    val Download = stroke("M12 4v11M7.5 11L12 15.5 16.5 11M5 20h14")
    val Note = stroke("M9 18V6l10-2v12M4 18a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0M14 16a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0")
    val Sliders = stroke("M4 7h9M17 7h3M4 17h3M11 17h9M12.8 7a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0-4.4 0M6.8 17a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0-4.4 0")
    val More = stroke("M12 5.5v.01M12 12v.01M12 18.5v.01", width = 3.2f)
    val Plus = stroke("M12 5v14M5 12h14")
    val Close = stroke("M6 6l12 12M18 6L6 18")
    val Folder = stroke("M4 18.5V6h5.5l2 2.5H20v10z")
    val Trash = stroke("M5 7h14M9.5 7V4.5h5V7M7 7l1 12.5h8L17 7")
    val Drag = stroke("M5 9h14M5 15h14")
    val Forward = stroke("M9.5 6l6 6-6 6")

    private const val HEART = "M12 19.5S4 15 4 9.3A4.3 4.3 0 0 1 12 7a4.3 4.3 0 0 1 8 2.3C20 15 12 19.5 12 19.5z"

    private fun stroke(path: String, width: Float = 2f): ImageVector =
        builder().addCaseteStroke(path, width).build()

    private fun filled(vararg paths: String): ImageVector {
        val builder = builder()
        paths.forEach {
            builder.addPath(
                pathData = addPathNodes(it),
                fill = SolidColor(Color.Black),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return builder.build()
    }

    private fun builder() = ImageVector.Builder(
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )

    private fun ImageVector.Builder.addCaseteStroke(path: String, width: Float) = addPath(
        pathData = addPathNodes(path),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    )
}
