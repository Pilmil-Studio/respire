# Respire

**English** · [Français](README.fr.md)

<p align="center">
  <img src="docs/marketing/out/en/readme_banner.png" alt="Respire — A pause before autopilot. Offline, no account." width="100%">
</p>

[![Build](https://github.com/Pilmil-Studio/respire/actions/workflows/build.yml/badge.svg)](https://github.com/Pilmil-Studio/respire/actions/workflows/build.yml)

Respire puts a breathing pause in front of the apps that pull you in, and can hide Instagram Reels and YouTube Shorts while leaving the rest of those apps usable. On Android, it also limits how long a session lasts and how many times a day you can open each app. On iOS (`iosApp/` + `:shared`), it provides the 4 s / 6 s cardiac coherence screen with dark theme and optional daily local reminder (`UNUserNotificationCenter`).

No Internet permission, no trackers, no account. Everything stays on your phone.

**[Respire website](https://respire.pilmil.org/)** · **Google Play** (soon) · **[Download APK](https://github.com/Pilmil-Studio/respire/releases/latest)** · [Why these choices](https://respire.pilmil.org/why.html) · [Privacy policy](https://respire.pilmil.org/privacy.html)

**Before the Google Play release:** [join the internal test](https://play.google.com/apps/internaltest/4701443078606336635) (only for people already on the tester list: [ask for access by e-mail](mailto:contact@pilmil.org?subject=Tester%20Respire)).

Available in English, French, Spanish, German, Polish and Ukrainian.

## Why these features

The app keeps only what you need: the explanations live here and on the page [Why Respire works the way it does](https://respire.pilmil.org/why.html), with full sources. Each feature rests on a study or on a design choice, flagged as such.

| Feature | What it does | Why |
|---|---|---|
| **Pause before opening & intention** | A breathing screen with a countdown, intention chips (*Specific message*, *Quick lookup*, *Just a habit*), and the question "Why are you opening it now?". Closing is available immediately, opening only once the countdown ends. | Friction before opening social apps reduced opening attempts and made openings more intentional (Grüning, Riedel & Lorenz-Spreen, *PNAS* 2023; Haliburton et al., *CHI* 2024). |
| **Growing delay** | Each new attempt within the hour adds a few seconds. | Design choice: same friction principle, stronger when the urge repeats. No study compares a fixed and a growing wait. |
| **Session end** | An opening only lasts a set time (10 min by default). If you are still in the app after this duration, the pause returns mid-scroll to create an exit point. | Design choice: an endless feed offers no moment to stop; session end creates one. |
| **Daily limit** | After a set number of opens per app per day, the app is blocked until tomorrow. Extending a session counts as an open. | Letting people set limits on their screen time reduced use of the tracked apps by 16% over 12 weeks (Allcott, Gentzkow & Song, *American Economic Review* 2022). |
| **Risky hours** | During a time range you choose (10 pm to 7 am by default, suggested from your own hourly data), the wait is doubled and opens are capped, at zero by default. | Design choice: tune the tool from your own data rather than a general rule. Effect not measured. |
| **Loosening lock** | Removing an app or relaxing a rule requires a 30-second wait. | People tend to take breaks from such tools and quickly fall back into overuse (Haliburton et al., 2024). |
| **Reels and Shorts filter** | Leaves Instagram or YouTube when the full-screen short-video player appears. Reels sent in a direct message still open. | Design choice: removes the endless feed while keeping messages, search and regular videos. Effect not measured. |
| **Home screen widget & saved time** | A discreet home screen widget and 7-day summary show avoided openings and estimated minutes saved, with no streak counter. | Design choice: calm feedback without scores or badges. |

Available in six languages: English, French, Spanish, German, Polish and Ukrainian (follows the phone language, or pick one in Android settings, Apps, Respire, Language).

Default settings: 10 s wait, +5 s per attempt within the hour, 10-minute sessions, 6 opens per app per day. Risky hours are off until you turn them on.

Tap a day in the weekly chart to see it hour by hour and find your most tempting time. Tap an app in the list to see its week: temptations, opens, how often you gave up, and its most tempting hour.

## Design commitments

- **No Internet permission**: Respire declares no network access in its Android manifest, so nothing you do can ever leave your phone.
- **No limit on the number of apps**: slowing down as many apps as you want, filtering Reels/Shorts and viewing your weekly summary are all included for free.
- **No score or daily streak counter**: opening an app after the pause is information, not a failure, and never resets a counter to zero.

## Why Respire is free

I spend too much time scrolling endless feeds myself, and people close to me have needed the same help. Apps that really help do exist, but their most useful features are often behind a paywall: daily limits, blocking Reels or Shorts, statistics. Respire aims to make these tools available to everyone, with no subscription, no ads and no data collection. Someone who wants to take back control of their time should not have to pay for it.

## Install

1. Download `Respire.apk` from the [latest release](../../releases/latest) on your phone and install it (Android will ask you to allow installs from your browser or file manager).
2. Open Respire. The short welcome walks you through the same steps (you can skip it, and replay it from Settings). Otherwise tap **Choose apps** and turn on the apps to slow down.
3. Tap **Open settings** (or the **Inactive** badge) and turn on **Respire** in Accessibility settings.
4. **Android 13 and later**: if the switch is greyed out ("restricted setting"), go to Settings > Apps > Respire > ⋮ menu > **Allow restricted settings**, then repeat step 3.
5. On some Android skins (Xiaomi, Huawei, Oppo...), turn off battery optimization for Respire, or the system may stop the service.

On Android 13 and later, you can pick the app language in Settings > Apps > Respire > Language.

## Privacy

Respire uses an Accessibility Service, which is the only way on Android to detect which app is opening.

- **Pauses** only use the package name of the app in the foreground.
- **Reels and Shorts filter** (off by default): only inside Instagram, YouTube and Facebook, the service checks the technical IDs of on-screen elements (and, in Facebook, the accessibility labels of interface elements) to spot the short-video player. The Facebook filter works when Facebook is set to English; other languages are still being collected. It never reads text, messages or images.
- Settings and counters stay in the app's local storage. The manifest declares no `INTERNET` permission, so nothing can be sent anywhere.

## Build from source

The repository builds itself with GitHub Actions on every push and publishes the APK to the `latest` release.

To build locally, open the folder in Android Studio, or run:

```bash
./gradlew assembleDebug
```

Requirements: JDK 17. The project uses Kotlin, Jetpack Compose / Compose Multiplatform (`:app`, `:shared` KMP Android/iOS, `iosApp/`, and the `pilmil-core` submodule with `pilmil.allowAutoBackup`), with a minimum of Android 8.0 (API 26). The iOS simulator build is checked by `.github/workflows/ios.yml`.

Run the unit tests with `./gradlew testReleaseUnitTest`.

Release builds (`assembleRelease`, `bundleRelease`) refuse to run without an upload key; they never fall back to the public test key. Set `RELEASE_KEYSTORE` (path to an existing keystore file), `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and, if it differs from the store password, `RELEASE_KEY_PASSWORD`. In CI these come from the secrets `RELEASE_KEYSTORE_B64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD`. Debug builds are unaffected.

## Known limits

- Anyone can turn the service off in Accessibility settings. The lock only protects Respire's own settings.
- The Reels and Shorts filter relies on view IDs (and, for Facebook, accessibility labels in English) that Instagram, YouTube or Facebook may change in an update.
- Apps opened from a link inside another app also trigger the pause. This is intended.

## How Respire is made

Respire is published by Pilmil Studio, an independent developer. Contact: contact@pilmil.org. The code was developed with the help of an AI assistant (Claude, by Anthropic): the app itself embeds no artificial intelligence, all its rules are purely deterministic, and I want to state this plainly.

What that means in practice:

- **The decisions are human.** Which problem to solve, which features to keep based on the studies cited below, what to leave out (streaks, badges, reminders; the only notification, optional, warns that Android stopped the service), the design, and every fix after testing on a real phone.
- **You don't have to take my word for it.** The full source is here under the MPL-2.0. The manifest declares no `INTERNET` permission, so even a bug cannot send data anywhere. The accessibility code is in [`PauseService.kt`](app/src/main/java/fr/respire/app/PauseService.kt) and [`ShortFormBlocker.kt`](app/src/main/java/fr/respire/app/ShortFormBlocker.kt).
- **The rules are tested.** Everything that decides a wait or a block lives in [`Rules.kt`](app/src/main/java/fr/respire/app/Rules.kt), with no Android dependency, and is covered by unit tests run on every build (including daylight saving time changes and time ranges that cross midnight).
- **Someone answers for it.** If you find a bug, a privacy concern or something unclear, [open an issue](https://github.com/Pilmil-Studio/respire/issues) or write to contact@pilmil.org. Reviews of the accessibility code are especially welcome.

## License

Copyright (C) 2026 Pilmil Studio

Respire is free software, distributed under the [Mozilla Public License 2.0](LICENSE) (MPL-2.0): you can use, study, modify and redistribute it; files you modify must stay under the same license, with their source code.

The fonts in `app/src/main/res/font/` keep their own SIL Open Font License (see `licences/`).

## Credits

- View IDs for Reels and Shorts detection: [short-video-rules](https://github.com/bhargavprajapati949/short-video-rules) (MIT) and [appblock](https://github.com/rubberpencils/appblock).
- Fonts: [Fraunces](https://github.com/undercasetype/Fraunces) and [Nunito](https://github.com/googlefonts/nunito), SIL Open Font License, see `licences/`.

## References

- Grüning, D. J., Riedel, F., & Lorenz-Spreen, P. (2023). Directing smartphone use through the self-nudge app one sec. *PNAS*. [doi:10.1073/pnas.2213114120](https://doi.org/10.1073/pnas.2213114120)
- Haliburton, L., Grüning, D. J., Riedel, F., Schmidt, A., & Terzimehić, N. (2024). A longitudinal in-the-wild investigation of design frictions to prevent smartphone overuse. *CHI 2024*.
- Allcott, H., Gentzkow, M., & Song, L. (2021). Digital Addiction. *NBER Working Paper* 28936. [nber.org/papers/w28936](https://www.nber.org/papers/w28936)

## From the same studio (Pilmil Studio)

- **[Sommelle](https://github.com/Pilmil-Studio/sommelle)**: 6-to-8-week CBT-I insomnia support app, free, open source and offline.
- **[Lunaison](https://github.com/Pilmil-Studio/lunaison)**: private menstrual cycle tracker with referenced medical guides and serverless partner sharing.
- **[Sauve](https://github.com/Pilmil-Studio/sauve)**: anti-panic first aid guide, free, open source and offline, with hands-free voice and haptic guidance.
- **[Sillon](https://github.com/Pilmil-Studio/sillon)**: living vegetable garden planner and agronomic calendar based on the last frost date, free, open source and offline.
- **[Fredonne](https://github.com/Pilmil-Studio/fredonne)**: single-voice melody entry, offline acoustic playback and transposition, free, open source and offline.

## Guides

[Mode d’emploi](https://respire.pilmil.org/fr/guides.html) · [User guides](https://respire.pilmil.org/guides.html)
