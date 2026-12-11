# Offline Bible (Android)

An Android Bible reader built for reading without a connection. You download whole translations
onto the phone, then read, navigate, search, highlight and take notes entirely offline.
The ESV is supported too, within the limits Crossway sets (see below).

| Reader | Poetry, dark theme | Go to | Search | Translations |
|---|---|---|---|---|
| ![](docs/screenshots/reader_john3.png) | ![](docs/screenshots/reader_psalm23_dark.png) | ![](docs/screenshots/picker.png) | ![](docs/screenshots/search.png) | ![](docs/screenshots/translations.png) |

## Features

**Translations**
- Browse and download complete translations from the [Free Use Bible API](https://bible.helloao.org)
  (BSB, WEB, KJV, NET, LSV, ASV, LEB and many more, in dozens of languages). Its license is shown next to it.
- Each translation shows its download size and about how much space it takes on the phone
  (roughly twice the download, because of the search index: the BSB is a 7.6 MB download and uses
  14 MB). Installed ones show the space they use, next to the total and the phone's free space.
- Downloads run in the background with a progress bar and can be cancelled. An interrupted
  download is cleaned up and never shows as installed.
- Switch translations from the reader's top bar. Delete one to free its space (the database is
  compacted afterwards); your notes stay.

**ESV (English Standard Version)**
- Crossway's [ESV API terms](https://api.esv.org) don't allow the whole ESV to be stored on a
  device: at most **500 verses, and never more than half of any book**. So the ESV can't be a
  full offline download in this app or any other app built on the public API.
- What the app does instead: you add your own free API key (the terms forbid shipping a shared
  key). Chapters are fetched as you read them, and the most recently read ones, up to 500
  verses, are kept for offline reading. Older chapters are dropped automatically
  ([`EsvCachePolicy`](app/src/main/java/com/offlinebible/app/data/esv/EsvCachePolicy.kt)).
  One-chapter books such as Jude are shown but never stored, since one chapter is the whole book.
- The required copyright notice and a link to esv.org are shown on every ESV chapter.
- A **fully offline ESV needs a license from Crossway**, and Crossway's policy is to license
  organizations, not individual developers
  ([licensing form](https://crosswaygnp.formstack.com/forms/esv_digital_licensing_proposal)).
  The app is built so a licensed ESV file could be installed like any other translation.

**Reading**
- Swipe left and right through all 1,189 chapters, book to book. Previous/next buttons sit at the end of each chapter.
- Section headings, paragraphs, poetry with indented lines, words of Jesus in red, and footnotes.
- Text size, line spacing, serif or sans-serif, light / dark / sepia / system theme, and options
  to hide verse numbers or headings. You can keep the screen on while reading.
- The app reopens where you left off.

**Navigation**
- Tap the chapter title to open **Go to**: type a reference the way you'd say it (`John 3:16`,
  `jn 3 16`, `1 cor 13`, `ps 23`, `II Tim 3:16`, `Jude 5`), or pick a book and then a chapter.
- Recently read chapters appear as one-tap chips.

**Search**
- Fast offline full-text search (SQLite FTS) across the whole Bible, the Old Testament or the New
  Testament. Use `"quotes"` for an exact phrase. The last word matches as a prefix (`forgiv` finds
  forgive, forgiven, forgiveness). Case, accents and straight or curly apostrophes don't matter,
  in any language.

**Study**
- Tap verses to select them, then highlight (4 colours), bookmark, write a note, copy, share, or
  **compare** the verse across every translation you have.
- Highlights, bookmarks and notes are tied to the reference, not the translation, so they show up
  whichever translation you read. "My study" lists them all.
- Highlights, bookmarks, notes and settings are included in Android backup. They're kept in their
  own small database for this; Bible texts are left out, since they can be downloaded again and
  would exceed Android's 25 MB backup limit.

## Ideas for later

- Reading plans with daily reminders, and a verse-of-the-day home-screen widget.
- Cross-references, Strong's numbers and a dictionary (open datasets exist for these).
- Side-by-side parallel reading of two translations.
- Export and import of notes and highlights (JSON/Markdown) and optional sync.
- Audio Bible: the helloao API lists audio for some translations.

## Installing with Obtainium

1. Install [Obtainium](https://github.com/ImranR98/Obtainium) on your phone.
2. Tap **Add App** and paste `https://github.com/S1C1C1/OfflineBibleApp`.
3. Tap **Add**, then **Install**. Obtainium checks this repo's releases and offers updates as they're published.

Each release attaches one signed APK (`offline-bible-vX.Y.Z.apk`), tagged `vX.Y.Z`.

## Building

Requirements: JDK 17 or newer and the Android SDK (platform 35). Open the folder in Android Studio,
or from the command line:

```bash
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Install it with
`adb install app/build/outputs/apk/debug/app-debug.apk`, or copy it to the phone and open it.

### Release builds

Release APKs are signed with the key in `signing/` (`offline-bible-release.jks` and
`keystore.properties`), which is kept out of git. Every update must be signed with that same key,
or Android refuses to install it over the existing app. To publish a new version:

1. Increase `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Put the `signing/` folder back in the project root and run `./gradlew assembleRelease`.
3. Copy `app/build/outputs/apk/release/app-release.apk` to `dist/offline-bible-v<versionName>.apk`,
   write release notes in `dist/notes-v<versionName>.md`, and commit both.
4. Push a tag (`git tag v<versionName> && git push origin v<versionName>`), or publish a release
   with that tag on GitHub's website. Either way, the [Publish release](.github/workflows/release.yml)
   workflow checks the APK's signing key and attaches the APK to the release.

Tests run on the JVM (Robolectric), with no device needed:

```bash
./gradlew testDebugUnitTest
```

They cover the reference parser, the ESV storage limits, the text parsers, and a full
download → store → read → search → delete run against a local server with a small BSB sample.
`./gradlew recordRoborazziDebug` regenerates the screenshots above in `app/build/outputs/roborazzi/`.

## How it's built

Kotlin, Jetpack Compose (Material 3), Room with SQLite FTS4, and coroutines. There are no analytics
and no ads. The only network calls are to bible.helloao.org (the translation list and downloads)
and api.esv.org (ESV chapters, with your key).

```
app/src/main/java/com/offlinebible/app/
  data/        Canon (66 books, verse counts), reference parser, Room databases
               (bible.db: texts, search index, ESV cache; study.db: highlights, bookmarks, notes),
               translation installer (streaming JSON), ESV client, parser and storage policy
  ui/reader/   Pager reader, verse selection, highlights, notes, compare
  ui/picker/   Go-to: reference box, book and chapter grid
  ui/search/   Full-text search
  ui/translations/  Download manager and ESV setup
  ui/study/    Bookmarks, highlights, notes
  ui/settings/ Reading preferences, licenses
```

## Licenses of the texts

Each downloadable translation carries its own license (most are public domain), shown in the
Translations screen. ESV® text: © 2001 by Crossway, a publishing ministry of Good News
Publishers. Used by permission. All rights reserved. ESV text may only be used under the
[ESV API terms](https://api.esv.org), which also bar processing it with AI systems.
