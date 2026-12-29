/*
 * Surculus — suivi des travaux de plantation en forêt.
 * Copyright (C) 2026 Pascal Obstétar
 *
 * Ce fichier est un logiciel libre : vous pouvez le redistribuer et/ou le modifier selon
 * les termes de la licence publique générale GNU (GPL), version 3 ou ultérieure (voir LICENSE).
 */
package io.github.pobsteta.surculus.core.fixtures

import org.junit.jupiter.api.Test
import java.io.File
import kotlin.test.assertTrue

/** Mission 392 : une seule source de version, `versionCode` croissant, publication sur décision, signature inchangée. */
class VersionDuDepotTest {
    private val racine = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").isFile }
    private fun texte(chemin: String) = File(racine, chemin).readText()
    private val release = texte(".github/workflows/release.yml")

    @Test
    fun `la version de l'application vient de version properties`() {
        assertTrue(Regex("""^version=\d{4}\.([1-9]|1[0-2])\.[1-9]\d*(\.9000)?\n$""").matches(texte("version.properties")))
        assertTrue("version.properties" in texte("app/build.gradle.kts"))
        assertTrue("appVersionName" !in release, "la CI n'injecte pas une autre version")
    }

    /** Le numéro du lancement du workflow ne redescend jamais ; les APK déjà publiés le portent. */
    @Test
    fun `versionCode reste le numero du lancement de la release, strictement croissant`() {
        assertTrue("NUMERO: \${{ github.run_number }}" in release)
        assertTrue("-PappVersionCode=\$NUMERO" in release)
    }

    @Test
    fun `une fusion ne publie que sur decision, et la signature ne change pas`() {
        assertTrue("scripts/version_stable.py" in release)
        assertTrue(Regex("(?m)^name: Release$").containsMatchIn(release))
        assertTrue("if: needs.decider.outputs.publier == 'true'" in release)
        for (s in listOf("RELEASE_KEYSTORE_BASE64", "RELEASE_KEYSTORE_PASSWORD", "RELEASE_KEY_ALIAS", "RELEASE_KEY_PASSWORD")) {
            assertTrue("secrets.$s" in release, s)
        }
        assertTrue("environment:" !in release, "coffre abandonné (Pascal, 2026-12-29)")
    }
}
