// Downloads the IndoPak 16-line mushaf (Quran.com mushaf id 7, 548 pages) once,
// and writes compact offline assets for the Android app.
//
//   node tools/fetch-data.mjs
//
// Output (app/src/main/assets/):
//   pages.txt     one row per mushaf line:  page \t line \t type \t payload
//                 type W = words (space separated, ayah-end words kept as-is)
//   surahs.tsv    id \t arabic \t simple \t meaningBn \t verses \t place \t startPage \t nameBn \t meaningEn
//   pagemeta.tsv  page \t juz
//   juz.tsv       juz \t name (opening words of the para)
//   verses.tsv    surah:ayah \t startPage \t startLine \t endPage \t words (6236 rows, mushaf order)
//   trans_bn.txt  one Bangla translation per line, same order as verses.tsv
//   trans_en.txt  one English translation per line, same order
//   fonts/indopak.ttf
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const OUT = path.join(ROOT, "app/src/main/assets");
const CACHE = path.join(ROOT, "tools/.cache");
const API = "https://api.qurancdn.com/api/qdc";
const FONT = "https://quran.com/fonts/quran/hafs/nastaleeq/indopak/indopak-nastaleeq-waqf-lazim-v4.2.1.ttf";
const MUSHAF = 7;
const PAGES = 548;
// Translations (Quran.com resource ids): Bangla = Taisirul Quran (Tawheed Publication),
// English = Saheeh International. Change an id and run again to ship another one.
const TRANSLATIONS = { bn: 161, en: 20 };

fs.mkdirSync(path.join(OUT, "fonts"), { recursive: true });
fs.mkdirSync(CACHE, { recursive: true });

async function getJson(url, cacheName) {
  const file = path.join(CACHE, cacheName);
  if (fs.existsSync(file)) return JSON.parse(fs.readFileSync(file, "utf8"));
  for (let attempt = 1; ; attempt++) {
    try {
      const res = await fetch(url, { headers: { "User-Agent": "quran-offline-builder" } });
      if (!res.ok) throw new Error(`${res.status} ${url}`);
      const json = await res.json();
      fs.writeFileSync(file, JSON.stringify(json));
      return json;
    } catch (e) {
      if (attempt >= 5) throw e;
      await new Promise((r) => setTimeout(r, 1000 * attempt));
    }
  }
}

async function pool(items, n, fn) {
  let i = 0;
  await Promise.all(Array.from({ length: n }, async () => {
    while (i < items.length) { const idx = i++; await fn(items[idx], idx); }
  }));
}

// Chapters (Bangla names)
const chapters = (await getJson(`${API}/chapters?language=bn`, "chapters.json")).chapters;
const chaptersEn = (await getJson(`${API}/chapters?language=en`, "chapters-en.json")).chapters;

// Pages
const pageNums = Array.from({ length: PAGES }, (_, k) => k + 1);
const pages = new Array(PAGES + 1);
let done = 0;
await pool(pageNums, 6, async (p) => {
  pages[p] = await getJson(
    `${API}/verses/by_page/${p}?mushaf=${MUSHAF}&words=true&per_page=50` +
      `&word_fields=line_number,page_number,text_indopak_nastaleeq,char_type_name&fields=juz_number,chapter_id`,
    `page-${p}.json`,
  );
  if (++done % 50 === 0) console.log(`pages ${done}/${PAGES}`);
});

// Lines: words keyed by page/line (a page query also returns words that sit on neighbour pages)
const lines = new Map(); // "p:l" -> words[]
const pageJuz = {};
const surahStart = {};
for (let p = 1; p <= PAGES; p++) {
  for (const v of pages[p].verses) {
    const [ch, vn] = v.verse_key.split(":").map(Number);
    for (const w of v.words) {
      if (w.page_number !== p) continue;
      const key = `${p}:${w.line_number}`;
      if (!lines.has(key)) lines.set(key, []);
      lines.get(key).push({ text: w.text_indopak_nastaleeq, ch, vn, pos: w.position });
      pageJuz[p] ??= v.juz_number;
      if (vn === 1 && !(ch in surahStart)) surahStart[ch] = { page: p, line: w.line_number };
    }
  }
}

// Rows. Every empty slot (no words) on lines 1..16 belongs to the surah that starts
// right after it: two slots = title line (S) + bismillah line (B); one slot = both
// on one line (H). Surah 1 and 9 carry no separate bismillah.
const rows = [];
const startAt = new Map(Object.entries(surahStart).map(([ch, s]) => [`${s.page}:${s.line}`, +ch]));
function nextSurahAfter(p, l) {
  for (let pp = p, ll = l + 1; pp <= PAGES; ll++) {
    if (ll > 16) { pp++; ll = 0; continue; }
    if (startAt.has(`${pp}:${ll}`)) return startAt.get(`${pp}:${ll}`);
    if (lines.has(`${pp}:${ll}`)) return null; // text comes first: not a header slot
  }
  return null;
}
let warnings = 0;
for (let p = 1; p <= PAGES; p++) {
  const used = [...lines.keys()].filter((k) => k.startsWith(p + ":")).map((k) => +k.split(":")[1]);
  const lo = p <= 2 ? Math.min(...used) - (p === 1 ? 1 : 2) : 1; // opening pages: only a block in the middle
  let l = Math.max(1, lo);
  while (l <= 16) {
    const key = `${p}:${l}`;
    if (lines.has(key)) {
      const ws = lines.get(key).sort((a, b) => a.ch - b.ch || a.vn - b.vn || a.pos - b.pos);
      rows.push(`${p}\t${l}\tW\t${ws[0].ch}:${ws[0].vn}\t${ws.map((w) => w.text.replace(/\s+/g, " ")).join(" ")}`);
      l++;
      continue;
    }
    let run = 0;
    while (l + run <= 16 && !lines.has(`${p}:${l + run}`)) run++;
    const ch = nextSurahAfter(p, l + run - 1);
    if (ch == null) { l += run; continue; } // trailing blank space (last page)
    const plain = ch === 1 || ch === 9;
    if (run >= 2 && !plain) {
      for (let k = 0; k < run - 2; k++) rows.push(`${p}\t${l + k}\tE\t`), warnings++;
      rows.push(`${p}\t${l + run - 2}\tS\t${ch}`, `${p}\t${l + run - 1}\tB\t`);
    } else {
      for (let k = 0; k < run - 1; k++) rows.push(`${p}\t${l + k}\tE\t`), warnings++;
      rows.push(`${p}\t${l + run - 1}\t${plain ? "S" : "H"}\t${ch}`);
    }
    l += run;
  }
}
if (warnings) console.log(`unexpected empty lines: ${warnings}`);
// Surahs whose header slots are not on their own start page (pushed to the page before)
const headerOf = new Set(rows.filter((r) => /\t[SH]\t/.test(r)).map((r) => +r.split("\t")[3]));
const missing = chapters.map((c) => c.id).filter((id) => !headerOf.has(id));
if (missing.length) console.log(`surahs without a header slot: ${missing.join(",")}`);
fs.writeFileSync(path.join(OUT, "pages.txt"), rows.join("\n") + "\n");

// Bangla spellings of the surah names (tools/surah-names-bn.txt, one per line in
// order); the API only has each name's meaning in Bangla.
const banglaNames = fs.readFileSync(path.join(ROOT, "tools/surah-names-bn.txt"), "utf8").split(/\r?\n/).filter(Boolean);
if (banglaNames.length !== 114) throw new Error(`surah-names-bn.txt: ${banglaNames.length} names`);
fs.writeFileSync(
  path.join(OUT, "surahs.tsv"),
  chapters.map((c) => [c.id, c.name_arabic, c.name_simple, c.translated_name.name, c.verses_count, c.revelation_place, surahStart[c.id].page, banglaNames[c.id - 1], chaptersEn[c.id - 1].translated_name.name].join("\t")).join("\n") + "\n",
);

const meta = [];
for (let p = 1; p <= PAGES; p++) meta.push(`${p}\t${pageJuz[p]}`);
fs.writeFileSync(path.join(OUT, "pagemeta.tsv"), meta.join("\n") + "\n");

// Para names = the opening words of each para, taken from the text itself.
// Words per name follow the names printed in IndoPak mushafs; three paras are
// named after a neighbouring ayah (1 → 2:1, 14 → 15:2, 21 → 29:45).
const NAME_WORDS = [1, 1, 2, 2, 1, 3, 2, 2, 2, 1, 1, 3, 2, 1, 2, 2, 1, 2, 2, 2, 3, 2, 2, 2, 2, 1, 3, 3, 2, 1];
const NAME_FROM = { 1: "2:1", 14: "15:2", 21: "29:45" };
const verseWords = new Map();
const juzFirst = {};
for (let p = 1; p <= PAGES; p++) {
  for (const v of pages[p].verses) {
    if (!verseWords.has(v.verse_key)) verseWords.set(v.verse_key, v.words.filter((w) => w.char_type_name === "word").map((w) => w.text_indopak_nastaleeq));
    juzFirst[v.juz_number] ??= v.verse_key;
  }
}
const juzRows = [];
for (let j = 1; j <= 30; j++) {
  const key = NAME_FROM[j] ?? juzFirst[j];
  juzRows.push(`${j}\t${verseWords.get(key).slice(0, NAME_WORDS[j - 1]).join(" ")}`);
}
fs.writeFileSync(path.join(OUT, "juz.tsv"), juzRows.join("\n") + "\n");

const fontFile = path.join(OUT, "fonts/indopak.ttf");
if (!fs.existsSync(fontFile)) {
  const res = await fetch(FONT);
  if (!res.ok) throw new Error(`font ${res.status}`);
  fs.writeFileSync(fontFile, Buffer.from(await res.arrayBuffer()));
}
console.log(`rows=${rows.length} surahs=${chapters.length} done`);

// Verses: Arabic text of each ayah (for the meaning view) and where it sits in the mushaf.
const verses = new Map(); // key -> { startPage, startLine, endPage, words[] }
for (let p = 1; p <= PAGES; p++) {
  for (const v of pages[p].verses) {
    let rec = verses.get(v.verse_key);
    if (!rec) {
      rec = { startPage: Infinity, startLine: 0, endPage: 0, words: new Map() };
      verses.set(v.verse_key, rec);
    }
    for (const w of v.words) {
      rec.words.set(w.position, w.text_indopak_nastaleeq);
      if (w.page_number < rec.startPage || (w.page_number === rec.startPage && w.line_number < rec.startLine)) {
        rec.startPage = w.page_number; rec.startLine = w.line_number;
      }
      rec.endPage = Math.max(rec.endPage, w.page_number);
    }
  }
}
const order = [...verses.keys()].sort((a, b) => {
  const [ca, va] = a.split(":").map(Number), [cb, vb] = b.split(":").map(Number);
  return ca - cb || va - vb;
});
if (order.length !== 6236) throw new Error(`verses: ${order.length}`);
fs.writeFileSync(
  path.join(OUT, "verses.tsv"),
  order.map((k) => {
    const r = verses.get(k);
    const words = [...r.words.entries()].sort((a, b) => a[0] - b[0]).map(([, t]) => t.replace(/\s+/g, "\u00a0"));
    return [k, r.startPage, r.startLine, r.endPage, words.join(" ")].join("\t");
  }).join("\n") + "\n",
);

for (const [lang, id] of Object.entries(TRANSLATIONS)) {
  const t = (await getJson(`https://api.quran.com/api/v4/quran/translations/${id}`, `trans-${id}.json`)).translations;
  if (t.length !== 6236) throw new Error(`translation ${id}: ${t.length}`);
  // Footnote markers and tags are dropped; the text stays as published.
  const clean = t.map((x) => x.text.replace(/<sup[^>]*>.*?<\/sup>/g, "").replace(/<[^>]+>/g, "").replace(/\s+/g, " ").trim());
  fs.writeFileSync(path.join(OUT, `trans_${lang}.txt`), clean.join("\n") + "\n");
}
console.log("verses and translations written");
