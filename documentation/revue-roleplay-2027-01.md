# Revue en roleplay et allègement — Respire (janvier 2027)

## Personas joués

1. **Doom-scroller à 23 h 30 (1re ouverture)** : ouvre Instagram ou YouTube par réflexe et décroche si l'activation du service d'accessibilité paraît menaçante, opaque ou trop longue.
2. **Utilisateur qui garde ses messages (usage quotidien à un pouce)** : veut couper Reels et Shorts plein écran tout en conservant ses messages privés et ses recherches.
3. **Lecteur en `fontScale = 2f` et TalkBack face à la pause** : veut pouvoir fermer l'appli immédiatement, sans culpabilisation, score punitif ni texte coupé.

## Tableau d'élagage et de corrections

| Fichier / zone | Constat | Risque / effet | Statut |
| --- | --- | --- | --- |
| `app/src/main/java/fr/respire/app/ui/{OnboardingScreen,HomeSections,PickerScreen,RiskCard,StatsCard,AppStats}.kt` | Conteneurs et encadrés en `RoundedCornerShape(5.dp..20.dp)` | Non conforme à la règle Pilmil (`<= 4.dp`) | Fait (`4.dp` sur les conteneurs ; `PauseScreen.kt:456-458` conserve `9.dp` uniquement pour le masque natif des icônes d'applis tierces) |
| `app/src/main/java/fr/respire/app/feedback/ReviewPrompt.kt` | Absent de `main` | Aucune base sobre pour une future invite Play Store | Fait (règle pure hors ligne + tests, **inactive** sans SDK Play Core tant qu'un renvoi hors ligne n'est pas branché) |
| `app/src/main/java/fr/respire/app/ui/OnboardingScreen.kt:61,92` | 4 étapes d'onboarding (accueil, applis, consentement explicite accessibilité, activation) | Peut sembler long, mais nécessaire pour respecter les règles Google Play d'accessibilité | Invariant à conserver (ne pas fusionner le consentement explicite ni affaiblir le bouton de refus) |
| `app/src/main/java/fr/respire/app/ui/{RiskCard.kt:99,PickerScreen.kt:97,PauseScreen.kt:286,449}` | Pastilles/boutons ronds `RoundedCornerShape(50)` | Forme pilule résiduelle sur quelques contrôles | Proposé pour validation produit (basculer vers `4.dp` après contrôle visuel) |
| `app/src/main/java/fr/respire/app/ui/PauseScreen.kt:79-458` | Bouton fermer immédiat, attente avant ouverture, zéro permission `INTERNET` | Confiance et maîtrise utilisateur | Invariant à conserver |

## Ce qui reste à vérifier

- Vérifier sur appareil réel le guidage Android 13+ (« Paramètres restreints ») et la lisibilité de `PauseScreen.kt` à `fontScale = 2f` et TalkBack.
- Tester en conditions réelles le filtre Reels/Shorts sur Instagram et YouTube après mise à jour de ces applis.
- Câbler `ReviewPrompt` uniquement depuis un écran calme hors ligne si un renvoi manuel vers Play Store est retenu (jamais depuis `PauseScreen.kt`).
