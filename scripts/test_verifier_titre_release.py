"""Tests du contrôle du titre des releases, avec contre-épreuve (mission 339)."""
import unittest

from verifier_titre_release import WORKFLOW, defauts

TITRE = "  name: ${{ needs.construire.outputs.new_tag }}"


class TitreRelease(unittest.TestCase):
    def setUp(self):
        self.texte = WORKFLOW.read_text(encoding="utf-8")
        self.assertEqual(self.texte.count(TITRE), 1)

    def test_le_workflow_du_depot_passe(self):
        self.assertEqual(defauts(self.texte), [])

    def test_contre_epreuve_le_nom_du_projet_est_refuse(self):
        fautif = self.texte.replace(TITRE, "  name: Surculus ${{ needs.construire.outputs.new_tag }}")
        self.assertIn("contient « Surculus »", defauts(fautif)[0])

    def test_un_autre_prefixe_est_refuse(self):
        fautif = self.texte.replace(TITRE, "  name: Version ${{ needs.construire.outputs.new_tag }}")
        self.assertIn("diffère du tag", defauts(fautif)[0])

    def test_sans_name_le_titre_est_le_tag(self):
        self.assertEqual(defauts(self.texte.replace(TITRE, "")), [])

    def test_sans_etape_de_release_le_controle_echoue(self):
        self.assertNotEqual(defauts("jobs: {a: {steps: []}}"), [])


if __name__ == "__main__":
    unittest.main()
