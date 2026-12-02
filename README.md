# al-quran

**Al Quran** — an Android app (Foxses Studio) that shows the Quran page by page in the
IndoPak 16-line mushaf, as printed. Works fully offline: no internet permission, no ads,
no tracking. Bangla or English interface, with Bangla or English meaning.

Website: [alquran.foxses.com](https://alquran.foxses.com) · Contact: support@foxses.com

> **Keep this repository private.** `app/src/main/assets/` holds Quran Foundation content
> (text, layout, font) and two translations. Their terms do not allow it in a public
> repository. See `docs/play-store/README.md`.

| Folder | What |
|---|---|
| `app/` | The Android app — Kotlin, plain Android views, no libraries |
| `tools/` | `fetch-data.mjs` (builds the app's assets), `build-site.mjs` (website home pages), `fetch-audio.mjs` (unused since 1.3) |
| `website/` | alquran.foxses.com — static site, nginx, deploys on Coolify (`website/README.md`) |
| `docs/` | Product docs (PRD, architecture, rules, phases, design, memory) and `docs/play-store/` |

## Build

Docker only, no Android Studio needed:

```
docker run --rm -v "<repo>:/src:ro" -v "<repo>/keystore:/keys" -v "<repo>/dist:/out" \
  -v foxses-android-sdk:/sdk -v foxses-gradle-cache:/home/gradle/.gradle \
  gradle:8.14.3-jdk17 bash /src/docker-build.sh
```

Output: `dist/al-quran-<version>.aab` (Google Play) and `.apk`.

The signing key lives in `keystore/` — **not in git**. Keep a backup; without it no
update can be published.
