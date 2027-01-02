# Revue en roleplay et allègement — Respire (janvier 2027)

## Personas joués

1. **Doom-scroller à 23 h 30** : ouvre Instagram ou YouTube par réflexe et décroche si l'activation de l'accessibilité paraît menaçante ou trop longue.
2. **Utilisateur qui garde ses messages** : veut couper Reels et Shorts tout en conservant sa messagerie et ses recherches.
3. **Utilisateur face à la pause** : veut pouvoir fermer l'appli immédiatement, sans culpabilisation ni score.

## Constats (statique, à valider sur captures)

| Fichier | Constat | Action retenue |
| --- | --- | --- |
| `app/.../ui/{OnboardingScreen,HomeSections,PickerScreen,RiskCard,StatsCard,AppStats}.kt` | Angles arrondis de `5.dp` à `20.dp` sur les conteneurs et cartes | Ramener les conteneurs à `4.dp` max (en conservant l'arrondi natif des icônes d'applis tierces dans `PauseScreen.kt`) |
| `app/.../feedback/ReviewPrompt.kt` | Absent de `main` | Ajout de la règle locale sobre (5 jours distincts + jalon atteint, Play Store uniquement, jamais pendant une pause bloquante) + tests unitaires |
| `app/.../ui/OnboardingScreen.kt` | Quatre étapes nécessaires légalement (accueil, applis, consentement explicite accessibilité, activation) | Conserver le choix de refus de même poids visuel ; éviter de couper le consentement explicite |

## À poursuivre / arbitrer

- Vérifier sur appareil réel le guidage Android 13+ (« Paramètres restreints ») et la lisibilité de l'écran de pause à `fontScale = 2f`.
- Mesurer le ressenti de sortie immédiate et de reprise du filtre Reels/Shorts sur Instagram et YouTube après mise à jour.
- Câbler `ReviewPrompt` uniquement depuis l'écran d'accueil calme (jamais depuis `PauseScreen.kt`).
