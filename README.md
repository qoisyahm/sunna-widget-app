# SUNNA Widget App

An Android app that puts a daily Quran verse, prayer times and a tasbih counter on your home screen.

We check our phones all day, while the Quran can stay on the shelf. SUNNA puts the verse where we already look.

[**Get it on Google Play**](https://play.google.com/store/apps/details?id=app.project.secondhand) · [Privacy policy](store/privacy-policy.md)

![SUNNA screens](store/readme-screens.jpg)

## Features

- **6 home screen widgets**: today's verse, next prayer, today's schedule, daily goals, tasbih and a daily reminder
- **Prayer times** calculated on the phone with Kemenag RI parameters, with a countdown and optional notifications
- **Quran reader**: 114 surahs in Arabic with Indonesian or English translation, plus recitation by Mishary Alafasy
- **Reading streak** with 3 restores a month, and daily goals
- **SUNNA AI**: answers questions about Islam and points to verses or books. Answers can be wrong and are not a fatwa
- Indonesian and English, light and dark theme, six Arabic fonts

No account, no ads, no tracking. The main features and widgets work offline; recitation and AI need internet.

## Built with

Kotlin · Jetpack Compose (Material 3) · Glance widgets · DataStore · WorkManager · Adhan · Media3 · Firebase AI Logic (Gemini) with App Check

One module, MVVM with repositories. Code is in `app/src/main/java/id/sunna/app`:

| Folder | What is in it |
|---|---|
| `ui/` | Screens, one folder per feature |
| `widget/` | The six widgets and their updates |
| `data/` | Settings, Quran data, prayer times, streak |
| `ai/` | SUNNA AI and its error handling |
| `notify/` | Prayer time notifications |

The AI never writes verse text. It only returns a reference such as surah 2 verse 153, and the app loads the text from its own Quran data.

## Run it

1. Open the project in Android Studio and let Gradle sync.
2. Run `app` on a phone or emulator with Android 8.0 (API 26) or newer.

AI features need your own Firebase project: put its `google-services.json` in `app/`. Everything else works without it.

Tests: `./gradlew testDebugUnitTest`

## Credits

- Quran text: [Tanzil Project](https://tanzil.net), Uthmani 1.1, unmodified (CC BY 3.0)
- Translations: Kemenag RI (Indonesian) and Pickthall, 1930 (English), via Tanzil
- Recitation: Mishary Rashid Alafasy, streamed from [EveryAyah](https://everyayah.com)
- Photos from Unsplash and fonts under the SIL Open Font License

Full sources and licenses: [`SOURCES.txt`](app/src/main/assets/SOURCES.txt)

## Tentang proyek

SUNNA dibuat sebagai proyek UAS dan sudah rilis di Google Play untuk pengguna di Indonesia.
