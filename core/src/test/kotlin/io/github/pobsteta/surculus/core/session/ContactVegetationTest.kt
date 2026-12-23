package io.github.pobsteta.surculus.core.session

import io.github.pobsteta.surculus.core.session.ContactVegetation.Comptage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Mission 338 : comptages du contact avec la végétation, seuils proposés et valeur `etat` du journal. */
class ContactVegetationTest {
    @Test
    fun `un plant non note n'entre dans aucun comptage, et rien de note donne aucun comptage`() {
        assertEquals(Comptage(3, 1), ContactVegetation.compter(listOf(true, null, false, false)))
        assertEquals(Comptage(2, 0), ContactVegetation.compter(listOf(false, false, null)))
        assertNull(ContactVegetation.compter(listOf(null, null)))
        assertNull(ContactVegetation.compter(emptyList()))
    }

    @Test
    fun `seuils de sommieR, bornes comprises`() {
        assertEquals("faible", ContactVegetation.niveauPropose(Comptage(100, 19)))
        assertEquals("moyenne", ContactVegetation.niveauPropose(Comptage(5, 1)))
        assertEquals("moyenne", ContactVegetation.niveauPropose(Comptage(100, 49)))
        assertEquals("forte", ContactVegetation.niveauPropose(Comptage(2, 1)))
    }

    @Test
    fun `la valeur etat garde le contact, l'omet s'il n'est pas note et le refuse sur un plant non vivant`() {
        val sans = ValeurEtat("c", "p", "sain", null, null, null)
        assertEquals(false, sans.versJson().contains("au_contact"))
        assertEquals(sans, ValeurEtat.lire(sans.versJson()))
        for (oui in listOf(true, false)) {
            val v = sans.copy(auContact = oui)
            assertEquals(v, ValeurEtat.lire(v.versJson()))
        }
        assertNull(ValeurEtat.lire(sans.copy(etat = "mort", auContact = true).versJson()))
        assertNull(ValeurEtat.lire(sans.versJson().dropLast(1) + ",\"au_contact\":\"oui\"}"))
    }
}
