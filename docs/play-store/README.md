---
title: Al Quran — Google Play publishing checklist
product: Al Quran (Foxses Quran)
type: Checklist
updated: 2026-12-02
---

# Google Play-এ দেওয়ার checklist

## ⚠️ আগে এটা মেটাতে হবে — content-এর অনুমতি

App-এর কুরআনের লেখা, ১৬ লাইনের বিন্যাস, font আর দুটো অনুবাদ Quran.com (Quran Foundation)-এর API থেকে একবার নামিয়ে app-এর ভেতরে রাখা। Quran Foundation-এর Developer Terms (updated 2026-11-20) বলে:

| বিষয় | Terms যা বলে |
|---|---|
| Offline copy | শুধু তাদের **Content Sync** দিয়ে, প্রতি ৭ দিনে sync; সাধারণ API থেকে বানানো offline copy নিষেধ |
| Build-time bundle | "does not itself authorize distributing a prepackaged database or **build-time bundle**" |
| Font | bundle করা যায় — **Developer Console account** থাকলে ও credit দিলে |
| Attribution | "Quran data provided by Quran Foundation" — app-এ যোগ করা হয়েছে (তালিকার নিচে) |
| অনুবাদ | Saheeh International ও Taisirul Quran-এর অধিকার তাদের প্রকাশকের — আলাদা অনুমতি লাগতে পারে |
| Privacy Policy + Terms of Use | public URL লাগবে |

**বিকল্প** (Shahriar-এর সিদ্ধান্ত):
1. **লিখিত অনুমতি নেওয়া** — developers@quran.com-এ লিখে offline bundle-এর অনুমতি; সাথে Tawheed Publication ও Saheeh International-এর অনুমতি। App যেমন আছে তেমন থাকে।
2. **প্রথমবার চালুতে Content Sync** — app প্রথমবার internet দিয়ে নামাবে, তারপর offline; INTERNET permission লাগবে, ৭ দিনে একবার sync। Developer Console account ও production approval লাগবে। "পুরো offline" আর থাকবে না।
3. **খোলা license-এর উৎসে যাওয়া** — অন্য উৎস খুঁজতে হবে; ১৬ লাইনের IndoPak বিন্যাস পাওয়া কঠিন।

> এটা মেটানোর আগে production-এ publish করলে takedown বা account-এ সমস্যার ঝুঁকি আছে।

**বাছাই (2026-12-02): বিকল্প ১ — Quran Foundation-কে লেখা।** Email-এর খসড়া: [email-quran-foundation.md](email-quran-foundation.md)। উত্তর আসা পর্যন্ত closed test চালানো যায়, production নয়।

## যা তৈরি

| ফাইল | কী |
|---|---|
| `dist/al-quran-2.0.aab` | **Play-তে upload করার bundle** (versionCode 20, targetSdk 36) |
| `dist/al-quran-2.0.apk` | একই build, ফোনে হাতে install করে দেখার জন্য |
| `docs/play-store/icon-512.png` | Store icon 512×512 |
| `docs/play-store/feature-graphic-en.png` / `-bn.png` | Feature graphic 1024×500 |
| `docs/play-store/listing.md` | নাম, ছোট ও পূর্ণ বিবরণ — English ও বাংলা |
| `website/` | **alquran.foxses.com** — home (en/bn), privacy, terms। Privacy URL: `https://alquran.foxses.com/privacy/` — deploy: `website/README.md` |
| `docs/play-store/privacy-policy.html` | Privacy policy-র আগের একক file (website-এর `/privacy/` এখন আসল) |
| `keystore/foxses-quran.jks` + `keystore.properties` | **Upload key** — backup রাখুন (Google Drive/USB)। হারালে Play support দিয়ে reset করাতে হয় |

## Play Console — ধাপে ধাপে

### ১. Account
- [ ] play.google.com/console — Developer account ($25 একবার), পরিচয় যাচাই (NID/passport, ঠিকানা, ফোন)
- [ ] **Personal account (13 Nov 2023-এর পরে খোলা)**: production-এর আগে **closed test, কমপক্ষে ১২ জন tester, টানা ১৪ দিন** বাধ্যতামূলক। Organization account (D-U-N-S লাগে)-এ এই নিয়ম নেই

### ২. App তৈরি
- [ ] Create app → নাম `Al Quran – IndoPak 16 Line` · Default language English (US) · App · Free
- [ ] Declarations: Developer Program Policies ✓, US export laws ✓

### ৩. App content (Policy → App content)
| প্রশ্ন | উত্তর |
|---|---|
| Privacy policy | host করা URL |
| App access | All functionality is available without special access |
| Ads | No, my app does not contain ads |
| Content rating | Category: **Reference, News, or Educational** → সব প্রশ্নে No (violence, sexual, language, drugs, gambling, user interaction, location sharing, purchases) → সাধারণত "Everyone / 3+" |
| Target audience | **13–15, 16–17, 18+** (13-এর নিচে বাছলে Families policy-র বাড়তি শর্ত আসে) |
| News app | No |
| Data safety | **Does your app collect or share user data? → No**। (Data is encrypted in transit — প্রশ্ন আসবে না/প্রযোজ্য নয়; account deletion — প্রযোজ্য নয়) |
| Government app | No |
| Financial features | None |
| Health | No |

### ৪. Store listing
- [ ] `listing.md` থেকে নাম, ছোট ও পূর্ণ বিবরণ (English); Bengali translation যোগ
- [ ] Icon `icon-512.png`, feature graphic
- [ ] **Phone screenshots ২–৮টা** — নিজের ফোনে নিন (status bar পরিষ্কার, ব্যাটারি/নোটিফিকেশন কম):
  1. সূরার তালিকা
  2. মুসহাফ পৃষ্ঠা (যেমন পৃ. ২১০)
  3. বাংলা অর্থ mode
  4. অ+ বড় অক্ষর
  5. ফোন আড়াআড়ি — বড় পৃষ্ঠা
  6. সূরা খোঁজা
- [ ] Category: **Books & Reference** · Contact email (public) · Website (থাকলে)

### ৫. Release
- [ ] Testing → **Closed testing** → track তৈরি → `al-quran-2.0.aab` upload → testers-এর email list → ১৪ দিন
- [ ] **Play App Signing**: Google-কে app signing key রাখতে দিন (default); আমাদের key = upload key
- [ ] ১৪ দিন পরে → Apply for production → Production release
- [ ] Countries: সব (বা বাংলাদেশ, ভারত, পাকিস্তান দিয়ে শুরু)

### জানা কথা
- আগে হাতে install করা APK (`foxses-quran-*.apk`) থাকলে Play-এর version install করার আগে সেটা **uninstall** করতে হবে — Play নিজের signing key দিয়ে sign করে
- পরের update: `app/build.gradle.kts`-এ `versionCode` বাড়িয়ে (21, 22…) আবার build
