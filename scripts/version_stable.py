"""Version du dépôt (mission 392) : faut-il publier ?

Source unique : `version.properties`. `AAAA.M.N` se publie, `AAAA.M.N.9000` non. Une version stable doit être égale à
l'entrée de tête de CHANGELOG.md. Les tags du dépôt sont lus sur l'entrée standard, un par ligne : une version déjà
étiquetée n'est plus contrôlée sur son rang (release.yml regarde sur quel commit est le tag) ; sinon N est le dernier
rang du mois plus un. Sans tags fournis (entrée vide), N n'est pas vérifié.
"""
import re
import sys
from pathlib import Path

STABLE = re.compile(r"(\d{4}\.(?:[1-9]|1[0-2]))\.([1-9]\d*)")


def decider(version, journal, tags):
    """Rend (publier, notes) ; lève ValueError si la version ou le journal est faux."""
    if version.endswith(".9000") and STABLE.fullmatch(version[: -len(".9000")]):
        return False, ""
    trouve = STABLE.fullmatch(version)
    if not trouve:
        raise ValueError(f"version « {version} » : attendu AAAA.M.N ou AAAA.M.N.9000")
    entrees = re.split(r"^## ", journal, flags=re.M)[1:]
    tete = entrees[0] if entrees else ""
    if tete.split(maxsplit=1)[:1] != [version]:
        raise ValueError(f"la version {version} diffère de l'entrée en tête de CHANGELOG.md")
    mois, rang = trouve.group(1), int(trouve.group(2))
    rangs = [int(t.group(2)) for t in (STABLE.fullmatch(tag[1:]) for tag in tags if tag.startswith("v")) if t and t.group(1) == mois]
    if tags and f"v{version}" not in tags and rang != max(rangs, default=0) + 1:
        raise ValueError(f"version {version} : le rang attendu pour {mois} est {max(rangs, default=0) + 1}")
    return True, tete.partition("\n")[2].strip() + "\n"


if __name__ == "__main__":
    racine = Path(__file__).resolve().parent.parent
    lignes = (racine / "version.properties").read_text(encoding="utf-8").split()
    version = next((l.partition("=")[2] for l in lignes if l.startswith("version=")), "")
    tags = [] if sys.stdin.isatty() else sys.stdin.read().split()
    try:
        publier, notes = decider(version, (racine / "CHANGELOG.md").read_text(encoding="utf-8"), tags)
    except ValueError as e:
        sys.exit(f"Version : {e}")
    if len(sys.argv) > 1 and publier:
        Path(sys.argv[1]).write_text(notes, encoding="utf-8")
    print(f"version={version}\npublier={'true' if publier else 'false'}")
