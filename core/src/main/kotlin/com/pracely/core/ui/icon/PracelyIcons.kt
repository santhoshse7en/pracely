package com.pracely.core.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Pracely icon family — one stroke, one personality.
 * Rounded hub · runway airport · outline truck · curved return · home+check delivered.
 */
@Suppress("TooManyFunctions") // Icon catalog — one builder per glyph.
object PracelyIcons {
    val Hub: ImageVector by lazy { hub() }
    val Airport: ImageVector by lazy { airport() }
    val Truck: ImageVector by lazy { truck() }
    val Return: ImageVector by lazy { returnArrow() }
    val Delivered: ImageVector by lazy { delivered() }
    val Package: ImageVector by lazy { packageBox() }
    val Shield: ImageVector by lazy { shield() }
    val Shoe: ImageVector by lazy { shoe() }
    val Laptop: ImageVector by lazy { laptop() }
    val Phone: ImageVector by lazy { phone() }
    val CreditCard: ImageVector by lazy { creditCard() }
    val IdCard: ImageVector by lazy { idCard() }

    private val stroke = SolidColor(Color.Black)
    private const val WIDTH = 1.6f

    private fun hub(): ImageVector = ImageVector.Builder(
        name = "Pracely.Hub",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = stroke,
            strokeLineWidth = WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            fill = null,
        ) {
            // Soft-cornered building.
            moveTo(5.5f, 20f)
            lineTo(5.5f, 9f)
            lineTo(7.5f, 7.2f)
            lineTo(16.5f, 7.2f)
            lineTo(18.5f, 9f)
            lineTo(18.5f, 20f)
            moveTo(9.2f, 20f)
            lineTo(9.2f, 13.6f)
            lineTo(10.4f, 12.5f)
            lineTo(13.6f, 12.5f)
            lineTo(14.8f, 13.6f)
            lineTo(14.8f, 20f)
            moveTo(8f, 10.4f)
            horizontalLineTo(10.2f)
            moveTo(13.8f, 10.4f)
            horizontalLineTo(16f)
        }
    }.build()

    private fun airport(): ImageVector = ImageVector.Builder(
        name = "Pracely.Airport",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = stroke,
            strokeLineWidth = WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            fill = null,
        ) {
            // Runway arc (approximated) + plane.
            moveTo(4f, 18f)
            lineTo(8f, 16.2f)
            lineTo(12f, 15.4f)
            lineTo(16f, 16.2f)
            lineTo(20f, 18f)
            moveTo(12f, 6.2f)
            lineTo(12f, 13.5f)
            moveTo(12f, 8f)
            lineTo(7.8f, 10.4f)
            moveTo(12f, 8f)
            lineTo(16.2f, 10.4f)
            moveTo(12f, 13.5f)
            lineTo(10.4f, 16.2f)
            moveTo(12f, 13.5f)
            lineTo(13.6f, 16.2f)
        }
    }.build()

    private fun truck(): ImageVector = ImageVector.Builder(
        name = "Pracely.Truck",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = stroke,
            strokeLineWidth = WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            fill = null,
        ) {
            moveTo(3.5f, 15.6f)
            lineTo(3.5f, 8.6f)
            lineTo(4.6f, 7.6f)
            lineTo(13.4f, 7.6f)
            lineTo(13.4f, 15.6f)
            moveTo(13.4f, 11f)
            lineTo(17f, 11f)
            lineTo(20.4f, 14.2f)
            lineTo(20.4f, 15.6f)
            moveTo(7.4f, 17.7f)
            curveTo(7.4f, 16.6f, 8.3f, 15.8f, 9.3f, 15.8f)
            curveTo(10.3f, 15.8f, 11.2f, 16.6f, 11.2f, 17.7f)
            curveTo(11.2f, 18.8f, 10.3f, 19.6f, 9.3f, 19.6f)
            curveTo(8.3f, 19.6f, 7.4f, 18.8f, 7.4f, 17.7f)
            close()
            moveTo(16f, 17.7f)
            curveTo(16f, 16.6f, 16.9f, 15.8f, 17.9f, 15.8f)
            curveTo(18.9f, 15.8f, 19.8f, 16.6f, 19.8f, 17.7f)
            curveTo(19.8f, 18.8f, 18.9f, 19.6f, 17.9f, 19.6f)
            curveTo(16.9f, 19.6f, 16f, 18.8f, 16f, 17.7f)
            close()
            moveTo(11.2f, 15.6f)
            lineTo(16f, 15.6f)
        }
    }.build()

    private fun returnArrow(): ImageVector = ImageVector.Builder(
        name = "Pracely.Return",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = stroke,
            strokeLineWidth = WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            fill = null,
        ) {
            moveTo(8.6f, 7.2f)
            lineTo(5f, 11f)
            lineTo(8.6f, 14.8f)
            moveTo(5.6f, 11f)
            lineTo(14.2f, 11f)
            curveTo(17.8f, 11f, 19.2f, 12.6f, 19.2f, 15.2f)
            curveTo(19.2f, 17.6f, 17.4f, 18.8f, 15f, 18.8f)
            lineTo(11.5f, 18.8f)
        }
    }.build()

    private fun delivered(): ImageVector = ImageVector.Builder(
        name = "Pracely.Delivered",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = stroke,
            strokeLineWidth = WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            fill = null,
        ) {
            moveTo(4.4f, 11.2f)
            lineTo(12f, 5.4f)
            lineTo(19.6f, 11.2f)
            moveTo(6.2f, 10.4f)
            lineTo(6.2f, 18.4f)
            lineTo(7.2f, 19.4f)
            lineTo(16.8f, 19.4f)
            lineTo(17.8f, 18.4f)
            lineTo(17.8f, 10.4f)
            moveTo(9.2f, 14.6f)
            lineTo(11.1f, 16.5f)
            lineTo(15.3f, 11.7f)
        }
    }.build()

    private fun packageBox(): ImageVector = ImageVector.Builder(
        name = "Pracely.Package",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = stroke,
            strokeLineWidth = WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            fill = null,
        ) {
            moveTo(5f, 9.2f)
            lineTo(12f, 5.4f)
            lineTo(19f, 9.2f)
            lineTo(19f, 16.6f)
            lineTo(12f, 20.4f)
            lineTo(5f, 16.6f)
            close()
            moveTo(12f, 5.4f)
            lineTo(12f, 12.6f)
            moveTo(5f, 9.2f)
            lineTo(12f, 12.6f)
            lineTo(19f, 9.2f)
        }
    }.build()

    private fun shield(): ImageVector = ImageVector.Builder(
        name = "Pracely.Shield",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = stroke,
            strokeLineWidth = WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            fill = null,
        ) {
            moveTo(12f, 3.2f)
            lineTo(5.5f, 6.2f)
            lineTo(5.5f, 11.8f)
            curveTo(5.5f, 16.2f, 8.4f, 19.6f, 12f, 20.8f)
            curveTo(15.6f, 19.6f, 18.5f, 16.2f, 18.5f, 11.8f)
            lineTo(18.5f, 6.2f)
            close()
            moveTo(9.2f, 12.2f)
            lineTo(11.1f, 14.1f)
            lineTo(15f, 10.2f)
        }
    }.build()

    private fun shoe(): ImageVector = ImageVector.Builder(
        name = "Pracely.Shoe",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = stroke,
            strokeLineWidth = WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            fill = null,
        ) {
            moveTo(3.5f, 14.2f)
            lineTo(6.2f, 12.4f)
            lineTo(10.8f, 11.6f)
            lineTo(14.6f, 10.2f)
            lineTo(18.2f, 10.8f)
            lineTo(20.5f, 13.6f)
            lineTo(20.5f, 15.8f)
            lineTo(4.2f, 15.8f)
            curveTo(3.6f, 15.8f, 3.5f, 15.2f, 3.5f, 14.2f)
            close()
            moveTo(8.2f, 15.8f)
            lineTo(8.2f, 17.4f)
            moveTo(12.2f, 15.8f)
            lineTo(12.2f, 17.4f)
            moveTo(16.2f, 15.8f)
            lineTo(16.2f, 17.4f)
        }
    }.build()

    private fun laptop(): ImageVector = ImageVector.Builder(
        name = "Pracely.Laptop",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = stroke,
            strokeLineWidth = WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            fill = null,
        ) {
            moveTo(5f, 6.5f)
            lineTo(5.8f, 5.6f)
            lineTo(18.2f, 5.6f)
            lineTo(19f, 6.5f)
            lineTo(19f, 14.8f)
            lineTo(5f, 14.8f)
            close()
            moveTo(3.5f, 17.2f)
            lineTo(20.5f, 17.2f)
            moveTo(7.5f, 17.2f)
            lineTo(8.2f, 18.6f)
            lineTo(15.8f, 18.6f)
            lineTo(16.5f, 17.2f)
        }
    }.build()

    private fun phone(): ImageVector = ImageVector.Builder(
        name = "Pracely.Phone",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = stroke,
            strokeLineWidth = WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            fill = null,
        ) {
            moveTo(8.2f, 3.8f)
            lineTo(15.8f, 3.8f)
            curveTo(16.7f, 3.8f, 17.2f, 4.4f, 17.2f, 5.2f)
            lineTo(17.2f, 18.8f)
            curveTo(17.2f, 19.6f, 16.7f, 20.2f, 15.8f, 20.2f)
            lineTo(8.2f, 20.2f)
            curveTo(7.3f, 20.2f, 6.8f, 19.6f, 6.8f, 18.8f)
            lineTo(6.8f, 5.2f)
            curveTo(6.8f, 4.4f, 7.3f, 3.8f, 8.2f, 3.8f)
            close()
            moveTo(10.5f, 17.6f)
            lineTo(13.5f, 17.6f)
        }
    }.build()

    private fun creditCard(): ImageVector = ImageVector.Builder(
        name = "Pracely.CreditCard",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = stroke,
            strokeLineWidth = WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            fill = null,
        ) {
            moveTo(3.8f, 7.2f)
            lineTo(20.2f, 7.2f)
            lineTo(20.2f, 16.8f)
            lineTo(3.8f, 16.8f)
            close()
            moveTo(3.8f, 10.2f)
            lineTo(20.2f, 10.2f)
            moveTo(6.2f, 13.8f)
            lineTo(10.2f, 13.8f)
        }
    }.build()

    private fun idCard(): ImageVector = ImageVector.Builder(
        name = "Pracely.IdCard",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = stroke,
            strokeLineWidth = WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            fill = null,
        ) {
            moveTo(3.8f, 6.5f)
            lineTo(20.2f, 6.5f)
            lineTo(20.2f, 17.5f)
            lineTo(3.8f, 17.5f)
            close()
            moveTo(8f, 10.2f)
            curveTo(8f, 9.3f, 8.7f, 8.6f, 9.6f, 8.6f)
            curveTo(10.5f, 8.6f, 11.2f, 9.3f, 11.2f, 10.2f)
            curveTo(11.2f, 11.1f, 10.5f, 11.8f, 9.6f, 11.8f)
            curveTo(8.7f, 11.8f, 8f, 11.1f, 8f, 10.2f)
            close()
            moveTo(13.2f, 9.4f)
            lineTo(17.4f, 9.4f)
            moveTo(13.2f, 12.2f)
            lineTo(17.4f, 12.2f)
            moveTo(7.4f, 14.4f)
            lineTo(11.8f, 14.4f)
        }
    }.build()
}
