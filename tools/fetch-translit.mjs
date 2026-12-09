// Writes app/src/main/assets/translit_en.txt: the pronunciation of every ayah in
// English letters, one per line, same order as verses.tsv. Run after fetch-data.mjs.
//
//   node tools/fetch-translit.mjs
//
// Two copies of the same published text are combined, because each lost something:
//   Tanzil en.transliteration  keeps the underlines (long vowels, heavy letters)
//   Quran.com resource 57      keeps the hamza signs ("mu/mineen") and some word breaks
// They are joined only where their letters are identical; otherwise Tanzil's is used
// alone. No letter is ever invented. (The word-by-word transliteration in the page
// data is not used: it drops doubled letters, "l-jinati" for "al-jinnati".)
//
// In the output [x] = underlined, {x} = underlined italic (the letter ẓā).
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const ASSETS = path.join(ROOT, "app/src/main/assets");
const CACHE = path.join(ROOT, "tools/.cache");
fs.mkdirSync(CACHE, { recursive: true });

async function cached(url, name) {
  const file = path.join(CACHE, name);
  if (!fs.existsSync(file)) {
    const res = await fetch(url, { headers: { "User-Agent": "quran-offline-builder" } });
    if (!res.ok) throw new Error(`${res.status} ${url}`);
    fs.writeFileSync(file, await res.text());
  }
  return fs.readFileSync(file, "utf8");
}

const keys = fs.readFileSync(path.join(ASSETS, "verses.tsv"), "utf8").trim().split("\n").map((l) => l.split("\t")[0]);
const tanzil = new Map();
for (const l of (await cached("https://tanzil.net/trans/en.transliteration", "translit-tanzil.txt")).split(/\r?\n/)) {
  const m = l.match(/^(\d+)\|(\d+)\|(.+)$/);
  if (m) tanzil.set(`${m[1]}:${m[2]}`, m[3]);
}
const qf = JSON.parse(await cached("https://api.quran.com/api/v4/quran/translations/57", "translit-57.json")).translations;
if (keys.length !== 6236 || tanzil.size !== 6236 || qf.length !== 6236) throw new Error("expected 6236 ayahs");

/** Tanzil's markup as characters with a style; <b> marks letters that are not pronounced. */
function parse(html) {
  const out = [];
  let u = 0, b = 0, i = 0;
  for (const t of html.match(/<[^>]+>|[^<]/g)) {
    const tag = t.match(/^<(\/?)(\w+)>$/);
    if (!tag) { if (!b) out.push({ c: t, s: u ? (i ? 2 : 1) : 0 }); continue; }
    const d = tag[1] ? -1 : 1, n = tag[2].toLowerCase();
    if (n === "u") u = Math.max(0, u + d);
    if (n === "b") b = Math.max(0, b + d);
    if (n === "i") i = Math.max(0, i + d);
  }
  return out;
}
const isLetter = (c) => /[a-z]/i.test(c);

const unmatched = [];
const lines = keys.map((key, n) => {
  const a = parse(tanzil.get(key)), q = [...qf[n].text.trim()];
  const same = a.filter((x) => isLetter(x.c)).map((x) => x.c).join("").toLowerCase() === q.filter(isLetter).join("").toLowerCase();
  let chars = a;
  if (same) {
    // Letters and underlines from Tanzil; between two letters, the signs of both.
    chars = [];
    let i = 0, j = 0;
    while (i < a.length || j < q.length) {
      let gap = "";
      while (i < a.length && !isLetter(a[i].c)) gap += a[i++].c;
      while (j < q.length && !isLetter(q[j])) gap += q[j++];
      const sign = gap.includes("/") ? "/" : gap.includes("-") ? "-" : "";
      if (/\s/.test(gap)) chars.push({ c: sign === "/" ? "/ " : " ", s: 0 });
      else if (sign) chars.push({ c: sign, s: 0 });
      if (i < a.length) { chars.push(a[i++]); j++; }
    }
  } else unmatched.push(key);
  let out = "", s = 0;
  const close = () => { if (s) out += s === 2 ? "}" : "]"; s = 0; };
  for (const x of chars) {
    const want = isLetter(x.c) ? x.s : 0;
    if (want !== s) { close(); if (want) out += want === 2 ? "{" : "["; s = want; }
    out += x.c;
  }
  close();
  // AA is this text's ASCII spelling of the letter ʿayn, / of a hamza.
  return out.replace(/AA/g, "ʿ").replace(/\//g, "ʾ").replace(/\s+/g, " ").trim();
});
for (const [n, l] of lines.entries()) if (!l || /[<>]/.test(l)) throw new Error(`bad line ${keys[n]}: ${l}`);
fs.writeFileSync(path.join(ASSETS, "translit_en.txt"), lines.join("\n") + "\n");
console.log(`translit_en.txt: ${lines.length} ayahs, ${unmatched.length} from Tanzil alone`);
if (process.argv.includes("--check")) {
  console.log(unmatched.slice(0, 40).join(" "));
  for (const k of unmatched.slice(0, 8)) console.log(k, "\n  T", parse(tanzil.get(k)).map((x) => x.c).join(""), "\n  Q", qf[keys.indexOf(k)].text);
  for (const k of ["1:1", "1:2", "1:7", "2:1", "2:8", "2:181", "2:255", "19:1", "112:1", "112:4", "114:6"]) console.log(k, lines[keys.indexOf(k)]);
  const odd = {}; for (const l of lines) for (const c of l) if (!/[a-zA-Z \[\]]/.test(c)) odd[c] = (odd[c] || 0) + 1; console.log(odd);
  const long = lines.flatMap((l, n) => l.replace(/[\[\]{}]/g, "").split(" ").filter((w) => w.length > 22).map((w) => keys[n] + " " + w)); console.log("long words", long.length, long.slice(0, 30).join(" | "));
}
