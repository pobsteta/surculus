/*
 * Surculus — suivi des travaux de plantation en forêt.
 * Copyright (C) 2026 Pascal Obstétar
 *
 * Ce fichier est un logiciel libre : vous pouvez le redistribuer et/ou le modifier selon
 * les termes de la licence publique générale GNU (GPL), version 3 ou ultérieure (voir LICENSE).
 */
package io.github.pobsteta.surculus.gpkg

import io.github.pobsteta.surculus.core.geo.PointLambert93
import io.github.pobsteta.surculus.core.geo.UniteAzimut
import io.github.pobsteta.surculus.core.placette.EtatDsf
import io.github.pobsteta.surculus.core.placette.Essences
import io.github.pobsteta.surculus.core.placette.Observation
import io.github.pobsteta.surculus.core.placette.UuidPlacette
import io.github.pobsteta.surculus.core.placette.UuidPlant
import io.github.pobsteta.surculus.core.reperes.AzimutSaisi
import io.github.pobsteta.surculus.core.reperes.Resultat
import io.github.pobsteta.surculus.core.session.Arrivee
import io.github.pobsteta.surculus.core.session.FixSession
import io.github.pobsteta.surculus.core.session.HorlogeSession
import io.github.pobsteta.surculus.core.session.JournalControle
import io.github.pobsteta.surculus.core.session.LigneCourante
import io.github.pobsteta.surculus.core.session.OuvertureControle
import io.github.pobsteta.surculus.core.session.SessionControle
import io.github.pobsteta.surculus.core.session.SourceAzimut
import io.github.pobsteta.surculus.core.session.SuiteSession
import io.github.pobsteta.surculus.gpkg.outil.ExporterScenario
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * Mission 134, décisions de Pascal du 2026-12-01 sur les plants que sommieR écrit à l'aller (brief traité
 * `sommieR/specs/brief-surculus-plants-aller.md`) :
 *  1. `plants.methode_pointage` est écrite au retour (`relatif_boussole`, `relatif_saisie`), et une valeur d'aller est conservée ;
 *  2. un état d'aller (`controle_uuid` sans ligne dans `controles`) est antérieur à tout état saisi dans la tournée ;
 *  3. l'`uuid` d'un état d'aller est opaque : un texte 8-4-4-4-12 qui n'est pas un v7 est lu sans refus.
 *
 * Coordonnées : Lambert-93 (EPSG:2154), x = Est, y = Nord, mètres ; la tournée d'essai est à Couchey (Côte-d'Or).
 */
class MethodePointageTest {
    @TempDir
    lateinit var dossier: Path

    private val v = TourneeDeTest

    private fun exporter(source: Path, saisies: Saisies, nom: String): Path =
        dossier.resolve(nom).also { ExportTravaux.exporter(source, it, saisies, v.VERSION, v.EXPORTE_LE) }

    private fun methodes(f: Path): Map<String, String?> =
        Sqlite.ouvrir(f, lectureSeule = true).use { c -> c.lignes("SELECT uuid, methode_pointage FROM plants").associate { it.texte("uuid")!! to it.texte("methode_pointage") } }

    // ------------------------------------------------------------------ décision 1 : l'export écrit methode_pointage

    @Test
    fun `l export ecrit relatif_boussole et relatif_saisie d'apres la source de l azimut, et NULL si elle est inconnue`() {
        val s = v.saisiesDeLaJournee()
        val avec = s.copy(
            plants = s.plants.mapIndexed { k, p ->
                when (k) {
                    0 -> p.copy(methodePointage = "relatif_boussole")
                    1 -> p.copy(methodePointage = "relatif_saisie")
                    else -> p // source inconnue : rien d'inventé
                }
            },
        )
        val m = methodes(exporter(v.couchey(dossier), avec, "a.gpkg"))
        assertEquals("relatif_boussole", m[s.plants[0].plant.uuid.valeur])
        assertEquals("relatif_saisie", m[s.plants[1].plant.uuid.valeur])
        assertNull(m[s.plants[2].plant.uuid.valeur])
    }

    @Test
    fun `la correspondance entre source_azimut et methode_pointage est celle de la decision, sans autre valeur`() {
        assertEquals("relatif_boussole", CodesMethodePointage.depuisSourceAzimut(SourceAzimut.BOUSSOLE_TELEPHONE.code))
        assertEquals("relatif_saisie", CodesMethodePointage.depuisSourceAzimut(SourceAzimut.SAISIE.code))
        assertNull(CodesMethodePointage.depuisSourceAzimut("gnss_plant"))
        assertNull(CodesMethodePointage.depuisSourceAzimut(null))
        // Les quatre valeurs de sommieR (SOMMIER_METHODES_POINTAGE), et elles seules, sont permises par la couche.
        assertEquals(listOf("relatif_boussole", "relatif_saisie", "gnss_plant", "construit"), Couches.METHODE_POINTAGE.valeurs)
    }

    @Test
    fun `une valeur d aller deja presente est conservee telle quelle au retour, sans refus ni ecrasement`() {
        val s = v.saisiesDeLaJournee()
        val avec = s.copy(plants = s.plants.map { it.copy(methodePointage = "relatif_boussole") })
        val a = exporter(v.couchey(dossier), avec, "a.gpkg")
        val cible = s.plants[0].plant.uuid.valeur
        // L'aller de sommieR avait posé « construit » sur ce plant ; la tournée est rejouée avec la valeur de Surculus.
        Sqlite.ouvrir(a).use { c -> c.createStatement().use { it.executeUpdate("UPDATE plants SET methode_pointage = 'construit' WHERE uuid = '$cible'") } }
        val b = dossier.resolve("b.gpkg")
        val bilan = ExportTravaux.exporter(a, b, avec, v.VERSION, v.EXPORTE_LE)
        assertEquals(0, bilan.plants)
        assertEquals("construit", methodes(b)[cible])
        assertEquals("relatif_boussole", methodes(b)[s.plants[1].plant.uuid.valeur])
    }

    @Test
    fun `une tournee rendue sans la colonne methode_pointage se reexporte, la colonne est ajoutee`() {
        val s = v.saisiesDeLaJournee()
        val a = exporter(v.couchey(dossier), s, "a.gpkg")
        Sqlite.ouvrir(a).use { c -> c.createStatement().use { it.executeUpdate("ALTER TABLE plants DROP COLUMN methode_pointage") } }
        val b = dossier.resolve("b.gpkg")
        val bilan = ExportTravaux.exporter(a, b, s.copy(plants = s.plants.map { it.copy(methodePointage = "relatif_saisie") }), v.VERSION, v.EXPORTE_LE)
        assertEquals(0, bilan.plants)
        assertEquals(s.plants.size, methodes(b).size)
    }

    // ------------------------------------------------------------------ décision 1, de bout en bout : journal -> rendu

    private class Journal : JournalControle {
        class L(val uuid: String, val objet: String, val type: String, val valeur: String?, val remplace: String?)
        val lignes = ArrayList<L>()
        private var n = 0
        override fun nouvelUuid(): String = UUID.nameUUIDFromBytes("rendu-dev-134:${++n}".toByteArray()).toString()
        override fun saisir(objetUuid: String, type: String, valeur: String, operateur: String, remplaceUuid: String?, fix: FixSession?): String =
            nouvelUuid().also { lignes += L(it, objetUuid, type, valeur, remplaceUuid) }
        override fun annuler(uuidCible: String, operateur: String) {
            lignes += L(nouvelUuid(), lignes.first { it.uuid == uuidCible }.objet, "annulation", null, uuidCible)
        }
        override fun lignesCourantes(): List<LigneCourante> {
            val actives = lignes.filter { it.type != "annulation" && lignes.none { a -> a.type == "annulation" && a.remplace == it.uuid } }
            return actives.filter { l -> actives.none { it.remplace == l.uuid } }.map { LigneCourante(it.uuid, it.objet, it.type, it.valeur, it.remplace) }
        }
    }

    private class Horloge(val ms: Long) : HorlogeSession {
        override fun maintenantUtcMs() = ms
        override fun monotoneMs() = 0L
        override fun fix(): FixSession? = null
    }

    @Test
    fun `un controle pointe a la boussole puis a la saisie rend les deux methodes dans le fichier`() {
        val essences = Essences(ExporterScenario.lireEssences())
        val d = Files.createDirectories(dossier.resolve("tournee"))
        TourneeDeTest.couchey(d, nom = ImportTournee.NOM_GPKG)
        Files.createDirectories(d.resolve("DCIM"))
        val t = LecteurTournee.lire(d.resolve(ImportTournee.NOM_GPKG))
        val j = Journal()
        val piquet = t.placettes.single { it.code == "P35-01" }.position!!
        val o = SessionControle.ouvrir(
            ContexteDeTournee.de(t).copy(operateur = "Agent d'essai"), j, Horloge(Instant.parse("2026-10-20T09:30:00Z").toEpochMilli()), essences,
            Arrivee.Lambert93(PointLambert93(xMetres = piquet.xMetres + 0.6, yMetres = piquet.yMetres - 0.4)),
        )
        val s = assertIs<OuvertureControle.Ouverte>(o).session
        fun az(deg: Double) = (AzimutSaisi.valider(deg, UniteAzimut.DEGRES) as Resultat.Accepte).valeur
        assertIs<SuiteSession.Fait>(s.pointer(2.0, az(143.0), SourceAzimut.BOUSSOLE_TELEPHONE, "CHS"))
        assertIs<SuiteSession.Fait>(s.dire("sain", hauteurCm = 35))
        assertIs<SuiteSession.Fait>(s.pointer(1.5, az(30.0), SourceAzimut.SAISIE, "CHS"))
        assertIs<SuiteSession.Fait>(s.dire("sain", hauteurCm = 30))
        assertIs<SuiteSession.Fait>(s.direBesoin("aucun"))
        assertIs<SuiteSession.Fait>(s.direConcurrence("moyenne"))
        assertIs<SuiteSession.Fait>(s.terminer())

        val saisies = SaisiesDuJournal.construire(t, j.lignesCourantes()).saisies
        // La numérotation suit la géométrie (azimut, distance), pas l'ordre de pointage : on ne suppose donc pas
        // que le plant pointé en premier porte le numéro 1. Les saisies gardent l'ordre du journal.
        assertEquals(setOf(1, 2), saisies.plants.map { it.numero }.toSet())
        assertEquals(listOf("relatif_boussole", "relatif_saisie"), saisies.plants.map { it.methodePointage })

        val zip = dossier.resolve("t.zip")
        assertIs<ResultatRendu.Rendue>(RenduTournee.rendre(d, j.lignesCourantes(), zip, "0.0.0", Instant.parse("2026-10-20T12:00:00Z"), essences))
        val sortie = Files.createDirectories(dossier.resolve("zip"))
        Files.newInputStream(zip).use { ImportTournee.extraireZip(it, sortie) }
        val parNumero = Sqlite.ouvrir(sortie.resolve("travaux.gpkg"), lectureSeule = true).use { c ->
            c.lignes("SELECT numero, methode_pointage FROM plants ORDER BY numero").map { it.entier("numero") to it.texte("methode_pointage") }
        }
        // Attendu écrit à la main, pas tiré du code testé : règle de Groma, le plus petit azimut prend le n° 1,
        // donc le plant à 30° (saisie) vient avant celui à 143° (boussole).
        assertEquals(listOf(1 to "relatif_saisie", 2 to "relatif_boussole"), parNumero)
    }

    // ------------------------------------------------------------------ décision 2 : l'état d'aller est antérieur

    private val p = TourneeDeTest.placetteUuid(0)

    private fun tourneeAvecEtats(etats: List<EtatLu>): Tournee {
        val base = LecteurTournee.lire(TourneeDeTest.couchey(Files.createDirectories(dossier.resolve("c")), nom = "travaux.gpkg"))
        return base.copy(
            // « c-hier » est un contrôle de la tournée ; « c-aller » n'a aucune ligne dans `controles` (couche « retour » seulement).
            controles = listOf(ControleTournee("c-hier", p, "2026-10-10 09:00:00")),
            plants = listOf(PlantLu("pl-1", p, 1, "CHS", false, null, null)),
            etats = etats,
        )
    }

    private val aller = EtatLu("e-aller", "c-aller", "pl-1", "sain", null, null, 30)
    private val saisi = EtatLu("e-saisi", "c-hier", "pl-1", "atteint", "animaux", "abroutissement", 35)

    private fun dernier(t: Tournee) = ContexteDeTournee.plantsAnterieurs(t).getValue(UuidPlacette(p)).single().observation

    @Test
    fun `un etat d aller sans controle et un etat saisi dans la tournee - le dernier est celui de la tournee, quel que soit l ordre des lignes`() {
        for (ordre in listOf(listOf(aller, saisi), listOf(saisi, aller))) {
            val obs = dernier(tourneeAvecEtats(ordre))
            assertEquals(EtatDsf.ATTEINT, (obs as Observation.Observe).etat, "ordre ${ordre.map { it.uuid }}")
        }
    }

    @Test
    fun `un etat d aller seul reste le dernier etat du plant`() {
        assertEquals(EtatDsf.SAIN, (dernier(tourneeAvecEtats(listOf(aller))) as Observation.Observe).etat)
    }

    @Test
    fun `un etat d aller reste anterieur meme face a un controle de la tournee sans date`() {
        val t = tourneeAvecEtats(listOf(aller, saisi))
        val sansDate = t.copy(controles = listOf(ControleTournee("c-hier", p, null)))
        assertEquals(EtatDsf.ATTEINT, (dernier(sansDate) as Observation.Observe).etat)
        assertEquals(EtatDsf.ATTEINT, (dernier(sansDate.copy(etats = sansDate.etats.reversed())) as Observation.Observe).etat)
    }

    // ------------------------------------------------------------------ décision 3 : l'uuid d'un état d'aller est opaque

    @Test
    fun `l uuid d un etat d aller qui n est pas un v7 est lu et utilise, jamais controle`() {
        val s = v.saisiesDeLaJournee()
        val f = exporter(v.couchey(dossier), s, "a.gpkg")
        val md5 = "0cc9cd4d-d26c-5137-b675-a0d819cb9ab0" // md5 découpé en 8-4-4-4-12 : nibble de version 5, comme l'aller de sommieR
        val plant = s.plants[0].plant.uuid.valeur
        Sqlite.ouvrir(f).use { c ->
            c.createStatement().use { st ->
                st.executeUpdate("DELETE FROM etats_plants")
                st.executeUpdate("INSERT INTO etats_plants (uuid, controle_uuid, plant_uuid, etat) VALUES ('$md5', '${v.uuid(9999)}', '$plant', 'sain')")
            }
        }
        val t = LecteurTournee.lire(f)
        assertEquals(md5, t.etats.single().uuid)
        val lu = ContexteDeTournee.plantsAnterieurs(t).getValue(UuidPlacette(v.placetteUuid(0))).first { it.uuid == UuidPlant(plant) }
        assertEquals(EtatDsf.SAIN, (lu.observation as Observation.Observe).etat)
    }
}
