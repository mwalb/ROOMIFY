package org.com.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val RoomifyLogoNavy = Color(0xFF1A237E)
private val RoomifyLogoAmber = Color(0xFFFFB300)
val RoomifyLogoCream = Color(0xFFFFF8EC)

/**
 * Official Roomify brand vector matching roomify_logo.svg with transparent background.
 */
val RoomifyLogoVector: ImageVector
    get() {
        if (_roomifyLogoVector != null) return _roomifyLogoVector!!
        _roomifyLogoVector = ImageVector.Builder(
            name = "RoomifyLogo",
            defaultWidth = 296.dp,
            defaultHeight = 296.dp,
            viewportWidth = 296f,
            viewportHeight = 296f
        ).apply {
            group(
                translationX = -194f,
                translationY = -27f
            ) {
                // Navy map pin body
                path(fill = SolidColor(RoomifyLogoNavy)) {
                    moveTo(340f, 268f)
                    curveTo(300f, 226f, 238f, 194f, 240f, 140f)
                    curveTo(242f, 82f, 288f, 40f, 342f, 42f)
                    curveTo(396f, 44f, 442f, 86f, 440f, 142f)
                    curveTo(438f, 194f, 380f, 226f, 340f, 268f)
                    close()
                }

                // Amber dashed outer contour (5 De Casteljau segments)
                path(
                    stroke = SolidColor(RoomifyLogoAmber),
                    strokeLineWidth = 3f,
                    strokeLineCap = StrokeCap.Round
                ) {
                    moveTo(346f, 275f)
                    curveTo(318.24f, 245.16f, 280.85f, 220.61f, 261.23f, 190.33f)
                }
                path(
                    stroke = SolidColor(RoomifyLogoAmber),
                    strokeLineWidth = 3f,
                    strokeLineCap = StrokeCap.Round
                ) {
                    moveTo(254.50f, 178.11f)
                    curveTo(250.01f, 168.20f, 247.57f, 157.61f, 248f, 146f)
                    curveTo(248.34f, 136.48f, 249.89f, 127.42f, 252.50f, 118.94f)
                }
                path(
                    stroke = SolidColor(RoomifyLogoAmber),
                    strokeLineWidth = 3f,
                    strokeLineCap = StrokeCap.Round
                ) {
                    moveTo(258.52f, 103.93f)
                    curveTo(271.92f, 77.12f, 296.91f, 58.19f, 326.89f, 52.10f)
                }
                path(
                    stroke = SolidColor(RoomifyLogoAmber),
                    strokeLineWidth = 3f,
                    strokeLineCap = StrokeCap.Round
                ) {
                    moveTo(336.97f, 50.56f)
                    curveTo(340.59f, 50.19f, 344.27f, 50f, 348f, 50f)
                    curveTo(386.34f, 51.42f, 419.64f, 72.00f, 435.73f, 103.86f)
                }
                path(
                    stroke = SolidColor(RoomifyLogoAmber),
                    strokeLineWidth = 3f,
                    strokeLineCap = StrokeCap.Round
                ) {
                    moveTo(440.99f, 116.50f)
                    curveTo(444.24f, 126.24f, 446f, 136.80f, 446f, 148f)
                }

                // Amber roof chevron
                path(
                    stroke = SolidColor(RoomifyLogoAmber),
                    strokeLineWidth = 12f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round
                ) {
                    moveTo(296f, 105f)
                    lineTo(342f, 71f)
                    lineTo(388f, 105f)
                }

                // Stylized R + Amber arched door + Navy doorknob
                group(
                    translationX = 293.7f,
                    translationY = 202f,
                    scaleX = 0.058f,
                    scaleY = -0.058f
                ) {
                    path(
                        fill = SolidColor(Color.White),
                        pathFillType = PathFillType.EvenOdd
                    ) {
                        moveTo(144f, 0f)
                        quadTo(127f, 0f, 118f, 20f)
                        quadTo(110f, 40f, 110f, 51f)
                        quadTo(110f, 84f, 143f, 88f)
                        quadTo(191f, 92f, 235f, 106f)
                        quadTo(279f, 119f, 279f, 152f)
                        lineTo(280f, 1234f)
                        quadTo(280f, 1277f, 257f, 1296f)
                        quadTo(234f, 1315f, 201f, 1322f)
                        quadTo(168f, 1328f, 137f, 1331f)
                        quadTo(116f, 1333f, 108f, 1340f)
                        quadTo(101f, 1346f, 101f, 1368f)
                        quadTo(101f, 1379f, 110f, 1399f)
                        quadTo(118f, 1419f, 135f, 1419f)
                        quadTo(197f, 1419f, 238f, 1420f)
                        quadTo(279f, 1421f, 326f, 1421f)
                        quadTo(391f, 1421f, 467f, 1423f)
                        quadTo(543f, 1425f, 627f, 1427f)
                        quadTo(711f, 1429f, 800f, 1429f)
                        quadTo(979f, 1429f, 1106f, 1390f)
                        quadTo(1234f, 1350f, 1302f, 1266f)
                        quadTo(1369f, 1182f, 1369f, 1050f)
                        quadTo(1369f, 916f, 1316f, 838f)
                        quadTo(1263f, 760f, 1180f, 719f)
                        quadTo(1096f, 678f, 1003f, 654f)
                        quadTo(1102f, 644f, 1160f, 600f)
                        quadTo(1217f, 555f, 1251f, 489f)
                        quadTo(1286f, 423f, 1315f, 349f)
                        quadTo(1344f, 275f, 1387f, 206f)
                        quadTo(1421f, 141f, 1456f, 117f)
                        quadTo(1490f, 93f, 1527f, 89f)
                        quadTo(1563f, 85f, 1563f, 46f)
                        quadTo(1563f, 35f, 1554f, 18f)
                        quadTo(1546f, 0f, 1529f, 0f)
                        horizontalLineTo(1188f)
                        quadTo(1128f, 0f, 1090f, 45f)
                        quadTo(1052f, 90f, 1026f, 162f)
                        quadTo(1000f, 233f, 976f, 312f)
                        quadTo(953f, 392f, 922f, 464f)
                        quadTo(892f, 535f, 846f, 580f)
                        quadTo(800f, 625f, 728f, 625f)
                        horizontalLineTo(609f)
                        verticalLineTo(185f)
                        quadTo(609f, 142f, 637f, 122f)
                        quadTo(664f, 103f, 704f, 97f)
                        quadTo(743f, 91f, 779f, 88f)
                        quadTo(800f, 86f, 808f, 80f)
                        quadTo(815f, 74f, 815f, 51f)
                        quadTo(815f, 40f, 806f, 20f)
                        quadTo(798f, 0f, 781f, 0f)
                        close()

                        moveTo(609f, 711f)
                        horizontalLineTo(753f)
                        quadTo(836f, 711f, 898f, 740f)
                        quadTo(960f, 768f, 994f, 835f)
                        quadTo(1029f, 902f, 1029f, 1019f)
                        quadTo(1029f, 1121f, 1000f, 1191f)
                        quadTo(970f, 1261f, 908f, 1296f)
                        quadTo(846f, 1332f, 750f, 1332f)
                        horizontalLineTo(609f)
                        close()
                    }
                    path(fill = SolidColor(RoomifyLogoAmber)) {
                        moveTo(689f, 790f)
                        lineTo(689f, 1050f)
                        quadTo(689f, 1250f, 819f, 1250f)
                        quadTo(949f, 1250f, 949f, 1050f)
                        lineTo(949f, 790f)
                        close()
                    }
                    path(fill = SolidColor(RoomifyLogoNavy)) {
                        moveTo(869f, 960f)
                        arcToRelative(34f, 34f, 0f, true, false, 68f, 0f)
                        arcToRelative(34f, 34f, 0f, true, false, -68f, 0f)
                        close()
                    }
                }

                // Bottom navy wave
                path(
                    stroke = SolidColor(RoomifyLogoNavy),
                    strokeLineWidth = 5f,
                    strokeLineCap = StrokeCap.Round
                ) {
                    moveTo(294f, 292f)
                    quadTo(316f, 284f, 340f, 292f)
                    quadTo(364f, 300f, 388f, 291f)
                }

                // Bottom amber wave
                path(
                    stroke = SolidColor(RoomifyLogoAmber),
                    strokeLineWidth = 4f,
                    strokeLineCap = StrokeCap.Round
                ) {
                    moveTo(272f, 306f)
                    quadTo(296f, 300f, 318f, 306f)
                }
            }
        }.build()
        return _roomifyLogoVector!!
    }

private var _roomifyLogoVector: ImageVector? = null

/**
 * Reusable Roomify brand logo.
 *
 * - On light backgrounds, keep [showBadge] = false for a crisp transparent emblem.
 * - On dark navy surfaces (such as sidebars and splash screens), set [showBadge] = true
 *   to render the emblem inside a warm cream (#FFF8EC) badge matching roomify_logo.svg.
 */
@Composable
fun RoomifyLogo(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    contentDescription: String = "Roomify Logo",
    showBadge: Boolean = false,
    badgeColor: Color = RoomifyLogoCream,
    badgeShape: Shape = CircleShape,
    badgePadding: Dp = (size * 0.10f).coerceAtLeast(3.dp)
) {
    if (showBadge) {
        Surface(
            modifier = modifier.size(size),
            shape = badgeShape,
            color = badgeColor,
            border = BorderStroke(1.dp, RoomifyLogoAmber.copy(alpha = 0.35f)),
            shadowElevation = 2.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(badgePadding),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = RoomifyLogoVector,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    } else {
        Image(
            imageVector = RoomifyLogoVector,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size)
        )
    }
}
