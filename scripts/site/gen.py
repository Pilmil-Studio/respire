"""Régénère les pages bilingues et leur icône dans docs ou le dossier indiqué."""

import shutil
import sys
from pathlib import Path
from string import Template

SITE = Path(__file__).resolve().parent
OUT = Path(sys.argv[1]) if len(sys.argv) > 1 else SITE.parents[1] / "docs"

EN = {
    "title": 'Reduce mindless scrolling on Android | Respire',
    "description": 'Take a breathing pause before opening selected Android apps. Respire also offers time limits and a Reels and Shorts filter. Free and offline.',
    "lead": 'You unlock your phone to check the time and your thumb is already heading for a feed. On Android, Respire puts a short breathing pause before the apps you choose. Then you decide whether to open them.',

    # Guides et réglages du téléphone
    "guides_title": 'Guides: less screen time | Respire',
    "guides_heading": 'Guides: less screen time',
    "guides_lead": 'Settings, small habits and what the research says. Practical guides to put a little friction back where the platforms removed it.',
    "settings_title": 'Cut down your screen time with your phone’s own settings',
    "purpose": 'The aim is to break the automatic gesture: a few seconds are enough to ask yourself whether you want to go in.',
    "greyscale": 'Bright icons and videos catch the eye. In <span class="path">greyscale</span>, the phone looks less like a shop window.',
    "browser": '<strong>Use the browser</strong> for social networks: the web version is often less comfortable, which slows you down.',
    "settings_limits": 'They help, but they have two limits. You can bypass them just when the urge is strongest. And they treat an app as a whole: you cannot keep Instagram messages while cutting only Reels.',
    "pause": 'Respire adds a short breathing pause before opening the apps you choose, a wait that grows with each new attempt, and a filter that leaves the Reels and Shorts player while keeping messages available. A bit of friction before opening reduces how often people open an app (Grüning et al., <em>PNAS</em>, 2023). The app is free, with no account, no ads, and no Internet access.',
}

FR = {
    "title": 'Réduire le défilement par réflexe sur Android | Respire',
    "description": 'Faites une pause avant les applis ouvertes par réflexe. Respire propose aussi des limites et un filtre Reels et Shorts. Gratuit et hors ligne.',
    "lead": 'Vous déverrouillez votre téléphone pour regarder l’heure et votre pouce file déjà vers un fil d’actualité. Sur Android, Respire place une courte pause de respiration devant les applis que vous choisissez. Ensuite, vous décidez si vous voulez les ouvrir.',

    # Limites et liens de la page d’accueil
    "limits": 'Les limites.',
    "health_notice": '<h3>Ceci n’est pas un soin</h3><p>Respire ne soigne rien et ne remplace pas un avis professionnel. Si votre usage du téléphone vous pèse, touche à votre sommeil ou à votre humeur, parlez-en à un médecin ou à un professionnel de santé.</p>',
    "settings_link": 'Limiter son temps d’écran avec les réglages du téléphone',

    # Guides et réglages du téléphone
    "guides_title": 'Guides : moins de temps d’écran | Respire',
    "guides_heading": 'Guides : moins de temps d’écran',
    "guides_lead": "Des réglages, de petites habitudes et ce que disent les études. Des guides pratiques pour remettre un peu de friction là où les plateformes l'ont enlevée.",
    "settings_title": 'Limiter son temps d’écran avec les réglages du téléphone',
    "purpose": 'Le but est de casser le geste automatique : quelques secondes suffisent pour se demander si on veut y aller.',
    "development": 'Comment l’appli est développée',
    "greyscale": 'Les couleurs vives des icônes et des vidéos attirent l’œil. En <span class="path">niveaux de gris</span>, le téléphone ressemble moins à une vitrine.',
    "browser": '<strong>Passez par le navigateur</strong> pour les réseaux sociaux : la version web est souvent moins confortable, ce qui freine.',
    "settings_limits": 'Ils sont utiles, mais ils ont deux limites. On peut les contourner au moment où l’envie est la plus forte. Et ils traitent une appli en bloc : impossible de garder les messages d’Instagram en coupant seulement les Reels.',
    "pause": 'Respire ajoute une courte pause de respiration avant d’ouvrir les applis choisies, une attente qui s’allonge à chaque nouvelle tentative, et un filtre qui quitte le lecteur de Reels et de Shorts en laissant les messages accessibles. Une friction avant l’ouverture réduit le nombre d’ouvertures (Grüning et al., <em>PNAS</em>, 2023). L’appli est gratuite, sans compte, sans pub, et n’a pas accès à Internet.',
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


# Les ressources statiques ont leur source dans docs.
public = SITE.parents[1] / "docs"
if OUT.resolve() != public.resolve():
    for name in (".nojekyll", "CNAME", "lecture.css", "robots.txt", "llms.txt",
                 "sitemap.xml", "pilmil.css", "qr-installer.svg", "fr/testeur.html"):
        shutil.copyfile(public / name, OUT / name)
    for folder in ("assets", "marketing", "pm-fonts"):
        shutil.copytree(public / folder, OUT / folder, dirs_exist_ok=True)
