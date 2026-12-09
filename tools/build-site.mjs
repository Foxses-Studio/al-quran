// Builds the website's home pages (English and Bangla) from one template.
// Everything Quranic on the site — ayahs, surah names, page numbers — is taken from
// the app's assets, never typed by hand.
//
//   node tools/build-site.mjs
//
// Writes website/index.html and website/bn/index.html. Privacy and terms pages are static.
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const ASSETS = path.join(ROOT, "app/src/main/assets");
const SITE = path.join(ROOT, "website");

// When the app is live on Google Play, set this to true: the note becomes the Play button.
const LIVE_ON_PLAY = false;
const PLAY_URL = "https://play.google.com/store/apps/details?id=com.foxses.quran";
const CONTACT = "support@foxses.com";

const verses = fs.readFileSync(path.join(ASSETS, "verses.tsv"), "utf8").split("\n");
const en = fs.readFileSync(path.join(ASSETS, "trans_en.txt"), "utf8").split("\n");
const bn = fs.readFileSync(path.join(ASSETS, "trans_bn.txt"), "utf8").split("\n");
function ayah(key) {
  const i = verses.findIndex((l) => l.startsWith(key + "\t"));
  if (i < 0) throw new Error("no ayah " + key);
  return { arabic: verses[i].split("\t")[4].replace(/ /g, "&nbsp;"), en: en[i], bn: bn[i] };
}
const flow = ayah("11:101");
const meaning = ayah("11:102");

// surahs.tsv: id, arabic, latin, meaningBn, verses, place, startPage, nameBn, meaningEn
const surahs = fs.readFileSync(path.join(ASSETS, "surahs.tsv"), "utf8").trim().split("\n").map((l) => {
  const c = l.split("\t");
  return { id: +c[0], arabic: c[1], latin: c[2], meaningBn: c[3], verses: +c[4], makki: c[5] === "makkah", page: +c[6], nameBn: c[7], meaningEn: c[8] };
});
const surah = (id) => surahs[id - 1];

const BN_DIGITS = "০১২৩৪৫৬৭৮৯";
const bnNum = (n) => String(n).replace(/\d/g, (d) => BN_DIGITS[d]);
const esc = (s) => s.replace(/&(?!nbsp;)/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");

// The app logo, small, beside the name.
const MARK = (root) => `<img src="${root}assets/img/logo-128.png" width="44" height="44" alt="">`;
const PLAY = `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 3.5v17l14-8.5z" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"/></svg>`;
const LOZENGE = `<svg viewBox="0 0 44 44" aria-hidden="true"><path d="M22 1L43 22L22 43L1 22Z" fill="#EDE0B8" stroke="#0F5C34" stroke-width="1.2"/><path d="M22 5.6L38.4 22L22 38.4L5.6 22Z" fill="#FBF7EC" stroke="#0F5C34" stroke-width=".6"/></svg>`;
const RIBBON = `<svg viewBox="0 0 12 22" aria-hidden="true"><path d="M0 0h12v22l-6-5-6 5z" fill="#B0302A"/></svg>`;

const T = {
  en: {
    lang: "en", root: "", other: "bn/", otherLabel: "বাংলা", privacy: "privacy/", terms: "terms/", credits: "credits/", navCredits: "Credits", feedback: "feedback/", navFeedback: "Feedback", allCredits: "All credits",
    num: (n) => String(n),
    name: (s) => s.latin, meaningOf: (s) => s.meaningEn,
    title: "Al Quran — the IndoPak 16-line mushaf on your phone",
    desc: "Read the Quran exactly as printed in the IndoPak 16-line mushaf. All 548 pages, offline, free, no ads, no tracking. Bangla and English meaning.",
    navPrivacy: "Privacy", navTerms: "Terms",
    h1: "The mushaf you grew up with, on your phone.",
    lead: "All 548 pages of the IndoPak 16-line mushaf, line for line — the script, the ruled lines and the page breaks you know from print.",
    status: LIVE_ON_PLAY ? "Get it on Google Play" : "Coming soon to Google Play",
    aside: "Free · works offline · no ads · Android 8 and newer",
    spreadAlt: "Pages 209 and 210 of the app side by side, like an open mushaf: Surah Hud in the IndoPak script, sixteen ruled lines on each page inside a blue frame.",
    waysKicker: "Three ways to read",
    waysTitle: "The same page, as you need it.",
    waysIntro: "Keep the printed layout, read it in large letters, or read it with the meaning. Swipe sideways to turn the page in every view.",
    w1: ["The page", "Exactly as printed. Hold the phone sideways and the letters double."],
    w2: ["Large letters", "Press A+ and the page’s text flows in large, comfortable letters."],
    w3: ["With the meaning", "Each ayah with its meaning in English or Bangla, in five text sizes."],
    trText: meaning.en, refText: "Hud 11:102",
    findKicker: "Find and return",
    findTitle: "Any surah in a moment. Your place, kept.",
    findSearch: ["Search the way you spell it.", "Type a name, its meaning or its number. “kahaf” finds Al-Kahf, “cow” finds Al-Baqarah."],
    findMark: ["Mark where you stopped.", "Press and hold a line and a red ribbon marks it. Next time, one tap on the home screen takes you back."],
    resume: "Continue reading", pageWord: "Page", lineWord: "line", ayahsWord: "ayahs", pWord: "p.",
    makki: "Makki", madani: "Madani",
    factsKicker: "Quietly made",
    factsTitle: "Nothing in the way of reading.",
    facts: [
      ["Works offline.", "The app has no internet permission at all — it cannot go online."],
      ["No ads, no accounts, no tracking.", "Nothing is collected. Your bookmark stays on your phone."],
      ["Bangla or English.", "Choose the app’s language the first time you open it."],
    ],
    sourcesTitle: "Sources",
    sources: [
      "Quran text, IndoPak 16-line layout and font: Quran.com. Quran data provided by <a href=\"https://quran.foundation/\">Quran Foundation</a>.",
      "Translations: Saheeh International (English); Taisirul Quran, Tawheed Publication (Bangla).",
    ],
    footer: "Al Quran is made by Foxses Studio.",
    contact: "Contact",
  },
  bn: {
    lang: "bn", root: "../", other: "../", otherLabel: "English", privacy: "../privacy/", terms: "../terms/", credits: "../credits/#bn", navCredits: "কৃতজ্ঞতা", feedback: "feedback/", navFeedback: "মতামত", allCredits: "সব উৎস ও কৃতজ্ঞতা",
    num: bnNum,
    name: (s) => s.nameBn, meaningOf: (s) => s.meaningBn,
    title: "আল কুরআন — ইন্দো-পাক ১৬ লাইনের মুসহাফ, আপনার ফোনে",
    desc: "ছাপা ইন্দো-পাক ১৬ লাইনের মুসহাফের মতো করে কুরআন পড়ুন। ৫৪৮ পৃষ্ঠা, ইন্টারনেট ছাড়াই, বিনামূল্যে, বিজ্ঞাপন নেই। বাংলা ও ইংরেজি অর্থ।",
    navPrivacy: "গোপনীয়তা", navTerms: "শর্তাবলি",
    h1: "ঘরের সেই চেনা মুসহাফ, এখন আপনার ফোনে।",
    lead: "ইন্দো-পাক ১৬ লাইনের মুসহাফের ৫৪৮ পৃষ্ঠা, লাইনে লাইনে মিলিয়ে — ছাপা কুরআনের সেই লিপি, সেই রেখা, সেই পৃষ্ঠা।",
    status: LIVE_ON_PLAY ? "Google Play থেকে নিন" : "শীঘ্রই Google Play-তে আসছে",
    aside: "বিনামূল্যে · ইন্টারনেট ছাড়াই · বিজ্ঞাপন নেই · Android 8 বা তার পরের",
    spreadAlt: "অ্যাপের ২০৯ ও ২১০ নম্বর পৃষ্ঠা পাশাপাশি, খোলা মুসহাফের মতো: ইন্দো-পাক লিপিতে সূরা হুদ, নীল ফ্রেমের ভেতরে প্রতি পৃষ্ঠায় ষোলোটা লাইন।",
    waysKicker: "পড়ার তিন উপায়",
    waysTitle: "একই পৃষ্ঠা, যেভাবে আপনার সুবিধা।",
    waysIntro: "ছাপার বিন্যাসেই পড়ুন, বড় অক্ষরে পড়ুন, অথবা অর্থসহ পড়ুন। সব রকমেই পাশে টেনে পাতা ওল্টান।",
    w1: ["পৃষ্ঠা", "ঠিক ছাপার মতো। ফোন আড়াআড়ি ধরলে অক্ষর দ্বিগুণ।"],
    w2: ["বড় অক্ষর", "অ+ চাপলে পৃষ্ঠার লেখা বড়, আরামদায়ক অক্ষরে।"],
    w3: ["অর্থসহ", "প্রতিটা আয়াতের নিচে বাংলা বা ইংরেজি অর্থ, পাঁচ ধাপে অক্ষর ছোট-বড়।"],
    trText: meaning.bn, refText: "হুদ ১১:১০২",
    findKicker: "খুঁজুন, ফিরে আসুন",
    findTitle: "যেকোনো সূরা মুহূর্তে। আপনার জায়গা মনে থাকে।",
    findSearch: ["যেভাবে লেখেন, সেভাবেই খুঁজুন।", "নাম, অর্থ বা নম্বর লিখুন। “কাহাফ” লিখলে আল-কাহফ, “বাছুর” লিখলে আল-বাকারা।"],
    findMark: ["যেখানে থামলেন, চিহ্ন রাখুন।", "লাইনে চেপে ধরলে লাল ফিতা চিহ্ন রাখে। পরের বার মূল পাতায় এক চাপে সেখানেই।"],
    resume: "যেখানে থেমেছিলেন", pageWord: "পৃষ্ঠা", lineWord: "লাইন", ayahsWord: "আয়াত", pWord: "পৃ.",
    makki: "মক্কী", madani: "মাদানী",
    factsKicker: "নিঃশব্দে বানানো",
    factsTitle: "পড়ার পথে কোনো বাধা নেই।",
    facts: [
      ["ইন্টারনেট ছাড়াই চলে।", "অ্যাপের ইন্টারনেটের অনুমতিই নেই — online হতেই পারে না।"],
      ["বিজ্ঞাপন, account, tracking নেই।", "কোনো তথ্য সংগ্রহ হয় না। আপনার চিহ্ন আপনার ফোনেই থাকে।"],
      ["বাংলা বা English।", "প্রথমবার খুললে অ্যাপের ভাষা বেছে নিন।"],
    ],
    sourcesTitle: "উৎস",
    sources: [
      "কুরআনের লেখা, ইন্দো-পাক ১৬ লাইনের বিন্যাস ও font: Quran.com। Quran data provided by <a href=\"https://quran.foundation/\">Quran Foundation</a>।",
      "অনুবাদ: তাইসীরুল কুরআন, তাওহীদ পাবলিকেশন্স (বাংলা); Saheeh International (ইংরেজি)।",
    ],
    footer: "আল কুরআন বানিয়েছে Foxses Studio।",
    contact: "যোগাযোগ",
  },
};

// The app's surah list, as it looks in the app: resume card, then rows.
function listPreview(t) {
  const kahf = surah(18);
  const rows = [1, 2, 18, 36, 67].map((id) => {
    const s = surah(id);
    return `        <li>
          <span class="loz">${LOZENGE}<b>${t.num(s.id)}</b></span>
          <span class="nm"><b>${t.name(s)}</b><span>${t.meaningOf(s)} · ${t.num(s.verses)} ${t.ayahsWord}</span></span>
          <span class="arn"><span class="ar" lang="ar">${s.arabic}</span><span>${t.pWord} ${t.num(s.page)} · ${s.makki ? t.makki : t.madani}</span></span>
        </li>`;
  }).join("\n");
  return `      <div class="phone-list" role="img" aria-label="${t.resume}: ${t.name(kahf)}">
        <div class="resume">
          <span class="rib">${RIBBON}</span>
          <span class="nm"><span>${t.resume}</span><b>${t.name(kahf)} (${t.meaningOf(kahf)})</b><span>${t.pageWord} ${t.num(kahf.page + 2)} · ${t.lineWord} ${t.num(7)}</span></span>
          <span class="ar" lang="ar">${kahf.arabic}</span>
        </div>
        <ul>
${rows}
        </ul>
      </div>`;
}

function page(t) {
  const status = LIVE_ON_PLAY
    ? `<a class="play" href="${PLAY_URL}">${PLAY}${t.status}</a>`
    : `<p class="soon">${PLAY}${t.status}</p>`;
  return `<!doctype html>
<html lang="${t.lang}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${t.title}</title>
<meta name="description" content="${t.desc}">
<meta name="theme-color" content="#FBF7EC">
<link rel="icon" href="${t.root}favicon.png">
<link rel="apple-touch-icon" href="${t.root}assets/img/apple-touch-icon.png">
<link rel="alternate" hreflang="en" href="https://alquran.foxses.com/">
<link rel="alternate" hreflang="bn" href="https://alquran.foxses.com/bn/">
<meta property="og:title" content="${t.title}">
<meta property="og:description" content="${t.desc}">
<meta property="og:image" content="https://alquran.foxses.com/assets/img/og.png">
<meta property="og:type" content="website">
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link href="https://fonts.googleapis.com/css2?family=Source+Serif+4:opsz,wght@8..60,400;8..60,600&family=Noto+Serif+Bengali:wght@400;600&display=swap" rel="stylesheet">
<link rel="stylesheet" href="${t.root}assets/site.css">
</head>
<body>
<div class="band"></div>
<div class="wrap wide">
  <header class="top">
    <a class="brand" href="./">${MARK(t.root)}<span>${t.lang === "en" ? "Al Quran" : "আল কুরআন"}</span></a>
    <nav>
      <a href="${t.credits}">${t.navCredits}</a>
      <a href="${t.privacy}">${t.navPrivacy}</a>
      <a href="${t.terms}">${t.navTerms}</a>
      <a href="${t.feedback}">${t.navFeedback}</a>
      <a href="${t.other}" hreflang="${t.lang === "en" ? "bn" : "en"}" lang="${t.lang === "en" ? "bn" : "en"}">${t.otherLabel}</a>
    </nav>
  </header>

  <main class="hero">
    <div class="hero-text">
      <p class="ar title-ar" lang="ar">القرآن الكريم</p>
      <h1>${t.h1}</h1>
      <p class="lead">${t.lead}</p>
      ${status}
      <p class="aside">${t.aside}</p>
    </div>
    <figure class="spread" role="img" aria-label="${t.spreadAlt}">
      <img class="pg pg-right" src="${t.root}assets/img/page-209.webp" width="950" height="1500" alt="">
      <span class="pg-wrap"><img class="pg pg-left" src="${t.root}assets/img/page-210.webp" width="950" height="1500" alt=""><span class="ribbon" aria-hidden="true"></span></span>
    </figure>
  </main>
</div>

<div class="band"></div>
<section>
  <div class="wrap">
    <p class="kicker">${t.waysKicker}</p>
    <h2>${t.waysTitle}</h2>
    <p class="intro">${t.waysIntro}</p>
    <div class="ways">
      <figure class="way">
        <div class="plate page-crop"><img src="${t.root}assets/img/page-210.webp" width="950" height="1500" alt="" loading="lazy"></div>
        <figcaption><b>${t.w1[0]}</b><span>${t.w1[1]}</span></figcaption>
      </figure>
      <figure class="way">
        <div class="plate flow"><p class="ar" lang="ar">${flow.arabic}</p></div>
        <figcaption><b>${t.w2[0]}</b><span>${t.w2[1]}</span></figcaption>
      </figure>
      <figure class="way">
        <div class="plate meaning">
          <span class="ref">${t.refText}</span>
          <p class="ar" lang="ar">${meaning.arabic}</p>
          <p class="tr">${esc(t.trText)}</p>
        </div>
        <figcaption><b>${t.w3[0]}</b><span>${t.w3[1]}</span></figcaption>
      </figure>
    </div>
  </div>
</section>

<section class="find">
  <div class="wrap find-grid">
    <div class="find-text">
      <p class="kicker">${t.findKicker}</p>
      <h2>${t.findTitle}</h2>
      <p><b>${t.findSearch[0]}</b> ${t.findSearch[1]}</p>
      <p><b>${t.findMark[0]}</b> ${t.findMark[1]}</p>
    </div>
${listPreview(t)}
  </div>
</section>

<section class="quiet">
  <div class="wrap facts">
    <div>
      <p class="kicker">${t.factsKicker}</p>
      <h2>${t.factsTitle}</h2>
    </div>
    <ul>
${t.facts.map(([a, b]) => `      <li><b>${a}</b> <span>${b}</span></li>`).join("\n")}
    </ul>
  </div>
</section>

<section>
  <div class="wrap sources">
    <p class="kicker">${t.sourcesTitle}</p>
${t.sources.map((s) => `    <p>${s}</p>`).join("\n")}
    <p><a href="${t.credits}">${t.allCredits} →</a></p>
  </div>
</section>

<div class="band"></div>
<footer>
  <div class="wrap row">
    <span class="grow">${t.footer} © 2026</span>
    <a href="${t.credits}">${t.navCredits}</a>
    <a href="${t.privacy}">${t.navPrivacy}</a>
    <a href="${t.terms}">${t.navTerms}</a>
    <a href="${t.feedback}">${t.navFeedback}</a>
    <a href="mailto:${CONTACT}">${t.contact}</a>
  </div>
</footer>
</body>
</html>
`;
}

fs.writeFileSync(path.join(SITE, "index.html"), page(T.en));
fs.mkdirSync(path.join(SITE, "bn"), { recursive: true });
fs.writeFileSync(path.join(SITE, "bn/index.html"), page(T.bn));
console.log("website/index.html, website/bn/index.html written");
