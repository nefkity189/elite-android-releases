package com.elite.sch.app.ui.components

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path

/**
 * Desenha o logotipo Elite v2 em um android.graphics.Canvas (cartões de compartilhamento).
 * Usa a geometria de [EliteWordmarkGeometry] (grade 190 x 48, inclinação já embutida).
 * Altura = width * 48 / 190. NÃO COMPILADO pelo designer: confira no build.
 */
object ShareCardWordmark {
    fun draw(canvas: Canvas, left: Float, top: Float, width: Float, boneColor: Int, redColor: Int) {
        val s = width / EliteWordmarkGeometry.VIEW_W
        fun fill(pts: List<Pair<Float, Float>>, argb: Int) {
            val path = Path()
            pts.forEachIndexed { i, (x, y) ->
                if (i == 0) path.moveTo(left + x * s, top + y * s) else path.lineTo(left + x * s, top + y * s)
            }
            path.close()
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = argb })
        }
        with(EliteWordmarkGeometry) {
            fill(E1_BODY, boneColor); fill(L, boneColor); fill(I, boneColor); fill(T, boneColor); fill(E2, boneColor)
            fill(E1_RED, redColor)
        }
    }
}
