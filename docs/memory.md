---
title: Foxses Quran — Memory
product: Foxses Quran
type: Memory
status: Draft v1
created: 2026-12-01
updated: 2026-12-01
---

# Memory

## Project Status

| | |
|---|---|
| Phase | 1.1 — অর্থ mode ও কালো দাগ ঠিক; phone-এ পরীক্ষা বাকি |
| Repo | `D:\Foxses Studio\quran` · github.com/Foxses-Studio/al-quran (private রাখতে হবে, branch main) |
| Stack | Kotlin, plain Views, Gradle 8.7 Docker build |
| পরবর্তী milestone | phone-এ পরীক্ষা |

## যেসব উৎস দেখতে হবে

| উৎস | কী আছে | সংঘাতে |
|---|---|---|
| Shahriar-এর chat brief | দুটো feature + offline | জেতে |
| ছবি (হুদ পৃ. ২৩৪) | চেহারার মাপকাঠি | design-এ জেতে |
| `foxses-admin-panel/sms-forwarder` | build setup-এর নমুনা | build-এ অনুসরণ |
| `/docs` | এই project-এর নিয়ম | — |

## Completed Tasks

- 2026-12-01 — docs লেখা; mushaf 7 যাচাই (১৬ লাইন, ৫৪৮ পৃষ্ঠা; ছবির line-break মেলে)।
- 2026-12-01 — data script, Kotlin app, `dist/foxses-quran-1.0.apk`। PageView-এর হিসাব browser canvas-port-এ পৃ. ১, ২, ২১০, ৫৪৭, ৫৪৮ দেখে মেলানো।

## Current Task

Shahriar-এর phone-এ APK পরীক্ষা।

## Pending Tasks

phone-এ পরীক্ষা · দরকার হলে text size/ink ঠিক করা · keystore backup · git init।

## Open Decisions

| ⚠️ Quran Foundation terms: build-time bundle নিষেধ; অনুবাদের অধিকার প্রকাশকের | Quran Foundation-এর উত্তর (2026-12-02): **build-time bundle নয়** (font ছাড়া); **Content Sync দিয়ে হ্যাঁ** — mushafs:7, quran_core:1, দুটো অনুবাদ সেখানে আছে; প্রথম চালুতে নামানো, online থাকলে ৭ দিনে sync, বেশিদিন offline হলে শেষ copy রাখা যায়; credential গোপন, তাই ছোট backend লাগবে। Font bundle করা যায় — Developer Console account + credit "Quran fonts provided by Quran Foundation"। api.qurancdn.com 1 Dec 2026 থেকে deprecated → apis.quran.foundation/content/api/v4 | বিকল্প: Content Sync + নিজের backend (সুপারিশ) · খোলা license-এর উৎস (IndoPak ১৬ লাইন হারাবে) — Shahriar-এর সিদ্ধান্ত বাকি |

| প্রশ্ন | বিকল্প | সুপারিশ |
|---|---|---|
| Dark/রাতের পৃষ্ঠা | চাই / চাই না | v2-এ |
| একাধিক bookmark | এক / অনেক | এক (brief অনুযায়ী) |

## Important Decisions

| # | সিদ্ধান্ত | কেন | কে |
|---|---|---|---|
| A1 | Native Kotlin, Foxses SMS-এর মতো | Shahriar বললেন "SMS app-এর মতো" | Shahriar |
| A2 | Data online থেকে একবার নামানো, app offline | Shahriar অনুমতি দিলেন | Shahriar |
| A3 | Quran.com mushaf 7 (IndoPak ১৬-লাইন) | ছবির লাইন-বিভাজন মেলে; অন্য mushaf ১৫-লাইন | Claude |
| A4 | একটাই bookmark (পৃষ্ঠা+লাইন), long-press-এ | "কতটুকু পড়েছে mark" — লাইন পর্যন্ত | Claude |
| A5 | Swipe দিক বই-এর মতো (বাম→ডান = পরের পৃষ্ঠা) | আরবি বই ডান দিকে খোলে | Claude |
| A6 | নতুন signing key `keystore/foxses-quran.jks` | SMS app-এর key আলাদা রাখা | Claude |
| A7 | Text size = ৭৫-percentile লাইন প্রস্থে, বাকি লাইন সামান্য সরু; কালি stroke ×0.03 | ছবির মতো বড়, ঘন, মোটা অক্ষর; ৯৫-percentile-এ অক্ষর ছোট ও হালকা লাগছিল | Claude |
| A8 | পারার নাম ও বিসমিল্লাহ data থেকে নেওয়া, হাতে লেখা নয় | হরকতে ভুলের ঝুঁকি নেই | Claude |
| A9 | Header: ডানে সূরা, মাঝে পৃষ্ঠা, বামে পারা | ছবিতে সূরার নাম ডান কোণে | Claude |
| A10 | A7-এর কালি-stroke বাতিল, শুধু FILL | phone-এ রুকু-চিহ্ন ও ছোট ফাঁপা চিহ্ন কালো দাগ হচ্ছিল (Shahriar-এর screenshot, পৃ. ৬–৭) | Claude |
| A11 | তিনটা পড়ার mode; অর্থ mode = পৃষ্ঠার আয়াত-তালিকা, মুসহাফ পৃষ্ঠার ভেতরে অনুবাদ নয় | ১৬ লাইনের পৃষ্ঠায় অনুবাদ ধরে না | Shahriar (feature), Claude (layout) |
| A13 | তিলাওয়াত: Alafasy, Opus 24 kbps, APK-এর ভেতরে (APK ৪০৩ MB) | Shahriar বেছেছেন (প্রশ্নের উত্তরে) | Shahriar |
| A14 | ~~চাপ = তিলাওয়াত~~ → 1.3-এ আবার চাপ = মেনু | তিলাওয়াত বাদ | — |
| A16 | তিলাওয়াত বাদ, app হালকা (2.5 MB); খোঁজা, অর্থ, bookmark থাকে | Shahriar: "audio lagbe na", app light | Shahriar |
| A15 | ~~App icon = artwork~~ → 1.4-এ আবার সহজ মুসহাফ-পৃষ্ঠা icon (নতুন করে আঁকা) | Shahriar: আগেরটাই, সহজের মধ্যে ভালো design | Shahriar |
| A17 | খোঁজা = নিচে ডানে বোতাম → নিচে bar | Shahriar চেয়েছেন | Shahriar |
| A19 | মুসহাফ পৃষ্ঠা ছাপার মতো ঘন: ফাঁক ০.১৪em, CONDENSE ০.৯, P50 | Shahriar: "text size same, shudhu faka" + ছাপার ছবি; লাইন-প্রস্থ মেপে দেখা গেল P10–P90 মাত্র ±১০%, তাই percentile বদলে লাভ নেই — ফাঁক আর অক্ষরের প্রস্থেই জায়গা | Shahriar (চাহিদা), Claude (উপায়) |
| A20 | "শুধু আরবি"-তে অ+ = বড় অক্ষরে বয়ে যাওয়া লেখা (মুসহাফের লাইন ভেঙে) | ১৬ লাইনের পৃষ্ঠায় প্রস্থই সীমা | Claude |
| A21 | প্রথমবার ভাষা বাছাই (বাংলা/English), সব UI দুই ভাষায় | Shahriar: global মানুষ ব্যবহার করুক | Shahriar |
| A22 | ভাষা অনুযায়ী দুটো mode (আরবি + ঐ ভাষার অর্থ); তালিকার row নতুন করে (রম্বস নম্বর, এক-লাইনের তথ্য); ভাষা-বদল শিরোনামের লাইনে | Shahriar-এর screenshot ও কথা | Shahriar |
| A23 | Play Store: নাম Al Quran, targetSdk 36, AAB, versionCode 20 / 2.0 | Shahriar: Play-তে দেবেন; Google: নতুন app API 36 (৩১ আগস্ট ২০২৬ থেকে) | Shahriar / Google |
| A25 | Website v2: hero = খোলা মুসহাফ (পৃ. ২০৯ ডানে, ২১০ বামে, মাঝে ভাঁজ); "শীঘ্রই" box-এর বদলে শান্ত লেখা (চাপা যায় না এমন button নয়); নতুন section — app-এর আসল সূরা তালিকা (data থেকে) | Shahriar: "design aro better" | Shahriar / Claude |
| A24 | Website alquran.foxses.com: static HTML/CSS, nginx Docker, Coolify; app-এর brand (কাগজ, ফ্রেম, রম্বস band, ফিতা); "Coming soon" যতদিন Play-তে নেই | Shahriar: পুরো website, domain দেবেন | Shahriar |
| A26 | App-এর তালিকার নিচের উৎস/credit লেখা সরানো; প্রথমবারের ভাষা বাছাই screen-এ website-এর link (browser-এ খোলে, internet permission লাগে না); সব credit website-এর /credits/ পাতায় | Shahriar (2026-12-09): "আমি তাদের সাথে কথা বলছি" | Shahriar |
| A33 | 1.1: অর্থের পাতায় আয়াতের উচ্চারণ ইংরেজি অক্ষরে (switch, শুরুতে বন্ধ)। উৎস Tanzil en.transliteration + QF 57-এর হামযা (tools/fetch-translit.mjs)। QF word-by-word নয়: তাশদীদ বাদ পড়ে। বাংলা উচ্চারণ: quran.gov.bd (মন্ত্রণালয়ের copyright, ছবি) — অনুমতি চাইতে docs/ministry-email.md; program দিয়ে বানানো বাংলা উচ্চারণ নয় | Shahriar | Shahriar |
| A32 | 1.0.2: প্রথম চালুতে crash (Android 15, TECNO KN3) — ভাষা-পাতায় setContentView-এর আগে Edge.apply → insetsController NPE। ঠিক: আগে setContentView, আর Edge আগে decorView তৈরি করে। 1.0.1 থেকে crash screen: শেষ crash পরের বার দেখায়, Copy করা যায় | Shahriar | Shahriar |
| A31 | 2.5: খতমে প্রশ্ন নেই — খতম পাতা থেকে খোলা reader-এ চিহ্ন = খতমের চিহ্ন (লাল ফিতাও খতমের জায়গায়); সূরা tab থেকে খোলা reader-এ চিহ্ন = সাধারণ চিহ্ন | Shahriar | Shahriar |
| A30 | 2.4: খতম আলাদা পাতায় (নিচে সূরা/খতম tab), সূরা তালিকা পরিষ্কার; হলুদ চাপ-রং বাদ, সবুজ ripple; scanner-এ পুরনো icon = ফোনের scanner-এর cache (APK-তে শুধু নতুন logo) | Shahriar | Shahriar |
| A29 | খতম (2.3) নিজে চালু করতে হয়: "খতম শুরু করুন" → খতমের আলাদা চিহ্ন (পৃষ্ঠা+লাইন); % = ঐ লাইন পর্যন্ত মোট লেখা-লাইনের অংশ; খতম চলাকালে চিহ্ন দিলে বাছাই: খতম নাকি শুধু চিহ্ন; খতম ছাড়া কিছু গোনা হয় না (১০ সেকেন্ডে নিজে-গোনা বাতিল, Shahriar-এর কথায়) | Shahriar | Shahriar |
| A28 | Website feedback form → Discord webhook via nginx njs relay; webhook only in Coolify env DISCORD_WEBHOOK (2026-12-09) | Shahriar | Claude |
| A27 | Logo = Shahriar-এর দেওয়া ছবি (2026-12-09); Claude-এর আঁকা পৃষ্ঠা/রেহাল vector logo বাদ | Shahriar | Shahriar |
| A18 | বড় অক্ষর: পাতলা margin + ৬৫-percentile; landscape = পৃষ্ঠা প্রস্থ×১.৫৫ ও scroll; অর্থ mode-এ অ−/অ+ | মুসহাফের ১৬ লাইন ভাঙা যায় না, তাই প্রস্থই সীমা | Shahriar (চাহিদা), Claude (উপায়) |
| A12 | অনুবাদ: বাংলা তাইসীরুল কুরআন, English Saheeh International | প্রচলিত; Shahriar চাইলে বদলানো যায় (fetch-data.mjs-এর TRANSLATIONS) | Claude |

## Known Issues

- ছাপা কপির পৃষ্ঠা নম্বর mushaf 7-এর থেকে আলাদা (ঐ edition-এ data নেই)।
- পৃ. ১-এ ১:১-এর আয়াত-চিহ্ন font-এ নম্বর ছাড়া গোল দেখায় (font-এর নিজের glyph)।
- আসল Android-এ এখনো চালানো হয়নি।
- `D:\Foxses%20Studio` — fetch script-এর প্রথম run-এর ভুল-path cache folder; safety check মুছতে দেয়নি, হাতে মুছতে হবে।
- 2026-12-01 — Shahriar-এর অনুমতিতে `tools/.cache/audio-mp3` (১.৬ GB) ও `dist/foxses-quran-1.2.apk` মোছা হয়েছে। তিলাওয়াত আবার চাইলে `tools/fetch-audio.mjs` চালাতে হবে (আবার ~১.৭ GB নামবে)।

## Change Log

- 2026-12-01 — project শুরু।
- 2026-12-01 — 1.0 phone-এ: কালো দাগ ও উল্টো waqf চিহ্ন → 1.1-এ ঠিক; অর্থ mode যোগ।
- 2026-12-01 — 1.2: সূরা খোঁজা, তিলাওয়াত, নতুন icon।
- 2026-12-01 — 1.3: তিলাওয়াত বাদ, app 2.5 MB।
- 2026-12-01 — 1.4: খোঁজা নিচের বোতামে, সহজ icon ফিরে এল (2.2 MB)।
- 2026-12-02 — 1.5: বড় অক্ষর — পাতলা margin, landscape পড়া, অর্থ mode-এ অ−/অ+।
- 2026-12-02 — 1.7: ছাপার মতো ঘন পৃষ্ঠা (অক্ষর ~২৫% বড়), "শুধু আরবি"-তে বড়-অক্ষরের বয়ে যাওয়া view, পৃষ্ঠা ১–২ মাঝখানে। (1.7 APK আলাদা দেওয়া হয়নি।)
- 2026-12-02 — 1.8: প্রথমবার ভাষা বাছাই, পুরো UI বাংলা/English।
- 2026-12-02 — 1.9: ভাষা অনুযায়ী mode, নতুন তালিকার design, ভাষা-বদল শিরোনামের লাইনে।
- 2026-12-02 — 2.0 (Play-ready): targetSdk 36, AGP 8.12, edge-to-edge, predictive back, নাম Al Quran, credits, AAB, store icon/feature graphic/listing/privacy policy।
- 2026-12-02 — 1.10: আরবি লেখা ডানে (Gravity.RIGHT) — শিরোনাম القرآن الكريم ও অর্থ mode-এর আয়াত বামে সরে যাচ্ছিল।
- 2026-12-02 — 1.6: phone screenshot থেকে — পৃষ্ঠার শেষে সূরা শেষ হলে লাইন মাঝখানে; লাইনের শেষের আয়াত-গোলের জায়গা; পৃষ্ঠা ১–২ বড় block।

## Notes for future sessions

- qdc API: page query পাশের পৃষ্ঠার শব্দও দেয়, `page_number` দিয়ে filter।
- আয়াত-শেষ শব্দ = `U+06DF` + PUA `U+F4FF+আয়াত নম্বর` — font নিজে গোল চিহ্নে নম্বর আঁকে।
- Node script-এ path: `fileURLToPath` (folder-এর নামে space আছে)।
- mushaf 7-এ সূরার আগে কখনো ২টা খালি লাইন (S+B), কখনো ১টা (H)।
- Android-এ text stroke দিলে ছোট ফাঁপা চিহ্ন বুজে যায়; browser-এ বড় size-এ ধরা পড়ে না — phone-সমান size-এ পরীক্ষা করো।
- Quran.com word segments-এ গোলমাল আছে: একই শব্দ কয়েকবার (ক্বারীর পুনরাবৃত্তি) আর মাঝে মাঝে ভুল-জায়গার segment। fetch-audio লাইনগুলো পড়ার ক্রমে কাটে (আগের লাইনের শেষ = cursor)। বিসমিল্লাহ লাইন = ১:১-এর clip (সূরার file-এ আলাদা বিসমিল্লাহ নেই)।
- quranicaudio CDN প্রতি connection-এ ~৩০–১০০ KB/s দেয়; fetch-audio ১৬টা একসাথে নামায়। mp3 cache `tools/.cache/audio-mp3` (~১.৭ GB)।
- docker-build.sh এখন শুধু app/ ও gradle ফাইল copy করে (cache নয়)।
- Build: `docker run … gradle:8.7-jdk17 bash /src/docker-build.sh` (Git Bash-এ `MSYS_NO_PATHCONV=1`)।
