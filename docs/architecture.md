---
title: Foxses Quran — Architecture
product: Foxses Quran
type: Architecture
status: Draft v1
created: 2026-12-01
updated: 2026-12-01
---

# Architecture

## System Architecture

```
 build time (একবার, developer-এর PC)            run time (phone, offline)
 ┌──────────────────────────────┐              ┌──────────────────────────────────┐
 │ tools/fetch-data.mjs (Node)  │              │ MainActivity  (সূরা তালিকা)       │
 │  ├─ api.qurancdn.com qdc     │  assets/     │   │  Intent(page, line)            │
 │  │   /verses/by_page?mushaf=7│ ───────────► │   ▼                                │
 │  ├─ /chapters?language=bn    │  pages.txt   │ ReaderActivity                     │
 │  └─ quran.com font .ttf      │  surahs.tsv  │   ├─ PageView (custom View, আঁকে)  │
 └──────────────────────────────┘  pagemeta.tsv│   └─ swipe → page turn animation   │
                                    fonts/     │                                    │
                                               │ Mushaf (singleton, assets parse)   │
                                               │ Bookmark (SharedPreferences)       │
                                               └──────────────────────────────────┘
```

Server নেই, API নেই, database নেই।

## Application Flow — পৃষ্ঠা আঁকা

1. `Mushaf.load(context)` — প্রথমবার background thread-এ `pages.txt` পড়ে `Array<Page>` বানায় (৫৪৮)।
2. `PageView.setPage(page)` → `onDraw`:
   1. কাগজের রং, তারপর ফ্রেম (বাইরের রেখা, নকশার ফিতা, ভেতরের রেখা)।
   2. ফ্রেমের বাইরে header (পারা · পৃষ্ঠা · সূরা)।
   3. ভেতরের উচ্চতা ১৬ ভাগ; প্রতি ভাগের নিচে hairline রেখা।
   4. প্রতিটা লাইন: type `W` হলে শব্দগুলো মেপে justify (শব্দের ফাঁক সমান ভাগ); না আঁটলে `textScaleX` কমায়। `S` হলে সূরার শিরোনাম-বাক্স, `B` হলে বিসমিল্লাহ।
   5. Bookmark লাইন হলে highlight ও margin-এ ফিতা।
3. Swipe: `GestureDetector.onFling` → পাশের PageView-কে slide করে এনে বদল।

## Folder Structure

```
quran/
├── docs/                         # এই ছয়টা ফাইল
├── website/                      # alquran.foxses.com — static site (nginx, Coolify); index পাতা tools/build-site.mjs থেকে
├── tools/build-site.mjs          # website home (en/bn) তৈরি, আয়াত assets থেকে
├── tools/fetch-data.mjs          # একবার data নামানোর script (Node 22)
├── tools/fetch-audio.mjs         # (ব্যবহার হয় না, 1.3 থেকে) 1.2-এর তিলাওয়াত তৈরির script
├── tools/surah-names-bn.txt      # ১১৪টা সূরার বাংলা বানান (হাতে লেখা, নাম — আয়াত নয়)
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml   # কোনো permission নেই
│       ├── assets/               # pages.txt · surahs.tsv · pagemeta.tsv · fonts/indopak.ttf
│       ├── java/com/foxses/quran/
│       │   ├── Mushaf.kt         # data model + parse
│       │   ├── Bookmark.kt       # SharedPreferences
│       │   ├── Theme.kt          # রং, মাপ, Urdu digit, typeface
│       │   ├── MainActivity.kt   # সূরা তালিকা
│       │   ├── ReaderActivity.kt # bars, bookmark
│       │   ├── PagerView.kt      # আঙুলের সাথে পাতা ওল্টানো
│       │   ├── Meaning.kt        # Mode (আরবি/বাংলা/English), verses + অনুবাদ load
│       │   ├── Search.kt         # বানান-ক্ষমাশীল সূরা খোঁজা
│       │   ├── Lang.kt           # app-এর ভাষা (বাংলা/English), t(bn, en), num()
│       │   ├── MeaningView.kt    # আয়াত-ভিত্তিক অর্থ view
│       │   ├── Icons.kt          # আঁকা দুটো icon
│       │   └── PageView.kt       # মুসহাফ পৃষ্ঠা আঁকা
│       └── res/                  # icon, strings, theme
├── build.gradle.kts · settings.gradle.kts · gradle.properties
├── docker-build.sh               # Foxses SMS-এর মতো Docker build
├── keystore/                     # signing key — git-এ নয়, backup রাখো
└── dist/                         # তৈরি APK
```

## Technology Stack

| স্তর | পছন্দ | কেন |
|---|---|---|
| Language | Kotlin 1.9.24 | Foxses SMS-এর সাথে এক |
| UI | plain `android.view` / custom `View` | কোনো dependency নেই, পৃষ্ঠা নিজে আঁকতে হয় |
| AndroidX | ব্যবহার নয় (`android.useAndroidX=false`) | Foxses SMS-এর মতো, APK ছোট |
| Storage | SharedPreferences | একটাই bookmark |
| Data | assets-এ TSV text | parse সহজ, zip-এ ভালো compress হয় |
| Build | Gradle 8.7 + AGP 8.5.2, Docker `gradle:8.7-jdk17` | Android Studio লাগে না; SDK volume ভাগ করা |

## Database Design (assets format)

`pages.txt` — প্রতি মুসহাফ-লাইনে এক সারি, tab-separated:

| col | মানে |
|---|---|
| page | 1–548 |
| line | 1–16 |
| type | `W` শব্দ · `S` সূরা শিরোনাম · `B` বিসমিল্লাহ · `H` শিরোনাম+বিসমিল্লাহ এক লাইনে · `E` খালি |
| 4th | `W`: প্রথম শব্দের `সূরা:আয়াত` · `S`: সূরা id · `B`: খালি |
| 5th | `W`: space দিয়ে আলাদা শব্দ (শব্দের ভেতরের space → NBSP) |

`surahs.tsv` — `id · arabic · simple · meaningBn · verses · place · startPage · nameBn · meaningEn`
`pagemeta.tsv` — `page · juz`
`verses.tsv` — `surah:ayah · startPage · startLine · endPage · words` (৬২৩৬ সারি)
`trans_bn.txt` / `trans_en.txt` — প্রতি লাইনে একটা আয়াতের অনুবাদ, verses.tsv-এর ক্রমে (footnote tag বাদ)
`juz.tsv` — `juz · name` (প্রতিটা পারার শুরুর আয়াতের প্রথম শব্দগুলো, text থেকে নেওয়া)

**অলঙ্ঘনীয় নিয়ম:** Quran-এর text হাতে কখনো বদলানো যাবে না। শুধু `fetch-data.mjs` দিয়ে উৎস থেকে নতুন করে বানাও।

## API Architecture

নেই। (build-time উৎস: `api.qurancdn.com/api/qdc`)

## Authentication Flow

নেই।

## Deployment Architecture

```
docker run --rm -v "<repo>:/src:ro" -v "<repo>/keystore:/keys" -v "<repo>/dist:/out" \
  -v foxses-android-sdk:/sdk -v foxses-gradle-cache:/home/gradle/.gradle \
  gradle:8.7-jdk17 bash /src/docker-build.sh
```
→ `dist/foxses-quran-<version>.apk`, phone-এ হাতে install।

## Third-Party Services

| কী | কখন | কোথায় |
|---|---|---|
| Quran.com qdc API (mushaf 7) | শুধু build time | `tools/fetch-data.mjs` |
| Quran.com IndoPak Nastaleeq font | শুধু build time | `assets/fonts/indopak.ttf` |

## Scalability

| চাপ | আজ | পরে |
|---|---|---|
| Parse সময় | ~১.৫ MB একবার parse | ধীর হলে per-page offset index |
| পৃষ্ঠা আঁকা | প্রতিবার `onDraw`-এ মাপা | দরকার হলে line layout cache |
