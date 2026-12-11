**Install or update:** Obtainium picks this up automatically, or download `offline-bible-v0.3.0.apk` below. It installs over earlier versions and keeps your translations, highlights, bookmarks and notes.

### Fixes
- **Your highlights, bookmarks and notes are now actually backed up.** They used to share a database with the downloaded Bible texts, which pushed the app past Android's 25 MB backup limit, so Android backed up nothing at all. They now have their own small database that's included in backups; Bible texts are left out since they can be downloaded again. Existing notes are moved over automatically on first launch.
- **Search finds words with apostrophes.** Typing `mother's womb` didn't find "mother’s womb" because the text uses curly apostrophes. Search now also ignores case and accents in every language, not just English. Existing translations are re-indexed once when you update; this takes a few seconds on first launch.
- **Status bar icons stay visible** when the app's theme differs from your phone's (for example the app set to Dark on a light phone).
- Search can no longer fail on words like AND, OR or NOT, and shows a message instead of crashing if a search can't run.
- A problem in a background task (a download or a delete) can no longer close the app.
- A download containing a repeated verse no longer fails the whole install.
- The size shown for a translation stays accurate when two downloads run at the same time.

Signing certificate SHA-256 (same as before): `f7a28dd151c2da715ce1cb735dcb0ead3c5137ec18c37fc2a590e5943d3f7016`
