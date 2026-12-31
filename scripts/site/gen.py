"""Régénère les pages bilingues et leur icône dans docs ou le dossier indiqué."""

import sys
from pathlib import Path
from string import Template

SITE = Path(__file__).resolve().parent
OUT = Path(sys.argv[1]) if len(sys.argv) > 1 else SITE.parents[1] / "docs"

EN = {
    "title": 'Respire: a pause before the apps you open on autopilot',
    "description": 'Free, open-source Android app against doomscrolling. A breathing pause before the apps you open without thinking, session and daily limits, Reels and Shorts filter. No trackers.',
    "lead": 'Respire is a free Android app that puts a breathing pause in front of the apps you open without thinking. Close them in one tap, or wait a few seconds and open them on purpose.',

    # Guides et réglages du téléphone
    "guides_title": 'Guides: take back your attention : Respire',
    "guides_heading": 'Guides: take back your attention',
    "guides_lead": 'Simple settings, small habits and what the research says. Practical guides to put a little friction back where the platforms removed it.',
    "settings_title": 'Take back control of your phone without installing anything',
    "purpose": 'The aim is to break the automatic gesture: a few seconds are enough to ask yourself whether you really want to go in.',
    "greyscale": 'Bright icons and videos catch the eye. In <span class="path">greyscale</span>, the phone becomes a tool rather than a shop window.',
    "browser": '<strong>Use the browser</strong> for social networks: the web version is often less comfortable, which is the point.',
    "settings_limits": 'They help, but they have two limits. They can be bypassed in two taps, exactly when the urge is strongest. And they treat an app as a whole: you cannot keep Instagram messages while cutting only Reels.',
    "pause": 'Respire adds what is missing: a short breathing pause before opening the apps you choose, a wait that grows with each new attempt, and a filter that leaves the Reels and Shorts player while keeping messages available. A bit of friction before opening reduces how often people open an app (Grüning et al., <em>PNAS</em>, 2023). The app is free, with no account, no ads, and no Internet access.',
}

FR = {
    "title": 'Respire : une pause avant les applis ouvertes par réflexe',
    "description": 'Appli Android qui place une courte pause de respiration devant les applis que vous choisissez, avec des limites que vous réglez et un filtre pour les Reels et les Shorts. Gratuite, libre, sans accès à Internet.',
    "lead": 'Respire place quelques secondes de respiration devant les applis Android que vous choisissez, le temps de décider si vous voulez vraiment les ouvrir.',

    # Limites et liens de la page d’accueil
    "limits": 'Les limites, dites franchement.',
    "health_notice": '<h3>Ce n’est pas un soin</h3><p>Respire est un outil pour vous aider à ouvrir vos applis en conscience : elle ne soigne rien et ne remplace pas un avis professionnel. Si votre usage du téléphone vous pèse, touche à votre sommeil ou à votre humeur, parlez-en à un médecin ou à un professionnel de santé.</p>',
    "settings_link": 'Reprendre la main sans rien installer',

    # Guides et réglages du téléphone
    "guides_title": 'Guides : reprendre la main sur son attention : Respire',
    "guides_heading": 'Guides : reprendre la main sur son attention',
    "guides_lead": "Des réglages simples, de petites habitudes et ce que disent les études. Des guides pratiques pour remettre un peu de friction là où les plateformes l'ont enlevée.",
    "settings_title": 'Reprendre la main sur son téléphone, sans rien installer',
    "purpose": 'Le but est de casser le geste automatique : quelques secondes suffisent pour se demander si on veut vraiment y aller.',
    "development": 'Comment l’appli est fabriquée',
    "greyscale": 'Les couleurs vives des icônes et des vidéos attirent l’œil. En <span class="path">niveaux de gris</span>, le téléphone devient un outil plus qu’une vitrine.',
    "browser": '<strong>Passez par le navigateur</strong> pour les réseaux sociaux : la version web est souvent moins confortable, et c’est le but.',
    "settings_limits": 'Ils sont utiles, mais ils ont deux limites. Ils se contournent en deux gestes, au moment précis où l’envie est la plus forte. Et ils traitent une appli en bloc : impossible de garder les messages d’Instagram en coupant seulement les Reels.',
    "pause": 'Respire ajoute ce qui manque : une courte pause de respiration avant d’ouvrir les applis choisies, une attente qui s’allonge à chaque nouvelle tentative, et un filtre qui quitte le lecteur de Reels et de Shorts en laissant les messages accessibles. Une friction avant l’ouverture réduit le nombre d’ouvertures (Grüning et al., <em>PNAS</em>, 2023). L’appli est gratuite, sans compte, sans pub, et n’a pas accès à Internet.',
}

# Les scripts des pages utilisent déjà les interpolations JavaScript en dollar.
class Page(Template):
    delimiter = "@@"


for source in (SITE / "templates").rglob("*.html"):
    relative = source.relative_to(SITE / "templates")
    texts = FR if relative.parts[0] == "fr" else EN
    page = Page(source.read_text(encoding="utf-8")).substitute(texts)
    destination = OUT / relative
    destination.parent.mkdir(parents=True, exist_ok=True)
    destination.write_text(page, encoding="utf-8")

(OUT / "assets").mkdir(parents=True, exist_ok=True)
(OUT / "assets" / "icon.svg").write_text('<svg viewBox="0 0 108 108" xmlns="http://www.w3.org/2000/svg"><rect width="108" height="108" rx="30" fill="#4E7363"/><circle cx="54" cy="54" r="22" fill="none" stroke="#EDEEE6" stroke-width="3"/><circle cx="54" cy="54" r="9" fill="#EDEEE6"/></svg>', encoding="utf-8")
