---
title: Foxses Quran — Rules
product: Foxses Quran
type: Rules
status: Draft v1
created: 2026-12-01
updated: 2026-12-01
---

# Rules

## Framework gotchas (এই project-এ)

| ভুল | সঠিক |
|---|---|
| AndroidX / `RecyclerView` / `ViewPager2` import | নেই — `ListView`/`ScrollView` বা custom View |
| `android:` XML layout ফাইল বানানো | UI Kotlin code-এ তৈরি (Foxses SMS-এর মতো) |
| Arabic text `TextView` দিয়ে justify | `PageView`-এ `Paint` দিয়ে শব্দ মেপে নিজে আঁকা |
| Quran text হাতে ঠিক করা | কখনো নয় — `tools/fetch-data.mjs` আবার চালাও |
| mushaf param ছাড়া Quran.com `/api/v4` | `api/qdc` + `mushaf=7`; v4 mushaf param উপেক্ষা করে |
| Word-এর `page_number` না দেখে লাইন বানানো | page query পাশের পৃষ্ঠার শব্দও দেয় — `w.page_number` দিয়ে filter |
| `INTERNET` permission যোগ | নিষেধ — app offline |
| মুসহাফের শব্দ `canvas.drawText` দিয়ে আঁকা | `drawTextRun(..., isRtl = true)` — নইলে space-এর পরের waqf চিহ্ন উল্টো দিকে যায়; মাপ `getRunAdvance(..., true, ...)` |
| targetSdk ৩৫+ ধরে নেওয়া status/nav bar আলাদা | Android 15+ সবসময় edge-to-edge — `Edge.apply(activity, root)` দিয়ে bar/cutout/keyboard padding (2.0) |
| Back-এ `onBackPressed` | targetSdk ৩৬-এ Android 13+ predictive back — `OnBackInvokedCallback` register/unregister (2.0) |
| Build image `gradle:8.7-jdk17`, AGP 8.5 | `gradle:8.14.3-jdk17`, AGP 8.12, Kotlin 2.0.21, compile/target SDK 36 (2.0) |
| আরবি `TextView`-এ `Gravity.END` | `Gravity.RIGHT` — END মানে লেখার দিকের শেষ, আরবিতে সেটা বাম (1.10) |
| অক্ষর মোটা করতে `FILL_AND_STROKE` / fake bold | নিষেধ — ছোট ফাঁপা চিহ্ন (রুকু-র ع, ভগ্নাংশ) কালো দাগ হয়ে যায় |

## Coding Standards

- প্রতি file একটা দায়িত্ব (`Mushaf` = data, `PageView` = আঁকা, Activity = navigation)।
- রং ও মাপ `Theme.kt`-এ; অন্য কোথাও hex নয়।
- `onDraw`-এ object allocation কম রাখো (Paint/Rect field-এ)।

## Naming Conventions

| জিনিস | নিয়ম | উদাহরণ |
|---|---|---|
| Class | PascalCase | `PageView` |
| Function/var | camelCase | `drawFrame`, `pageNo` |
| Constant | UPPER_SNAKE in `object` | `PAGE_COUNT` |
| Boolean | `is`/`has` | `hasBookmark` |
| Intent extra | `EXTRA_` | `EXTRA_PAGE` |

## Preferred / Avoided Libraries

| কাজ | ব্যবহার | এড়াও — কেন |
|---|---|---|
| সব | Android platform API | যেকোনো library — size ও build জটিলতা, Foxses SMS-এর নীতি |

## Error Handling

- Asset parse ব্যর্থ → তালিকার জায়গায় বার্তা "Quran data পড়া যায়নি", crash নয়।
- Intent-এ ভুল page → 1..548-এ clamp।

## Security Rules

1. কোনো permission নয়।
2. `allowBackup=true` রাখা যায় (bookmark ছাড়া কিছু নেই)।
3. Signing key `keystore/`-এ, git-এ নয়, backup রাখতে হবে।

## Performance Guidelines

- Data একবার load, process-এ singleton।
- `PageView` দুটো (current + পাশের) — প্রতি swipe-এ নতুন View নয়।

## Testing Guidelines

Merge/ship-এর আগে নিজের phone বা emulator-এ:
- [ ] পৃষ্ঠা ১, ২, ২০৯–২১০ (ছবির অংশ), ৫৪৮ খোলে ও ঠিক দেখায়
- [ ] সূরা ৯ (বিসমিল্লাহ নেই) ও একটা মাঝ-পৃষ্ঠায় শুরু হওয়া সূরা
- [ ] Bookmark সেভ → app মেরে আবার খোলা → কার্ড ঠিক
- [ ] Airplane mode-এ সব কাজ করে

## Git Rules

Branch `feat/<slug>` · commit `type: summary` (feat, fix, docs, build) · `keystore/`, `dist/`, `tools/.cache/` ignore।

## AI Development Rules

**সবসময় করবে**
- কাজ শেষে `phases.md` ও `memory.md` update
- আশেপাশের কোডের style অনুসরণ
- নতুন কিছু বানানোর আগে বিদ্যমান code দেখো
- Quran text-এর প্রতিটা পরিবর্তন script দিয়ে, উৎস উল্লেখ করে

**কখনো করবে না**
- কাজ করছে এমন কোড না বলে rewrite
- প্রতিষ্ঠিত architecture বদলানো (আগে জিজ্ঞেস করো)
- না জিজ্ঞেস করে dependency যোগ
- Placeholder দিয়ে "শেষ" বলা
- সম্পর্কহীন file "ঠিক" করা
- Quran-এর কোনো অক্ষর হাতে লেখা বা বদলানো
