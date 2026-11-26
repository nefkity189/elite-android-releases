package com.elite.sch.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * Geometria do logotipo Elite v2 (grade 190 x 48). A inclinação de 12 graus JÁ está nas coordenadas:
 * não aplique skew/shear. Fonte da verdade: logo/screen.html. NÃO COMPILADO pelo designer: confira no build.
 */
object EliteWordmarkGeometry {
    const val VIEW_W = 190f
    const val VIEW_H = 48f
    val E1_BODY = listOf(10.2f to 0f, 46.2f to 0f, 44.29f to 9f, 18.49f to 9f, 12.11f to 39f, 37.91f to 39f, 36f to 48f, 0f to 48f)
    val E1_SPINE = listOf(10.2f to 0f, 20.4f to 0f, 10.2f to 48f, 0f to 48f)
    val E1_TOP = listOf(14.2f to 0f, 46.2f to 0f, 44.29f to 9f, 12.29f to 9f)
    val E1_BOTTOM = listOf(5.91f to 39f, 37.91f to 39f, 36f to 48f, 4f to 48f)
    val E1_RED = listOf(16.36f to 19f, 36.16f to 19f, 34.25f to 28f, 14.45f to 28f)
    val L = listOf(54.2f to 0f, 64.4f to 0f, 56.11f to 39f, 75.91f to 39f, 74f to 48f, 44f to 48f)
    val I = listOf(92.2f to 0f, 102.4f to 0f, 92.2f to 48f, 82f to 48f)
    val T = listOf(108.4f to 0f, 146.4f to 0f, 144.49f to 9f, 130.59f to 9f, 122.3f to 48f, 112.1f to 48f, 120.39f to 9f, 106.49f to 9f)
    val E2 = listOf(152.4f to 0f, 188.4f to 0f, 186.49f to 9f, 160.69f to 9f, 158.56f to 19f, 178.36f to 19f, 176.45f to 28f, 156.65f to 28f, 154.31f to 39f, 180.11f to 39f, 178.2f to 48f, 142.2f to 48f)
}

fun DrawScope.drawPoly(pts: List<Pair<Float, Float>>, color: Color, s: Float, alpha: Float = 1f) {
    val p = Path()
    pts.forEachIndexed { i, (x, y) -> if (i == 0) p.moveTo(x * s, y * s) else p.lineTo(x * s, y * s) }
    p.close()
    drawPath(p, color, alpha)
}

/** Versão estática. Mono: passe a mesma cor em [bone] e [red]. Largura define a escala (altura = largura * 48/190). */
@Composable
fun EliteWordmark(
    modifier: Modifier = Modifier,
    bone: Color = EliteBrand.Bone,
    red: Color = EliteBrand.Red,
) {
    Canvas(modifier.aspectRatio(EliteWordmarkGeometry.VIEW_W / EliteWordmarkGeometry.VIEW_H)) {
        val s = size.width / EliteWordmarkGeometry.VIEW_W
        with(EliteWordmarkGeometry) {
            drawPoly(E1_BODY, bone, s); drawPoly(L, bone, s); drawPoly(I, bone, s)
            drawPoly(T, bone, s); drawPoly(E2, bone, s); drawPoly(E1_RED, red, s)
        }
    }
}
