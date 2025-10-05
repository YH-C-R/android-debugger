package com.android.debugger.ui.theme

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/**
 * A shape that is a rectangle with a half-circle on the left side.
 */
class RectangleWithHalfCircleShape : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path().apply {
            // The radius of the half-circle is half the height of the shape.
            val radius = size.height / 2f

            // Start at the top right of the shape.
            moveTo(size.width, 0f)
            // Draw a line to the top left of the rectangular part.
            lineTo(radius, 0f)

            // Draw the half-circle on the left side.
            arcTo(
                // create a square with the given radius.
                rect = Rect(
                    left = 0f, // start point of the square
                    top = 0f,
                    right = size.height, // diameter
                    bottom = size.height
                ),
                startAngleDegrees = 90f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )

            // Draw a line to the bottom right of the shape.
            lineTo(radius, size.height)
            // Draw a line to the bottom right of the shape.
            lineTo(size.width, size.height)

            // Close the path to form the complete shape.
            close()
        }
        return Outline.Generic(path)
    }
}
