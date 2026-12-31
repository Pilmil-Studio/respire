# Analyse concurrentielle : Respire face à One Sec, ScreenZen, Opal et Jomo

Décembre 2026. Ce document compare factuellement le positionnement fonctionnel, économique et technique de **Respire** face à quatre applications de référence du temps d’écran et de la régulation attentionnelle : **One Sec**, **ScreenZen**, **Opal** et **Jomo**.

## 1. Synthèse comparative

| Critère | Respire | One Sec | ScreenZen | Opal | Jomo |
|---|---|---|---|---|---|
| Modèle économique | Gratuit, illimité, logiciel libre (MPL-2.0) | Gratuit limité (1 appli), abonnement Pro pour illimité | Gratuit financé par dons / option supporter | Freemium, abonnement annuel ou à vie élevé | Freemium, abonnement Plus pour règles avancées |
| Permission `INTERNET` (Android) | Aucune (`0` requête réseau) | Oui | Oui | Oui | Oui |
| Compte utilisateur / Cloud | Aucun | Optionnel / synchro | Optionnel | Compte requis | Compte / synchro |
| Export & sauvegarde locale | Conteneur chiffré `.pilmil` (AES-256-GCM) + JSON lisible | Limité à la plateforme | Export basique | Cloud propriétaire | Cloud propriétaire |
| Friction d’ouverture | Respiration guidée 4 s / 6 s, fermeture immédiate | Respiration guidée avant ouverture | Pause + compteur / message | Blocage strict, minuterie | Pause, défi ou blocage strict |
| Allongement progressif | Oui (`+pas` par tentative dans l’heure, doublé en plage) | Optionnel / palier | Oui (délai croissant) | Non centré sur la respiration | Règles d’intention |
| Nombre d’applis protégées | Illimité | 1 en gratuit, illimité en Pro | Illimité | Illimité selon formule | Limité en gratuit |
| Règles par application | Oui (surcharges quota, attente, session, formats courts) | Oui (Pro) | Oui | Oui | Oui |
| Plages programmées | Oui (Concentration, Coucher, Personnalisée, multi-jours, passage minuit) | Via automatisations système | Oui | Oui (Sessions) | Oui |
| Verrou anti-impulsion | 30 s standard, 60 s en plage verrouillée active | Paramétrable (Pro) | Délai de désactivation | Mode verrouillé strict | Mode strict |
| Intention & alternatives | 4 intentions + alternatives personnelles + bilan local | Question d’intention + alternatives | Intention avant ouverture | Intention limitée | Intention / journalisation |
| Filtrage formats courts | Reels (Instagram, Facebook), Shorts (YouTube), TikTok, Snapchat Spotlight | Non ciblé par vue interne Android | Limité (blocage appli ou navigateur) | Non sur les vues internes Android | Non sur les vues internes Android |
| Métriques & motivation | Bilan 7 j / 8 sem., estimation temps préservé, aucune série culpabilisante | Séries et scores | Séries (streaks) | Scores de concentration, classement | Séries et statistiques |
| iOS | Cohérence cardiaque + bilan/réglages KMP ; couche Screen Time prête sous drapeau en attente de l’entitlement Apple | Screen Time + Raccourcis | Screen Time | Screen Time | Screen Time |

## 2. Forces et arbitrages de Respire

### Ce qui différencie Respire

- **Confidentialité vérifiable par l’architecture** : absence totale de permission `INTERNET` dans le manifeste Android (contrôlée sur le manifeste fusionné), aucun compte, aucun traceur, aucun envoi de télémétrie.
- **Gratuité illimitée sans friction commerciale** : pas de plafond à une application, pas de verrou payant pour les plages horaires, les règles par application, les alternatives saines ou l’export chiffré `.pilmil`.
- **Sauvegarde locale souveraine** : intégration de `BackupVault` (`pilmil-core`, PBKDF2-HMAC-SHA256 600 000 itérations + GZIP + AES-256-GCM) et export JSON lisible, entièrement hors ligne.
- **Sobriété anti-culpabilisation** : aucune série (« streak ») à préserver ni score anxiogène ; le bilan hebdomadaire affiche simplement le nombre de renoncements, l’heure de pic, la répartition des intentions et une estimation honnête du temps préservé.
- **Détection locale des formats courts** : masquage ciblé des lecteurs plein écran (Reels Instagram/Facebook, Shorts YouTube, TikTok, Snapchat Spotlight) afin de laisser la messagerie et les recherches utilisables.

### Limites actuelles et chantiers dépendant de l’externe

- **Fragilité structurelle des lecteurs tiers sur Android** : les identifiants de vues et descriptions d’accessibilité d’Instagram, YouTube, Facebook, TikTok et Snapchat évoluent sans préavis ; le moteur est testé hors appareil par fixtures, mais la validation sur appareil réel reste indispensable après chaque mise à jour tierce.
- **Facebook en langue anglaise** : les libellés vérifiés sur appareil couvrent aujourd’hui l’anglais (`Reels tab details`, `Reel details`) ; les libellés localisés (français, etc.) doivent être relevés sur appareil avant activation générale.
- **iOS Screen Time** : contrairement à One Sec, Opal et Jomo déjà dotés de l’entitlement Apple `com.apple.developer.family-controls`, Respire ne peut pas encore activer son bouclier Screen Time sur l’App Store tant que l’autorisation n’est pas délivrée par Apple. La couche Swift (`FamilyControls`, `ManagedSettings`, `DeviceActivity`) est préparée derrière le drapeau de compilation `RESPIRE_FAMILY_CONTROLS_ENABLED`.
- **Pas de blocage synchronisé multi-appareils** : conséquence directe du choix hors ligne sans serveur ni compte. L’utilisateur transfère ses données manuellement via un fichier `.pilmil` chiffré.
- **Pas de mode « blocage absolu sans sortie »** : Respire freine sans piéger ; la sortie (« Fermer ») reste disponible immédiatement et le verrou anti-impulsion (30 s / 60 s) limite l’assouplissement sur coup de tête sans empêcher un choix réfléchi.

## 3. Références scientifiques retenues

- Grüning, D. J., Riedel, F., & Lorenz-Spreen, P. (2023), *Directing smartphone use through the self-nudge app one sec*, PNAS.
- Haliburton, L., et al. (2024), travaux sur les interventions de friction et la prévention des désactivations impulsives, CHI.
- Allcott, H., Gentzkow, M., & Song, L. (2022), effets des limites d’usage sur les plateformes numériques.
