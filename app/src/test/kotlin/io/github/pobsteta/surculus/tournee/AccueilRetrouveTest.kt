/*
 * Surculus — suivi des travaux de plantation en forêt.
 * Copyright (C) 2026 Pascal Obstétar
 *
 * Ce fichier est un logiciel libre : vous pouvez le redistribuer et/ou le modifier selon
 * les termes de la licence publique générale GNU (GPL), version 3 ou ultérieure (voir LICENSE).
 */
package io.github.pobsteta.surculus.tournee

import io.github.pobsteta.surculus.gpkg.RenduTournee
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.semantics.SemanticsProperties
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

    private fun poser(id: String, rendue: Boolean) {
        val dossier = File(DepotTournees.racine(RuntimeEnvironment.getApplication()), id).also { it.mkdirs() }
        File("../gpkg/src/test/resources/modele/travaux-sommier-0.31.1.gpkg").copyTo(File(dossier, "travaux.gpkg"), overwrite = true)
        if (rendue) File(dossier, RenduTournee.MARQUE).writeText("{}")
    }

    private fun attendre(t: String) = regle.waitUntil(20_000) { regle.onAllNodes(hasText(t, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    private fun ouvrirPuisRevenir(rang: Int) {
        regle.onAllNodes(hasText("contrôle", substring = true))[rang].performClick()
        regle.waitForIdle()
        champ().assertDoesNotExist()
        activite.get().onBackPressedDispatcher.onBackPressed()
        regle.waitUntil(20_000) { regle.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        regle.waitForIdle()
    }

    private fun defilement(): Float =
        regle.onNode(hasScrollToIndexAction()).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

    private fun texte(t: String): SemanticsNodeInteraction = regle.onNode(hasText(t, substring = true))
    private fun champ() = regle.onNode(hasSetTextAction())
    private fun recherche() = champ().fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    @Test
    fun `recherche, filtre et vue retrouves au retour d'une tournee, la vue seule apres redemarrage`() {
        poser("essai-ouverte", rendue = false)
        poser("essai-rendue", rendue = true)
        demarrer()
        champ().performTextInput("e")
        attendre("Rendues (1)")
        texte("Rendues (").performClick() // le filtre est coché AVANT d'ouvrir la tournée
        texte("✓").assertIsDisplayed()

        ouvrirPuisRevenir(0)
        assertEquals("e", recherche())
        attendre("✓")
        texte("✓").assertIsDisplayed()

        regle.onNode(hasContentDescription("Vue Kanban")).performClick()
        regle.waitForIdle()
        activite.pause().stop().destroy()
        demarrer()
        assertEquals("", recherche())
        texte("Rendues (").assertDoesNotExist() // vue en colonnes retrouvée : la puce n'y est pas
    }

    @Test
    fun `le defilement de la liste est retrouve au retour d'une tournee`() {
        repeat(20) { poser("essai-%02d".format(it), rendue = false) }
        demarrer()
        attendre("contrôle")
        regle.onNode(hasScrollToIndexAction()).performScrollToIndex(12)
        regle.waitForIdle()
        val avant = defilement()
        org.junit.Assert.assertTrue("la liste a défilé", avant > 0f)
        ouvrirPuisRevenir(1)
        attendre("contrôle")
        org.junit.Assert.assertEquals(avant, defilement(), 0.5f)
    }

    private fun assertEquals(a: String, b: String) = org.junit.Assert.assertEquals(a, b)
}
