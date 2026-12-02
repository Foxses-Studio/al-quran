---
title: Foxses Quran — Phases
product: Foxses Quran
type: Roadmap
status: Draft v1
created: 2026-12-01
updated: 2026-12-01
---

# Phases

| Phase | Status |
|---|---|
| 0 Foundation | ✅ শেষ |
| 1 MVP (তালিকা · reader · bookmark) | 🟡 APK তৈরি, phone-এ পরীক্ষা বাকি |
| 2 Polish | ⬜ বাকি |
| 3 Testing & release | ⬜ বাকি |

## Phase 0 — Foundation

- [x] `/docs` ছয়টা ফাইল
- [x] সিদ্ধান্ত: Native Kotlin, Foxses SMS-এর build setup
- [x] সিদ্ধান্ত: Quran.com mushaf 7 (IndoPak ১৬-লাইন) data ও font
- [x] `tools/fetch-data.mjs` → assets তৈরি
- [x] Gradle project + `docker-build.sh`

## Phase 1 — MVP

- [x] `Mushaf.kt` parse
- [x] `PageView` — ফ্রেম, header, ruled line, justify, সূরা শিরোনাম, বিসমিল্লাহ
- [x] `ReaderActivity` — swipe page turn, bar
- [x] `MainActivity` — সূরা তালিকা
- [x] Bookmark — long-press ও বোতাম, resume কার্ড
- [x] প্রথম APK `dist/`

- [ ] আসল phone-এ চালিয়ে দেখা (এই PC-তে emulator/phone নেই; layout browser canvas-port দিয়ে যাচাই)

**— MVP এখানে শেষ —**

## Phase 1.1 — অর্থ ও ছাপার ঠিক (2026-12-01)

- [x] কালো দাগ ঠিক: text-এ stroke বাদ (FILL only)
- [x] Waqf চিহ্ন উল্টো দিকে যাওয়া ঠিক: drawTextRun RTL
- [x] Mode: শুধু আরবি · বাংলা অর্থ · English
- [x] verses.tsv + trans_bn.txt + trans_en.txt
- [x] `dist/foxses-quran-1.1.apk`
- [ ] phone-এ 1.1 পরীক্ষা

## Phase 1.2 — খোঁজা, তিলাওয়াত, icon (2026-12-01)

- [x] সূরা খোঁজা + বাংলা নামের বানান (tools/surah-names-bn.txt)
- [x] App icon: Shahriar-এর artwork
- [x] তিলাওয়াত (1.2) — বানানো হয়েছিল, 1.3-এ বাদ

## Phase 1.3 — হালকা app (2026-12-01)

- [x] তিলাওয়াত, audio asset ও Recitation code বাদ
- [x] চাপ = মেনু দেখানো/লুকানো (আগের মতো)
- [x] `dist/foxses-quran-1.3.apk` (2.5 MB)
- [x] 1.4: খোঁজা নিচের বোতামে, সহজ মুসহাফ-পৃষ্ঠা icon (`dist/foxses-quran-1.4.apk`, 2.2 MB)
- [x] 1.5: বড় অক্ষর (margin, P65, landscape scroll, অ−/অ+) — `dist/foxses-quran-1.5.apk`
- [x] phone-এ 1.5 দেখা (Shahriar-এর screenshot): তিনটা সমস্যা → 1.6-এ ঠিক
- [x] 1.6: সূরার শেষ লাইন পৃষ্ঠা পেরিয়ে, আয়াত-গোলের জায়গা, পৃষ্ঠা ১–২ — `dist/foxses-quran-1.6.apk`
- [x] 1.7: ছাপার মতো ঘন পৃষ্ঠা, বড়-অক্ষর view, পৃষ্ঠা ১–২ মাঝখানে
- [x] 1.8: প্রথমবার ভাষা বাছাই (বাংলা/English), পুরো UI দুই ভাষায় — `dist/foxses-quran-1.8.apk`
- [x] phone-এ 1.8 দেখা (Shahriar-এর screenshot: তালিকা)
- [x] 1.9: ভাষা অনুযায়ী দুটো mode, নতুন তালিকা design, ভাষা-বদল শিরোনামে — `dist/foxses-quran-1.9.apk`
- [x] phone-এ 1.9 দেখা: শিরোনাম বামে সরে ছিল
- [x] 1.10: আরবি লেখা ডানে — `dist/foxses-quran-1.10.apk`
- [ ] phone-এ 1.10 পরীক্ষা

## Phase 3 — Google Play (2.0)

- [x] targetSdk/compileSdk 36, AGP 8.12, Gradle 8.14.3
- [x] Edge-to-edge (Edge.kt), predictive back (search)
- [x] নাম Al Quran / আল কুরআন, তালিকার নিচে উৎস ও credit
- [x] `dist/al-quran-2.0.aab` + apk, upload key দিয়ে sign
- [x] Store icon, feature graphic (en/bn), listing (en/bn), privacy policy, checklist — `docs/play-store/`
- [ ] ⚠️ Quran Foundation / অনুবাদের অনুমতি
- [x] Website alquran.foxses.com বানানো (home en/bn, privacy, terms, Dockerfile) — deploy বাকি
- [ ] Website Coolify-তে deploy + DNS A record `alquran`
- [ ] Screenshots, Play Console, closed test ১২×১৪ দিন, production

## Phase 2 — Polish

- [ ] পৃষ্ঠা ১–২-এর অলংকৃত layout
- [x] Landscape (1.5)
- [ ] পৃষ্ঠা নম্বরে লাফ (optional)

## Phase 3 — Testing & release

- [ ] `rules.md`-এর test তালিকা phone-এ
- [ ] Airplane mode-এ যাচাই
- [ ] Signed APK, keystore backup

## জানা ঝুঁকি

| ঝুঁকি | প্রভাব | কী করব |
|---|---|---|
| ব্যবহারকারীর ছাপা কপির পৃষ্ঠা-নম্বর mushaf 7-এর সাথে মেলে না (ছবির পৃ. ২৩৪ = mushaf 7-এর পৃ. ২০৯ লাইন ১৪ থেকে) | 🟡 | লাইন-বিভাজন একই; পৃষ্ঠা নম্বর ভিন্ন — ব্যবহারকারীকে জানানো |
| Font licence | 🟡 | Quran.com open font; নিজের ব্যবহারের জন্য ঠিক, Play Store-এ দিলে যাচাই |
| Android-এ font shaping browser থেকে সামান্য আলাদা হতে পারে | 🟡 | phone-এ দেখে `INK_WEIGHT`/size ঠিক করা |
