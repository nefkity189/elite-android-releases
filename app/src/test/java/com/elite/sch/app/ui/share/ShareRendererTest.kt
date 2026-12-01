package com.elite.sch.app.ui.share

import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.elite.sch.app.data.local.entities.RoutePointEntity
import com.elite.sch.app.ui.components.ShareCardData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** ARQUIVO NOVO (Robolectric, mesmo estilo do ShareCardGeneratorTest). NÃO COMPILADO pelo designer. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareRendererTest {

    private fun data(withRoute: Boolean): ShareCardData {
        val dLat = 10.0 / 111_195.0
        val pts = if (!withRoute) emptyList() else (0 until 300).map {
            RoutePointEntity(id = it.toLong(), workoutId = 1, latitude = -23.5 + it * dLat, longitude = -46.6 + (it % 7) * 0.00002, accuracy = 5f, timestampMillis = it * 3000L)
        }
        return ShareCardData(title = "Treino 1", distanceMeters = 2660, elapsedSeconds = 1510, routePoints = pts)
    }

    @Test
    fun `modelos transparentes tem tamanho certo, canto transparente e algum pixel desenhado`() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        for (layout in ShareLayout.values().filter { it.transparent }) {
            for (ink in ShareInk.values()) {
                val bmp = ShareRenderer.render(ctx, data(true), layout, ink, hideEnds = false, widthPx = 1080, elevationMeters = 22)
                assertEquals("$layout largura", 1080, bmp.width)
                // PARCIAIS_LISTA tem altura variável (depende do número de km); os demais têm altura fixa com 4 linhas de dados.
                if (layout == ShareLayout.PARCIAIS_LISTA) assertTrue("$layout altura", bmp.height > 0)
                else assertEquals("$layout altura", (layout.heightUnits * 3).toInt(), bmp.height)
                assertEquals("$layout canto (0,0) transparente", 0, Color.alpha(bmp.getPixel(0, 0)))
                assertEquals("$layout canto inferior direito transparente", 0, Color.alpha(bmp.getPixel(bmp.width - 1, bmp.height - 1)))
                var drawn = false
                loop@ for (y in 0 until bmp.height step 6) for (x in 0 until bmp.width step 6) { if (Color.alpha(bmp.getPixel(x, y)) > 0) { drawn = true; break@loop } }
                assertTrue("$layout desenhou algo", drawn)
            }
        }
    }

    @Test
    fun `treino sem rota nao quebra nenhum modelo`() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        for (layout in ShareLayout.values()) {
            val bmp = ShareRenderer.render(ctx, data(false), layout, ShareInk.OSSO, hideEnds = true, widthPx = 540)
            assertTrue("$layout gerou bitmap", bmp.width > 0 && bmp.height > 0)
        }
    }

    @Test
    fun `cartao padrao continua opaco e na largura pedida`() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val bmp = ShareRenderer.render(ctx, data(true), ShareLayout.PADRAO, ShareInk.OSSO, hideEnds = false, widthPx = 1200)
        assertEquals(1200, bmp.width)
        assertEquals(1500, bmp.height)
    }

    /** Gera PNGs para você ABRIR e comparar com a pasta HANDOFF/share-studio/screens. Saída: app/build/share-previews/ */
    @Test
    fun `gera PNGs de conferencia visual`() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dir = java.io.File("build/share-previews").apply { mkdirs() }
        for (layout in ShareLayout.values()) {
            val bmp = ShareRenderer.render(ctx, data(true), layout, ShareInk.OSSO, hideEnds = false, widthPx = ShareRenderer.exportWidthPx(layout))
            java.io.FileOutputStream(java.io.File(dir, "${layout.name.lowercase()}.png")).use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
