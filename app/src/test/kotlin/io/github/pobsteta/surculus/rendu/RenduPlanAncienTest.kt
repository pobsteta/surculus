/*
 * Surculus — suivi des travaux de plantation en forêt.
 * Copyright (C) 2026 Pascal Obstétar
 *
 * Ce fichier est un logiciel libre : vous pouvez le redistribuer et/ou le modifier selon
 * les termes de la licence publique générale GNU (GPL), version 3 ou ultérieure (voir LICENSE).
 */
package io.github.pobsteta.surculus.rendu

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.material3.Surface
import io.github.pobsteta.surculus.controle.PlanCanvas
import io.github.pobsteta.surculus.controle.PlanPlants
import io.github.pobsteta.surculus.controle.PlantSurPlan
import io.github.pobsteta.surculus.core.placette.EtatDsf
import io.github.pobsteta.surculus.core.placette.UuidPlant
import io.github.pobsteta.surculus.ui.theme.ChoixTheme
import io.github.pobsteta.surculus.ui.theme.SurculusTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Mission 392 : images du plan avec des plants anciens (données fabriquées), dans `build/reports/rendu/`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = BancRendu.DEBOUT_PLEIN)
class RenduPlanAncienTest {
    val regle = BancRendu.nouvelleRegle()

    @get:Rule val chaine: org.junit.rules.RuleChain = org.junit.rules.RuleChain.outerRule(BancRendu.surveillant()).around(regle)

    @After fun remettre() = BancRendu.fermer()

    private val plan = PlanPlants(
        listOf(
            PlantSurPlan(UuidPlant("a"), 1, 2.0, 1.0, null, courant = false, ancien = true),
            PlantSurPlan(UuidPlant("b"), 2, -2.0, 1.5, EtatDsf.SAIN, courant = false, ancien = true),
            PlantSurPlan(UuidPlant("c"), 3, -1.0, -2.0, EtatDsf.MORT, courant = true, ancien = true),
            PlantSurPlan(UuidPlant("d"), 4, 1.5, -2.0, null, courant = false),
            PlantSurPlan(UuidPlant("e"), 5, 0.5, 3.0, EtatDsf.SAIN, courant = false),
        ),
        rayonM = 3.99, nonDessines = 1, tropLoin = 1,
    )

    private fun rendre(theme: ChoixTheme) {
        BancRendu.rendre({ SurculusTheme(theme) { Surface { PlanCanvas(plan, onChoisir = {}) } } }, regle = regle)
        val vue = checkNotNull(BancRendu.activite).window.decorView
        val image = Bitmap.createBitmap(vue.width, vue.height, Bitmap.Config.ARGB_8888)
        vue.draw(Canvas(image))
        val dossier = File("build/reports/rendu").also { it.mkdirs() }
        File(dossier, "plan-anciens-${theme.name.lowercase()}.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun clair() = rendre(ChoixTheme.CLAIR)

    @Test fun sombre() = rendre(ChoixTheme.SOMBRE)
}
