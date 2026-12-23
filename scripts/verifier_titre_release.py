"""Contrôle du titre des releases GitHub (mission 339) : la version seule, identique au tag."""
import sys
from pathlib import Path

import yaml

WORKFLOW = Path(__file__).resolve().parent.parent / ".github" / "workflows" / "release.yml"
ACTION = "softprops/action-gh-release@"


def defauts(texte):
    """Rend la liste des défauts du titre dans le YAML du workflow (vide si tout va bien)."""
    etapes = [
        etape
        for job in yaml.safe_load(texte)["jobs"].values()
        for etape in job.get("steps", [])
        if etape.get("uses", "").startswith(ACTION)
    ]
    if not etapes:
        return ["aucune étape " + ACTION + " : le contrôle ne vérifie plus rien"]
    trouves = []
    for etape in etapes:
        options = etape.get("with", {})
        # Sans « name », l'action reprend le tag : rien à redire.
        if "name" not in options:
            continue
        titre = str(options["name"])
        if "surculus" in titre.lower():
            trouves.append(f"le titre « {titre} » contient « Surculus »")
        elif titre != str(options.get("tag_name")):
            trouves.append(f"le titre « {titre} » diffère du tag « {options.get('tag_name')} »")
    return trouves


if __name__ == "__main__":
    trouves = defauts(WORKFLOW.read_text(encoding="utf-8"))
    for defaut in trouves:
        print("Titre de release :", defaut, file=sys.stderr)
    sys.exit(1 if trouves else 0)
