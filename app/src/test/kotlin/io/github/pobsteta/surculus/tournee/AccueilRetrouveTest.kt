/*
 * Surculus — suivi des travaux de plantation en forêt.
 * Copyright (C) 2026 Pascal Obstétar
 *
 * Ce fichier est un logiciel libre : vous pouvez le redistribuer et/ou le modifier selon
 * les termes de la licence publique générale GNU (GPL), version 3 ou ultérieure (voir LICENSE).
 */
package io.github.pobsteta.surculus.tournee

import android.os.Bundle
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.pobsteta.surculus.MainActivity
import io.github.pobsteta.surculus.rendu.BancRendu
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import java.io.File

/** Mission 392 : au retour d'une tournée on retrouve recherche, filtre et vue ; après un redémarrage, la vue seulement. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = BancRendu.DEBOUT_PLEIN)
class AccueilRetrouveTest {
    @get:Rule val regle = BancRendu.nouvelleRegle()

    private lateinit var activite: ActivityController<MainActivity>

    private fun demarrer() {
        activite = Robolectric.buildActivity(MainActivity::class.java).setup()
        regle.waitUntil(20_000) { regle.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun poserUneTournee() {
        val dossier = File(DepotTournees.racine(RuntimeEnvironment.getApplication()), "essai-392").also { it.mkdirs() }
        File("../gpkg/src/test/resources/modele/travaux-sommier-0.31.1.gpkg").copyTo(File(dossier, "travaux.gpkg"), overwrite = true)
    }

    private fun texte(t: String): SemanticsNodeInteraction = regle.onNode(hasText(t, substring = true))
    private fun champ() = regle.onNode(hasSetTextAction())
    private fun recherche() = champ().fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text

    @Test
    fun `recherche, filtre et vue retrouves au retour d'une tournee, la vue seule apres redemarrage`() {
        poserUneTournee()
        demarrer()
        champ().performTextInput("e")
        // La tournée d'essai n'est pas rendue : on l'ouvre d'abord, puis on coche « Rendues » au second tour.
        regle.waitUntil(20_000) { regle.onAllNodes(hasText("contrôle", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        regle.onAllNodes(hasText("contrôle", substring = true))[0].performClick()
        regle.waitForIdle()
        champ().assertDoesNotExist()
        activite.get().onBackPressedDispatcher.onBackPressed()
        regle.waitForIdle()
        regle.waitUntil(20_000) { regle.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        assertEquals("e", recherche())

        texte("Rendues (").performClick()
        texte("✓").assertIsDisplayed()
        regle.onNode(androidx.compose.ui.test.hasContentDescription("Vue Kanban")).performClick()
        regle.waitForIdle()

        activite.pause().stop().destroy()
        demarrer()
        assertEquals("", recherche())
        texte("Rendues (").assertDoesNotExist() // vue en colonnes retrouvée : la puce n'y est pas
    }

    private fun assertEquals(a: String, b: String) = org.junit.Assert.assertEquals(a, b)
}
