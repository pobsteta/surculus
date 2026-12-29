"""Chemin de publication (mission 392) : les blocs shell de release.yml, joués avec un faux `gh`."""
import os
import subprocess
import tempfile
import unittest
from pathlib import Path

import yaml

RACINE = Path(__file__).resolve().parent.parent
JOBS = yaml.safe_load((RACINE / ".github/workflows/release.yml").read_text(encoding="utf-8"))["jobs"]

FAUX_GH = r"""#!/usr/bin/env bash
case "$*" in
  *matching-refs*) [ -n "$TAG_SUR" ] && echo "refs/tags/$TAG"; echo "refs/tags/${TAG}0" ;;
  *"/commits/"*) echo "$TAG_SUR" ;;
  */releases*) echo "$RELEASES" ;;
  *ci.yml/runs*) echo "$CI" ;;
  *import-sommier.yml/runs*) echo "$IMPORT" ;;
  *) echo "appel imprévu : $*" >&2; exit 9 ;;
esac
"""


def etape(job, ident):
    return next(e for e in JOBS[job]["steps"] if e.get("id") == ident)["run"]


def jouer(script, **env):
    """Rend (code, sorties de l'étape, texte affiché)."""
    with tempfile.TemporaryDirectory() as d:
        gh = Path(d, "gh")
        gh.write_text(FAUX_GH, encoding="utf-8")
        gh.chmod(0o755)
        sortie = Path(d, "sortie")
        sortie.touch()
        base = {"PATH": f"{d}:{os.environ['PATH']}", "GITHUB_OUTPUT": str(sortie), "GITHUB_REPOSITORY": "o/d",
                "SHA": "aaa", "TAG": "v2026.12.1", "TAG_SUR": "", "RELEASES": "v0.9.1", "CI": "success", "IMPORT": "success"}
        r = subprocess.run(["bash", "-e", "-c", script], env={**base, **env}, capture_output=True, text=True)
        return r.returncode, sortie.read_text().split(), r.stdout + r.stderr


class UneSeuleFois(unittest.TestCase):
    def test_tag_libre_publie(self):
        for job in ("construire", "publier"):
            self.assertEqual(["publier=true"], jouer(etape(job, "tag"))[1], job)

    def test_tag_sur_ce_commit_sans_release_la_cree(self):
        self.assertEqual(["publier=true"], jouer(etape("publier", "tag"), TAG_SUR="aaa")[1])

    def test_release_deja_la(self):
        self.assertEqual(["publier=false"], jouer(etape("publier", "tag"), TAG_SUR="aaa", RELEASES="v2026.12.1")[1])

    def test_tag_sur_un_autre_commit_avertit(self):
        _, sorties, texte = jouer(etape("publier", "tag"), TAG_SUR="bbb")
        self.assertEqual(["publier=false"], sorties)
        self.assertIn("::warning::", texte)

    def test_meme_controle_dans_les_deux_jobs_et_rien_sans_lui(self):
        self.assertEqual(etape("construire", "tag"), etape("publier", "tag"))
        pas = JOBS["construire"]["steps"]
        i = next(k for k, e in enumerate(pas) if e.get("id") == "tag")
        for e in pas[i + 1:]:
            self.assertRegex(e.get("if", ""), r"steps\.(tag\.outputs\.publier|cle\.outputs\.signe) == 'true'", e)
        self.assertEqual("steps.tag.outputs.publier == 'true'", JOBS["publier"]["steps"][-1]["if"])


class ApresCiVerte(unittest.TestCase):
    def test_les_deux_workflows_verts(self):
        self.assertEqual(["verts=true"], jouer(etape("decider", "ci"))[1])
        for env in ({"CI": "failure"}, {"IMPORT": ""}, {"IMPORT": "cancelled"}):
            self.assertEqual(["verts=false"], jouer(etape("decider", "ci"), **env)[1], env)

    def test_le_commit_teste_partout(self):
        texte = (RACINE / ".github/workflows/release.yml").read_text(encoding="utf-8")
        self.assertNotIn("github.sha", texte)
        self.assertEqual(2, texte.count("ref: ${{ github.event.workflow_run.head_sha }}"))
        self.assertIn("target_commitish: ${{ github.event.workflow_run.head_sha }}", texte)

    def test_un_push_suivant_n_annule_pas_la_ci_de_main(self):
        for f in ("ci.yml", "import-sommier.yml"):
            c = yaml.safe_load((RACINE / ".github/workflows" / f).read_text(encoding="utf-8"))["concurrency"]
            self.assertEqual("${{ github.event_name == 'pull_request' }}", c["cancel-in-progress"], f)
            self.assertIn("github.sha", c["group"], f)


class Plancher(unittest.TestCase):
    def test_versioncode_au_dessus_de_v0_9_1(self):
        script = etape("construire", "plancher")
        self.assertNotEqual(0, jouer(script, NUMERO="159")[0])
        self.assertNotEqual(0, jouer(script, NUMERO="1")[0])
        self.assertEqual(0, jouer(script, NUMERO="160")[0])


if __name__ == "__main__":
    unittest.main()
