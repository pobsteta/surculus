package io.github.pobsteta.surculus.gpkg

import io.github.pobsteta.surculus.core.session.ContactVegetation.Comptage
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals

/** Mission 338 : `controles.nb_plants_vivants` et `nb_plants_concurrences` (brief de sommieR du 2026-11-20). */
class ContactVegetationExportTest {
    @TempDir
    lateinit var dossier: Path

    private val v = TourneeDeTest

    private fun exporter(source: Path, saisies: Saisies, nom: String): Path =
        dossier.resolve(nom).also { ExportTravaux.exporter(source, it, saisies, v.VERSION, v.EXPORTE_LE) }

    private fun comptages(gpkg: Path, uuid: String): List<Any?> =
        Contenu.colonnes(gpkg, "controles", "uuid", "nb_plants_vivants", "nb_plants_concurrences").single { it[0] == uuid }.drop(1)
            .map { (it as? Number)?.toInt() }

    @Test
    fun `les comptages sont ecrits sous les noms de sommieR, vides si rien n'est note`() {
        val depart = v.couchey(Files.createDirectories(dossier.resolve("depart")))
        val s = v.saisiesDeLaJournee()
        val uuid = s.controles[0].uuid.valeur
        val note = s.copy(controles = s.controles.mapIndexed { i, c -> if (i == 0) c.copy(contact = Comptage(2, 0)) else c })
        val sortie = exporter(depart, note, "note.gpkg")
        assertEquals(listOf<Any?>(2, 0), comptages(sortie, uuid))
        assertEquals(listOf<Any?>(null, null), comptages(exporter(depart, s, "vide.gpkg"), uuid))
        // Le rejeu du même rendu sur une tournée qui a déjà les colonnes ne change rien et ne refuse rien.
        assertEquals(listOf<Any?>(2, 0), comptages(exporter(sortie, note, "rejeu.gpkg"), uuid))
    }
}
