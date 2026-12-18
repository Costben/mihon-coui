package eu.kanade.presentation.more

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * ColorOS 17 dual-tone filled icon geometry (24dp viewport, 0.38f secondary + 1f primary,
 * EvenOdd cutouts on translucent base layers) matching [io.github.suqi8.coui.kmp.icon.COUIIcons.DualTone].
 */
internal object CouiMoreIcons {
    private const val SECONDARY_ALPHA = 0.38f

    private data class VectorLayer(
        val path: String,
        val alpha: Float = 1f,
        val evenOdd: Boolean = false,
    )

    private fun dualToneVector(
        name: String,
        layers: List<VectorLayer>,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val fill = SolidColor(Color.Black)
        for (layer in layers) {
            addPath(
                pathData = addPathNodes(layer.path),
                fill = fill,
                fillAlpha = layer.alpha,
                pathFillType = if (layer.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
            )
        }
    }.build()

    private fun circlePath(cx: Float, cy: Float, r: Float): String =
        "M${cx - r},$cy" +
            "A$r,$r 0 1,0 ${cx + r},$cy" +
            "A$r,$r 0 1,0 ${cx - r},${cy}Z"

    private fun roundedRectPath(x: Float, y: Float, w: Float, h: Float, r: Float): String {
        val right = x + w
        val bottom = y + h
        val rr = r.coerceAtMost(minOf(w, h) / 2f)
        return "M${x + rr},$y" +
            "H${right - rr}" +
            "Q$right,$y $right,${y + rr}" +
            "V${bottom - rr}" +
            "Q$right,$bottom ${right - rr},$bottom" +
            "H${x + rr}" +
            "Q$x,$bottom $x,${bottom - rr}" +
            "V${y + rr}" +
            "Q$x,$y ${x + rr},${y}Z"
    }

    /** 仅显示已下载：柔透云朵主体 + 实心离线/下降指示胶囊与斜杠。 */
    val DownloadedOnly: ImageVector by lazy {
        val cloud = "M6.5,19.4C4.0,19.4 2.2,17.55 2.2,15.15C2.2,13.05 3.7,11.3 5.75,10.95" +
            "C6.35,7.45 9.35,4.9 12.9,4.9C16.65,4.9 19.75,7.65 20.15,11.3" +
            "C21.35,11.85 22.15,13.1 22.15,14.6C22.15,17.25 20.1,19.4 17.45,19.4H6.5Z"
        val fg = "M12.0,9.5C12.55,9.5 13.0,9.95 13.0,10.5V13.85L14.45,12.4" +
            "C14.84,12.01 15.47,12.01 15.86,12.4C16.25,12.79 16.25,13.42 15.86,13.81" +
            "L12.7,16.96C12.31,17.35 11.69,17.35 11.3,16.96L8.14,13.81" +
            "C7.75,13.42 7.75,12.79 8.14,12.4C8.53,12.01 9.16,12.01 9.55,12.4" +
            "L11.0,13.85V10.5C11.0,9.95 11.45,9.5 12.0,9.5Z"
        dualToneVector(
            name = "CouiMore.DownloadedOnly",
            layers = listOf(
                VectorLayer(path = cloud + fg, alpha = SECONDARY_ALPHA, evenOdd = true),
                VectorLayer(path = fg),
            ),
        )
    }

    /** 无痕模式：柔透礼帽与帽檐 + 实心双圆镜片与鼻梁。 */
    val Incognito: ImageVector by lazy {
        val hat = "M6.1,10.25L7.55,5.15C7.85,4.1 8.8,3.45 9.9,3.55L12.0,3.85L14.1,3.55" +
            "C15.2,3.45 16.15,4.1 16.45,5.15L17.9,10.25H6.1Z"
        val brim = roundedRectPath(2.4f, 10.6f, 19.2f, 2.2f, 1.1f)
        val glasses = circlePath(7.6f, 17.15f, 3.25f) +
            circlePath(16.4f, 17.15f, 3.25f) +
            roundedRectPath(9.9f, 16.15f, 4.2f, 1.75f, 0.875f)
        dualToneVector(
            name = "CouiMore.Incognito",
            layers = listOf(
                VectorLayer(path = hat + brim, alpha = SECONDARY_ALPHA),
                VectorLayer(path = glasses),
            ),
        )
    }

    /** 分类：柔透后层签卡 + 实心前层圆角分类卡与镂空孔。 */
    val Categories: ImageVector by lazy {
        val backTag = "M7.6,3.2H12.4C13.15,3.2 13.85,3.5 14.35,4.0L20.3,9.95" +
            "C21.2,10.85 21.2,12.3 20.3,13.2L16.2,17.3C15.3,18.2 13.85,18.2 12.95,17.3" +
            "L7.0,11.35C6.5,10.85 6.2,10.15 6.2,9.4V4.6C6.2,3.83 6.83,3.2 7.6,3.2Z"
        val frontTag = "M4.5,6.8C3.55,6.8 2.8,7.55 2.8,8.5V12.8C2.8,13.45 3.05,14.05 3.5,14.5" +
            "L9.6,20.6C10.5,21.5 11.95,21.5 12.85,20.6L16.95,16.5C17.85,15.6 17.85,14.15 16.95,13.25" +
            "L10.85,7.15C10.4,6.7 9.8,6.8 9.15,6.8H4.5Z"
        val hole = circlePath(7.05f, 10.75f, 1.5f)
        dualToneVector(
            name = "CouiMore.Categories",
            layers = listOf(
                VectorLayer(path = backTag + frontTag, alpha = SECONDARY_ALPHA, evenOdd = true),
                VectorLayer(path = frontTag + hole, evenOdd = true),
            ),
        )
    }

    /** 统计：柔透圆角图表底板 + 三柱实心递增柱状条。 */
    val Stats: ImageVector by lazy {
        val card = roundedRectPath(3.0f, 3.0f, 18.0f, 18.0f, 4.5f)
        val bars = roundedRectPath(6.6f, 12.2f, 2.5f, 5.2f, 1.25f) +
            roundedRectPath(10.75f, 7.2f, 2.5f, 10.2f, 1.25f) +
            roundedRectPath(14.9f, 9.8f, 2.5f, 7.6f, 1.25f)
        dualToneVector(
            name = "CouiMore.Stats",
            layers = listOf(
                VectorLayer(path = card + bars, alpha = SECONDARY_ALPHA, evenOdd = true),
                VectorLayer(path = bars),
            ),
        )
    }

    /** 数据与存储：柔透上层机身与底座 + 实心前驱存储槽与指示灯。 */
    val Storage: ImageVector by lazy {
        val upper = roundedRectPath(3.2f, 3.4f, 17.6f, 8.2f, 3.2f)
        val lower = roundedRectPath(3.2f, 12.8f, 17.6f, 7.8f, 3.2f)
        val dotUpper = circlePath(7.0f, 7.5f, 1.35f)
        val lineUpper = roundedRectPath(10.2f, 6.55f, 7.2f, 1.9f, 0.95f)
        val dotLower = circlePath(7.0f, 16.7f, 1.35f)
        val lineLower = roundedRectPath(10.2f, 15.75f, 7.2f, 1.9f, 0.95f)
        dualToneVector(
            name = "CouiMore.Storage",
            layers = listOf(
                VectorLayer(path = upper + dotUpper + lineUpper, alpha = SECONDARY_ALPHA, evenOdd = true),
                VectorLayer(path = lower + dotLower + lineLower, alpha = 0.88f, evenOdd = true),
                VectorLayer(path = dotUpper + lineUpper + dotLower + lineLower),
            ),
        )
    }

    /** 支持我们：柔透大圆角底托 + 实心立体双瓣爱心。 */
    val Support: ImageVector by lazy {
        val base = roundedRectPath(2.8f, 3.2f, 18.4f, 17.6f, 5.2f)
        val heart = "M12.0,9.0C11.2,7.45 9.75,6.7 8.35,6.7C6.45,6.7 5.1,8.2 5.1,10.2" +
            "C5.1,13.55 8.9,16.15 11.4,18.05C11.75,18.32 12.25,18.32 12.6,18.05" +
            "C15.1,16.15 18.9,13.55 18.9,10.2C18.9,8.2 17.55,6.7 15.65,6.7" +
            "C14.25,6.7 12.8,7.45 12.0,9.0Z"
        dualToneVector(
            name = "CouiMore.Support",
            layers = listOf(
                VectorLayer(path = base + heart, alpha = SECONDARY_ALPHA, evenOdd = true),
                VectorLayer(path = heart),
            ),
        )
    }

    /** 帮助：柔透圆角气泡/徽章 + 实心圆润问号与圆点。 */
    val Help: ImageVector by lazy {
        val badge = circlePath(12f, 12f, 9.5f)
        val qStem = "M9.05,9.35C9.2,7.55 10.55,6.45 12.25,6.45C13.95,6.45 15.15,7.45 15.15,8.95" +
            "C15.15,10.05 14.45,10.75 13.45,11.3C12.75,11.7 12.45,12.1 12.45,12.85V13.2" +
            "C12.45,13.78 11.98,14.25 11.4,14.25C10.82,14.25 10.35,13.78 10.35,13.2V12.5" +
            "C10.35,11.2 11.0,10.45 11.95,9.9C12.65,9.5 12.95,9.25 12.95,8.8" +
            "C12.95,8.3 12.55,8.05 12.05,8.05C11.4,8.05 11.0,8.45 10.9,9.2" +
            "C10.82,9.75 10.35,10.12 9.8,10.05C9.25,9.98 8.98,9.82 9.05,9.35Z"
        val qDot = circlePath(11.4f, 16.55f, 1.2f)
        dualToneVector(
            name = "CouiMore.Help",
            layers = listOf(
                VectorLayer(path = badge + qStem + qDot, alpha = SECONDARY_ALPHA, evenOdd = true),
                VectorLayer(path = qStem + qDot),
            ),
        )
    }
}
