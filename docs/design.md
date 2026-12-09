---
title: Foxses Quran — Design
product: Foxses Quran
type: Design
status: Draft v1
source: "Shahriar-এর পাঠানো ছবি — Taj-style IndoPak ১৬-লাইন মুসহাফ, হুদ পৃষ্ঠা ২৩৪"
created: 2026-12-01
updated: 2026-12-01
---

# Design

> Standards পড়া হয়েছে: `10 Standards/frontend/00` (rules & tests), `01` (foundations), `05` (tokens), `14` (brief intake)।
> Brief আলাদা প্রশ্নে নেওয়া হয়নি — ছবিটাই art direction: **"ছাপা মুসহাফটাই, phone-এ।"**

## Brand Identity

| | |
|---|---|
| Personality | শান্ত, পরিচিত, শ্রদ্ধাশীল — app নয়, বই |
| Design principle 1 | পৃষ্ঠা = কাগজের পৃষ্ঠা। কোনো card, shadow, gradient পৃষ্ঠার ওপর নয় |
| Design principle 2 | Chrome (bar, বোতাম) লুকানো থাকে; ট্যাপে আসে |
| Design principle 3 | তালিকা screen-ও একই কাগজ ও ফ্রেমের ভাষায়। 2.3 থেকে ফ্রেম logo-র সবুজ-সোনালি (নিচের লেখায় "নীল" মানে এখন সবুজ রেখা / সোনালি ফিতা) |

## Color Palette (ছবি থেকে মেপে)

```kotlin
// Theme.kt
const val PAPER        = 0xFFFBF7EC.toInt() // ক্রিম কাগজ
const val INK          = 0xFF141414.toInt() // কালি
const val FRAME_LINE   = 0xFF0F5C34.toInt() // logo-র গাঢ় সবুজ: রেখা, বোতাম (2.3; আগে নীল #3E7FA6)
const val FRAME_FILL   = 0xFFEDE0B8.toInt() // হালকা সোনালি ফিতা (আগে হালকা নীল)
const val FRAME_MOTIF  = 0xFFB8963E.toInt() // logo-র সোনালি: ফিতার রম্বস
const val RULE         = 0x55557A8C         // লাইনের মাঝের hairline
const val MARK         = 0xFFB0302A.toInt() // bookmark ফিতা (লাল সুতো)
const val MARK_TINT    = 0x22E0A800         // bookmark লাইনের highlight
const val MUTED        = 0xFF6B6455.toInt() // গৌণ text (বাংলা নাম, আয়াত সংখ্যা)
```

| Role | Token |
|---|---|
| Primary (structure) | `FRAME_LINE` |
| Surface | `PAPER` |
| Accent (একমাত্র) | `MARK` — শুধু bookmark-এ |
| Error | `MARK` + text |

## Themes

v1-এ শুধু কাগজ (light)। Dark পৃষ্ঠা Optional feature (DECISION-PENDING: রাতে পড়ার জন্য sepia-dark চাই কিনা)।

## Typography

| ব্যবহার | Font | Size |
|---|---|---|
| মুসহাফ text | IndoPak Nastaleeq (`assets/fonts/indopak.ttf`), শুধু FILL (stroke দিলে ছোট চিহ্ন কালো দাগ হয়) | `min(lineH×0.62, প্রস্থ ÷ ৬৫-percentile লাইন)` (1.5); লম্বা লাইন `textScaleX` দিয়ে সামান্য সরু |
| Header (পারা/সূরা/পৃষ্ঠা) | একই font | text-এর ৪৫% |
| তালিকায় আরবি নাম | একই font | 24sp |
| তালিকায় বাংলা/সংখ্যা | system sans | 16sp / 13sp |
| অংক | উর্দু/ফার্সি অংক `۰۱۲۳۴۵۶۷۸۹` (ছবির মতো) | — |

## Spacing System

৪dp ভিত্তি: 4 · 8 · 12 · 16 · 24। (1.5) পৃষ্ঠার বাইরের margin 3dp, header প্রস্থের ৬.৫% (সর্বোচ্চ 34dp), ফ্রেমের পুরুত্ব প্রস্থের ২% (সর্বোচ্চ 12dp), লেখার পাশে প্রস্থের ২.৫% (1.6 — ১.৪%-এ লাইনের শেষের আয়াত-গোল ফ্রেমে কেটে যাচ্ছিল)। সব জায়গা অক্ষরকে।

## Border Radius

সব 0। ছাপা বই-এ গোল কোণ নেই। ব্যতিক্রম: আয়াত-চিহ্ন (font-এর নিজস্ব)।

## Shadows

নেই।

## Icons

নিজে আঁকা ২টা: ফেরত তীর ও bookmark ফিতা (Path দিয়ে)। কোনো icon library নয়।

## Components

| Component | বর্ণনা |
|---|---|
| Page frame | বাইরের ২px নীল রেখা → হালকা নীল ফিতা (ছোট রম্বস নকশা) → ভেতরের ১px রেখা |
| Ruled line | প্রতি লাইনের নিচে hairline, ছবির মতো |
| Surah header | ফ্রেমের মতো দুই-রেখার আয়তক্ষেত্র, ভেতরে "سُورَةُ <নাম>" |
| Resume card | তালিকার উপরে, কাগজের ওপর নীল-রেখার বাক্স + লাল ফিতা |
| Surah row | ডানে আরবি নাম, বামে নম্বর + বাংলা নাম + আয়াত; নিচে hairline (ruled-line ভাষা) |
| Bars (reader) | উপরে-নিচে কাগজ-রঙা bar, hairline সীমা; ট্যাপে দেখা যায় |
| Search | নিচে ডানে ৫৬dp গোল বোতাম (FRAME_LINE ভরাট, কাগজ-রঙা আঁকা লেন্স); চাপলে নিচে কাগজ-রঙা bar, উপরে নীল রেখা, বাঁয়ে লেন্স, ডানে ✕ |
| App icon / logo (2.2) | Shahriar-এর logo (docs/play-store/logo-source.png): সবুজ অলংকৃত বৃত্ত, রেহালের উপর খোলা কুরআন, القرآن الكريم, THE HOLY QURAN। Launcher-এ adaptive icon-এর background bitmap, safe circle-এর ভেতরে ছোট করে; ভাষা বাছাই screen-এ logo_art.png |
| Language chooser | প্রথমবার: মাঝখানে মুসহাফ-পৃষ্ঠা emblem, القرآن الكريم, "ভাষা বেছে নিন · Choose your language", দুটো পূর্ণ-প্রস্থ নীল-রেখার বোতাম (বাংলা / English) |
| Language switch | শিরোনাম القرآن الكريم-এর একই লাইনে শুরুতে: নীল globe icon + অন্য ভাষার নাম, border নেই (1.9) |
| Tabs (2.4) | তালিকার নিচে দুই tab, শুধু লেখা: সূরা · খতম; বাছাই করাটা সবুজ bold, উপরে ছোট সবুজ রেখা; উপরে hairline। back দিলে খতম থেকে সূরায় |
| Khatam page (2.4) | আলাদা পাতা। না চললে: শিরোনাম, তিন ধাপের ব্যাখ্যা (রম্বসে নম্বর), সবুজ "খতম শুরু করুন" বোতাম। চললে: বড় সবুজ %, ১২dp ফিতা (সোনালি, পড়া অংশ সবুজ, ডান থেকে), পৃষ্ঠা·লাইন, "যেখানে থেমেছেন, সেখান থেকে পড়ুন" বোতাম, সংখ্যার সারি (পারা, সূরা শেষ, বাকি পৃষ্ঠা, শুরু·দিন, সম্পূর্ণ খতম), "খতম বন্ধ করুন", তারপর ১১৪ সূরা খতমের অগ্রগতিসহ। সূরা tab-এ কোনো খতম-চিহ্ন নেই |
| Khatam reading (2.5) | খতম পাতা থেকে খোলা reader: উপরের বোতাম "খতম: এ পৃষ্ঠা পর্যন্ত", নিচে "খতম ৩২% · …", পাতায় খতমের চিহ্ন; লাইনে চেপে ধরলে সরাসরি খতম। সূরা tab থেকে খোলা reader-এ খতমের কিছু দেখায় না |
| Pronunciation (1.1) | শুধু অর্থের পাতায়: আরবির নিচে সবুজ লেখা, তারপর অর্থ; নিচের bar-এ switch; পাতার শেষে উৎস, চিহ্নের মানে ও ওস্তাদের কাছে শেখার পরামর্শ। মুসহাফ পাতায় নয় |
| Touch feedback (2.4) | সবখানে সবুজ ripple (#260F5C34); system-এর হলুদ selector বাদ। চিহ্নিত লাইন/আয়াত হালকা সবুজ |
| Surah row (1.9) | বাঁয়ে ৪৪dp রম্বস (ফ্রেমের নকশা: হালকা নীল ফিতা, কাগজ-রঙা মাঝ, দুই সরু রেখা) ভেতরে নম্বর; মাঝে নাম 16sp bold + অর্থ · আয়াত 13sp; ডানে আরবি নাম 23sp, নিচে পৃষ্ঠা · মক্কী/মাদানী 12sp; প্রতিটা লাইন এক লাইনে (ellipsize) |
| Large Arabic (flow) | কাগজের উপর ডানে-সাজানো justified অনুচ্ছেদ, line spacing ১.৩, আয়াত-গোল লাইনের ভেতরে, bookmark আয়াতে হলুদ আভা |
| Mode strip | নিচের bar-এ তিন ভাগের ফিতা, নীল রেখা; বাছাই করা অংশ নীল ভরাট, কাগজ-রঙা লেখা |
| Ayah block (অর্থ mode) | উপরে ছোট নীল `২:৩৯`, ডানে-সাজানো আরবি 27sp, নিচে অর্থ 16sp (English serif), নিচে hairline; bookmark হলে হালকা হলুদ + বামে লাল ফিতা |

## Responsive

পৃষ্ঠার aspect ছবির মতো ধরে রাখা হয় না — screen পুরোটা নেয়, লাইনের উচ্চতা = ভেতরের উচ্চতা / ১৬। Reader ফোনের সাথে ঘোরে (1.5): landscape-এ পৃষ্ঠা = প্রস্থ × ১.৫৫, উপর-নিচে scroll। তালিকা portrait-এ বাঁধা।

অর্থ mode-এর অক্ষর (TextSize): আরবি 24/28/33/39/46sp, অনুবাদ 15/17/19/21/24sp, default ধাপ ২।

## Animations

| | |
|---|---|
| Page turn | 220ms, decelerate, শুধু translationX — বই-এর পাতার মতো slide |
| Bars | 150ms fade |
| Reduced motion | system animator scale 0 হলে সরাসরি বদল |

## Accessibility

কালি/কাগজ contrast ~১৭:১। Touch target ≥ 48dp। তালিকার row-এ `contentDescription`।

## যা কখনো করা যাবে না

1. পৃষ্ঠার ওপর gradient, glow, shadow, card।
2. Quran text-এর অক্ষর বা লাইন-বিভাজন বদলানো।
3. দ্বিতীয় accent রং।
4. বিজ্ঞাপন বা "rate us" popup।
5. পৃষ্ঠায় অপ্রয়োজনীয় animation (শব্দ fade-in ইত্যাদি)।
