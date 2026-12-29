"""Tests de scripts/version_stable.py (mission 392)."""
import unittest

from version_stable import decider

JOURNAL = "# Journal\n\n## 2026.12.2 (2026-12-30)\n\n- deux\n\n## 2026.12.1 (2026-12-29)\n\n- un\n"


class VersionStable(unittest.TestCase):
    def test_9000_ne_publie_rien(self):
        self.assertEqual((False, ""), decider("2026.12.2.9000", JOURNAL, ["v0.9.1"]))

    def test_stable_egale_a_la_tete_publie_avec_ses_notes(self):
        self.assertEqual((True, "- deux\n"), decider("2026.12.2", JOURNAL, ["v0.9.1", "v2026.12.1"]))

    def test_tag_deja_pose_le_workflow_tranche(self):
        self.assertEqual((True, "- deux\n"), decider("2026.12.2", JOURNAL, ["v2026.12.1", "v2026.12.2"]))

    def test_le_rang_repart_a_un_chaque_mois(self):
        journal = "## 2027.1.1 (2027-01-02)\n\n- x\n"
        self.assertTrue(decider("2027.1.1", journal, ["v2026.12.4"])[0])

    def test_refus(self):
        for version, tags in [("2026.12.1", []), ("2026.12.2", ["v0.9.1"]), ("2026.12.2.9001", []), ("0.9.2", [])]:
            with self.subTest(version=version), self.assertRaises(ValueError):
                decider(version, JOURNAL, tags)


if __name__ == "__main__":
    unittest.main()
