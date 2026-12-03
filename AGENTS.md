# AGENTS.md — Respire

Met une pause respiratoire devant les applis addictives et peut masquer Reels et Shorts (Android, service d'accessibilité) ; sur iOS, cohérence cardiaque et rappel local. Kotlin Multiplatform, Compose Multiplatform.

## Structure

```
shared/     code KMP (commonTest)
app/        appli Android, dont le service d'accessibilité ; tests src/test
iosApp/     appli iOS
docs/       site (EN à la racine, fr/)
scripts/    i18n, captures, site, version-from-tag.sh (voir scripts/README.md)
```

## Vérification

```sh
./gradlew :app:testReleaseUnitTest                         # ciblé
./gradlew testReleaseUnitTest lintDebug --no-daemon          # comme la CI (build.yml)
```

Publication : étiquette `vX.Y.Z`, uniquement sur demande.

## Pièges

- `compileSdk` reste à 35 (Paparazzi 1.3.5 ne lit pas la plateforme 36).
- `app/respire-debug.keystore` est suivi volontairement (clé de debug) ; aucune autre clé dans git.
- Le service d'accessibilité ne lit que ce dont il a besoin et ne stocke rien hors de l'appareil.
- Chaînes en six langues (`values/` en anglais, `values-fr`, `-de`, `-es`, `-pl`, `-uk`) : les modifier à la main, avec les mêmes clés partout.
- Ne pas lancer `scripts/i18n/gen.py` : il n'est plus à jour et écraserait des textes.
- Le site (anglais et français) est généré : modifier `scripts/site/gen.py`, puis `python3 scripts/site/gen.py docs`.

## Règles du dépôt

- Hors ligne par principe : aucune permission réseau, aucun traceur, aucun compte, aucune bibliothèque qui en ajoute.
- Données de test fabriquées uniquement, jamais de données réelles d'utilisateur, ni dans les tests ni dans les captures.
- `pilmil-core/` est un sous-module (`git submodule update --init --recursive` avant tout Gradle). Ne pas le modifier depuis ce dépôt : changer `Pilmil-Studio/pilmil-core`, puis faire avancer le sous-module dans un commit dédié (`Sous-module pilmil-core : …`).
- Pas de build complet en local (la machine de dev chauffe) : lancer la tâche de test ciblée ci-dessus, sinon s'en remettre à la CI.
- Ce dépôt est développé avec l'aide d'agents, et c'est assumé ; l'auteur des commits reste le mainteneur : pas de ligne `Co-Authored-By` ni de signature d'outil dans les commits, le code ou les PR.
- Messages de commit en français : `Domaine : ce qui change`.
- Markdown : un paragraphe par ligne.

## Travail à plusieurs agents

- Une tâche = une branche = un worktree frère (`git worktree add ../<dépôt>-<tâche> -b <type>/<tâche>`). Jamais deux agents dans le même dossier ; personne n'écrit directement sur `main`.
- Si `../.orchestration/<dépôt>/TODO.md` existe (fichier hors git, partagé entre worktrees ; `<dépôt>` = nom du checkout principal), le lire avant de commencer, y réserver sa tâche et son périmètre de fichiers, et ne toucher qu'à ce périmètre.
- Une tâche se termine par la commande de vérification (résultat noté dans `TODO.md`) et un commit sur sa branche ; la fusion dans `main` se fait après relecture.
