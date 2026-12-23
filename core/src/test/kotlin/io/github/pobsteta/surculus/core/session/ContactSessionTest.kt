package io.github.pobsteta.surculus.core.session

import io.github.pobsteta.surculus.core.session.ContactVegetation.Comptage
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** Mission 338 : le contact dans la session de contrôle. */
class ContactSessionTest {
    @Test
    fun `note sur les seuls vivants, conserve avec la hauteur, perdu avec la mort, annulable`() = with(BancSession()) {
        val s = session()
        assertIs<SuiteSession.Fait>(s.pointe(1.0, 10.0))
        assertIs<SuiteSession.Fait>(s.pointe(2.0, 100.0))
        val (u1, u2) = s.etat().plants.sortedBy { it.numero }.map { it.uuid }
        s.choisir(u1)
        assertEquals(SuiteSession.EtatDAbord, s.direContact(true))
        assertNull(s.etat().comptageContact)
        s.dire("sain")
        assertIs<SuiteSession.Fait>(s.direContact(true))
        s.preciser(hauteurCm = 40)
        s.choisir(u2)
        s.dire("atteint")
        s.direContact(false)
        assertEquals(Comptage(2, 1), s.etat().comptageContact)
        s.dire("mort")
        assertEquals(SuiteSession.EtatDAbord, s.direContact(true))
        assertEquals(Comptage(1, 1), s.etat().comptageContact)
        s.annuler()
        assertEquals(Comptage(2, 1), s.etat().comptageContact)
        s.direContact(null)
        assertEquals(Comptage(1, 1), s.etat().comptageContact)
    }
}
