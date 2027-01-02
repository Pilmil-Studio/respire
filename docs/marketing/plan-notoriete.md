# Plan de notoriété et d'adoption — Respire

Objectif : que Respire soit la réponse naturelle à « arrêter les Reels / Shorts ou faire une pause avant les réseaux sur Android, gratuitement, sans pub et sans compte ».

## Diagnostic

- Problème universel et immédiatement compris à l'écran : ouvrir Instagram ou YouTube par réflexe et se faire happer par le fil de vidéos courtes.
- Atouts vérifiables : aucune limite sur le nombre d'applis freinées, filtre Reels et Shorts inclus gratuitement (sans abonnement), aucune permission Internet, code ouvert (MPL-2.0), 6 langues (`fr, en, es, de, pl, uk`).
- Frein principal à l'adoption : l'installation (disponible sur Google Play et en APK sur GitHub Releases) et l'activation du service d'accessibilité Android (notamment le menu « Paramètres restreints » sous Android 13+ pour l'APK). La pédagogie claire de cette étape et la transparence sur le rôle exact du service sont déterminantes.

## Positionnement et mots-clés ASO

- **Promesse principale** : « Une pause avant d'ouvrir les applis réflexes. Masquer Reels et Shorts en gardant ses messages. Gratuit, hors ligne, sans compte. »
- **Mots-clés FR** : temps d'écran, arrêter le doom scroll, bloquer Reels Instagram, désactiver Shorts YouTube, pause respiration, limite applis gratuit, sans pub.
- **Mots-clés EN** : screen time, stop doomscrolling, block Instagram Reels, disable YouTube Shorts, breathing pause, app limiter free, no ads, offline.
- **Preuve de confiance** : zéro permission Internet dans le manifeste Android, code public sur GitHub, sources citées (`respire.pilmil.org/fr/pourquoi.html`), aucun score ni série culpabilisante.
- **Limite explicite** : un Reel reçu en message direct s'ouvre encore ; les changements d'interface d'Instagram ou YouTube peuvent nécessiter une mise à jour ; l'appli ne lit ni ne transmet aucun message.

## Canaux prioritaires

1. **TikTok, Instagram Reels, YouTube Shorts** : format idéal pour Respire (démonstration du réflexe et coupure immédiate des Reels/Shorts). Voir [scripts-videos-social.md](scripts-videos-social.md).
2. **Page utile sans installer** : `https://respire.pilmil.org/fr/sans-appli.html` (et `/without-an-app.html`) — excellente porte d'entrée de confiance pour Mastodon et Reddit.
3. **Communautés ciblées** : `r/nosurf`, `r/androidapps`, `r/fossdroid`, `r/degoogle`, Mastodon, LinuxFr.
4. **Annuaires** : AlternativeTo (comparables : one sec, ScreenZen, Opal), IzzyOnDroid, F-Droid (voir `../../documentation/distribution-ethique-et-fdroid.md`).

## Mesure sans traceur

Aucun SDK d'analyse dans l'appli. Relevé mensuel externe : installations et retours Google Play (`https://play.google.com/store/apps/details?id=fr.respire.app`), téléchargements APK GitHub Releases, étoiles/forks GitHub, tickets ouverts sur l'étape d'accessibilité ou le filtre Reels/Shorts.

## Ce qui dépend de Quentin

Mises à jour Google Play, dépôts IzzyOnDroid/F-Droid, tournage des 3 scripts sur téléphone réel, publication manuelle dans les communautés.
