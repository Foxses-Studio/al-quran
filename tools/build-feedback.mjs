// Writes the feedback page in English (website/feedback/) and Bangla (website/bn/feedback/).
// The form posts to /api/feedback, which nginx relays to Discord (website/njs/feedback.js).
import { mkdirSync, writeFileSync } from "node:fs";

const T = {
  en: {
    dir: "website/feedback", root: "../", lang: "en", other: "../bn/feedback/", otherLabel: "বাংলা",
    title: "Feedback — Al Quran", h1: "Feedback",
    desc: "Tell the Al Quran team about a problem, an error in the text or meaning, or an idea.",
    meta: "Found a problem, an error in the text or its meaning, or have an idea? Write it here. It goes straight to the people who make the app.",
    nav: ["Credits", "Privacy", "Terms"], footer: "Al Quran is made by Foxses Studio. © 2026", home: "Home",
    about: "What is it about?",
    types: [["bug", "A problem in the app"], ["text", "An error in the text or meaning"], ["idea", "A suggestion"], ["other", "Something else"]],
    message: "Your message", messageHint: "About an ayah? Please add the surah and ayah number, e.g. 2:255.",
    name: "Name", email: "Email", emailHint: "Only if you would like a reply.", device: "Phone model", devicePh: "e.g. Samsung Galaxy A15",
    optional: "optional", send: "Send", sending: "Sending…",
    privacy: 'We receive only what you write in this form. Read the <a href="../privacy/">privacy policy</a>.',
    eMessage: "Please write a few words.", eEmail: "This email address doesn’t look right.",
    eLimit: "Too many messages from here just now. Please try again in a minute.",
    eFail: 'It could not be sent. Please try again, or write to <a href="mailto:support@foxses.com">support@foxses.com</a>.',
    done: "Thank you. Your message has reached us.", doneMore: "Send another",
  },
  bn: {
    dir: "website/bn/feedback", root: "../../", lang: "bn", other: "../../feedback/", otherLabel: "English",
    title: "মতামত — আল কুরআন", h1: "মতামত",
    desc: "আল কুরআন অ্যাপের কোনো সমস্যা, লেখা বা অর্থের ভুল, অথবা কোনো পরামর্শ আমাদের জানান।",
    meta: "কোনো সমস্যা পেয়েছেন, লেখা বা অর্থে ভুল দেখেছেন, অথবা কোনো পরামর্শ আছে? এখানে লিখুন। সরাসরি অ্যাপের নির্মাতাদের কাছে পৌঁছাবে।",
    nav: ["কৃতজ্ঞতা", "গোপনীয়তা", "শর্তাবলি"], footer: "আল কুরআন — Foxses Studio-র তৈরি। © ২০২৬", home: "প্রথম পাতা",
    about: "কী বিষয়ে লিখছেন?",
    types: [["bug", "অ্যাপে কোনো সমস্যা"], ["text", "লেখা বা অর্থে ভুল"], ["idea", "পরামর্শ"], ["other", "অন্য কিছু"]],
    message: "আপনার কথা", messageHint: "কোনো আয়াত নিয়ে হলে সূরা ও আয়াত নম্বর লিখুন, যেমন ২:২৫৫।",
    name: "নাম", email: "ইমেইল", emailHint: "উত্তর পেতে চাইলে তবেই দিন।", device: "ফোনের মডেল", devicePh: "যেমন Samsung Galaxy A15",
    optional: "ঐচ্ছিক", send: "পাঠান", sending: "পাঠানো হচ্ছে…",
    privacy: 'এই ফর্মে আপনি যা লেখেন, শুধু সেটুকুই আমরা পাই। <a href="../../privacy/#bn">গোপনীয়তা নীতি</a> দেখুন।',
    eMessage: "অনুগ্রহ করে কয়েকটা শব্দ লিখুন।", eEmail: "ইমেইল ঠিকানাটা ঠিক মনে হচ্ছে না।",
    eLimit: "এখান থেকে এইমাত্র অনেকগুলো বার্তা এসেছে। এক মিনিট পরে আবার চেষ্টা করুন।",
    eFail: 'পাঠানো গেল না। আবার চেষ্টা করুন, অথবা লিখুন <a href="mailto:support@foxses.com">support@foxses.com</a>-এ।',
    done: "ধন্যবাদ। আপনার বার্তা আমাদের কাছে পৌঁছেছে।", doneMore: "আরেকটা পাঠান",
  },
};

const esc = s => s.replace(/&/g, "&amp;").replace(/"/g, "&quot;").replace(/</g, "&lt;");

for (const t of Object.values(T)) {
  const r = t.root, bn = t.lang === "bn";
  const html = `<!doctype html>
<html lang="${t.lang}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${t.title}</title>
<meta name="description" content="${esc(t.desc)}">
<meta name="theme-color" content="#FBF7EC">
<link rel="icon" href="${r}favicon.png">
<link rel="alternate" hreflang="${bn ? "en" : "bn"}" href="${t.other}">
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link href="https://fonts.googleapis.com/css2?family=Source+Serif+4:opsz,wght@8..60,400;8..60,600&family=Noto+Serif+Bengali:wght@400;600&display=swap" rel="stylesheet">
<link rel="stylesheet" href="${r}assets/site.css">
<script src="${r}assets/feedback.js" defer></script>
</head>
<body>
<div class="band"></div>
<div class="wrap">
  <header class="top">
    <a class="brand" href="${bn ? "../" : r}"><img src="${r}assets/img/logo-128.png" width="44" height="44" alt=""><span>${bn ? "আল কুরআন" : "Al Quran"}</span></a>
    <nav>
      <a href="${r}credits/${bn ? "#bn" : ""}">${t.nav[0]}</a>
      <a href="${r}privacy/${bn ? "#bn" : ""}">${t.nav[1]}</a>
      <a href="${r}terms/${bn ? "#bn" : ""}">${t.nav[2]}</a>
      <a href="./" aria-current="page">${t.h1}</a>
      <a href="${t.other}" lang="${bn ? "en" : "bn"}">${t.otherLabel}</a>
    </nav>
  </header>

  <main class="doc">
    <h1>${t.h1}</h1>
    <p class="meta">${t.meta}</p>

    <form class="fb" id="fb" novalidate
      data-lang="${t.lang}" data-sending="${esc(t.sending)}" data-e-message="${esc(t.eMessage)}" data-e-email="${esc(t.eEmail)}"
      data-e-limit="${esc(t.eLimit)}" data-e-fail="${esc(t.eFail)}">
      <fieldset class="kind">
        <legend>${t.about}</legend>
${t.types.map(([v, l], i) => `        <label><input type="radio" name="type" value="${v}"${i === 0 ? " checked" : ""}><span>${l}</span></label>`).join("\n")}
      </fieldset>

      <div class="field">
        <label for="fb-message">${t.message}</label>
        <p class="hint" id="fb-message-hint">${t.messageHint}</p>
        <textarea id="fb-message" name="message" rows="7" maxlength="2000" required aria-describedby="fb-message-hint fb-message-err"></textarea>
        <p class="err" id="fb-message-err" hidden></p>
      </div>

      <div class="pair">
        <div class="field">
          <label for="fb-name">${t.name} <small>${t.optional}</small></label>
          <input id="fb-name" name="name" type="text" maxlength="80" autocomplete="name">
        </div>
        <div class="field">
          <label for="fb-email">${t.email} <small>${t.optional}</small></label>
          <input id="fb-email" name="email" type="email" maxlength="120" autocomplete="email" inputmode="email" aria-describedby="fb-email-hint fb-email-err">
          <p class="hint" id="fb-email-hint">${t.emailHint}</p>
          <p class="err" id="fb-email-err" hidden></p>
        </div>
      </div>

      <div class="field narrow">
        <label for="fb-device">${t.device} <small>${t.optional}</small></label>
        <input id="fb-device" name="device" type="text" maxlength="80" placeholder="${esc(t.devicePh)}" autocomplete="off">
      </div>

      <div class="trap" aria-hidden="true"><label>Website <input name="website" type="text" tabindex="-1" autocomplete="off"></label></div>

      <div class="send">
        <button type="submit" class="play">${t.send}</button>
        <p class="status" role="status" aria-live="polite"></p>
      </div>
      <p class="aside">${t.privacy}</p>
    </form>

    <div class="fb-done" id="fb-done" tabindex="-1" hidden>
      <p>${t.done}</p>
      <button type="button" class="linkish" id="fb-again">${t.doneMore}</button>
    </div>
  </main>
</div>
<div class="band"></div>
<footer>
  <div class="wrap row">
    <span class="grow">${t.footer}</span>
    <a href="${bn ? "../" : r}">${t.home}</a>
    <a href="${r}privacy/${bn ? "#bn" : ""}">${t.nav[1]}</a>
    <a href="${r}terms/${bn ? "#bn" : ""}">${t.nav[2]}</a>
  </div>
</footer>
</body>
</html>
`;
  mkdirSync(t.dir, { recursive: true });
  writeFileSync(t.dir + "/index.html", html);
  console.log(t.dir + "/index.html written");
}
