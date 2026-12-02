// Recitation for line-tap playback: Mishary Rashid al-Afasy (Quran.com reciter 7),
// one file per surah with word timings. Downloaded once, re-encoded small, shipped offline.
//
//   node tools/fetch-audio.mjs            (needs Docker for ffmpeg; run fetch-data.mjs first)
//
// Output (app/src/main/assets/):
//   audio/001.ogg … 114.ogg   Opus 24 kbps mono (Ogg is stored uncompressed in the APK,
//                             so MediaPlayer can play it straight from assets)
//   audio_lines.tsv           page \t line \t surah \t fromMs \t toMs   (every W, B and H line)
//   audio_verses.tsv          surah:ayah \t fromMs \t toMs              (6236 rows)
import fs from "node:fs";
import path from "node:path";
import { spawn } from "node:child_process";
import { Readable } from "node:stream";
import { pipeline } from "node:stream/promises";
import { fileURLToPath } from "node:url";

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const OUT = path.join(ROOT, "app/src/main/assets");
const CACHE = path.join(ROOT, "tools/.cache");
const MP3 = path.join(CACHE, "audio-mp3");
const RECITER = 7;
const BITRATE = "24k";
const FFMPEG_IMAGE = "mwader/static-ffmpeg:7.1";

fs.mkdirSync(MP3, { recursive: true });
fs.mkdirSync(path.join(OUT, "audio"), { recursive: true });

async function getJson(url, name) {
  const file = path.join(CACHE, name);
  if (fs.existsSync(file)) return JSON.parse(fs.readFileSync(file, "utf8"));
  const json = await (await fetch(url)).json();
  fs.writeFileSync(file, JSON.stringify(json));
  return json;
}

async function download(url, file) {
  if (fs.existsSync(file)) return;
  for (let attempt = 1; ; attempt++) {
    try {
      const res = await fetch(url);
      if (!res.ok) throw new Error(`${res.status} ${url}`);
      await pipeline(Readable.fromWeb(res.body), fs.createWriteStream(file + ".part"));
      fs.renameSync(file + ".part", file);
      return;
    } catch (e) {
      if (attempt >= 5) throw e;
      await new Promise((r) => setTimeout(r, 2000 * attempt));
    }
  }
}

async function pool(items, n, fn) {
  let i = 0;
  await Promise.all(Array.from({ length: n }, async () => { while (i < items.length) await fn(items[i++]); }));
}

const chapters = Array.from({ length: 114 }, (_, k) => k + 1);
const pad = (n) => String(n).padStart(3, "0");

// 1. Timings and audio. The CDN gives each connection ~80 KB/s, so many run at once;
// the biggest surahs start first so the slowest files do not finish last.
const files = {};
let done = 0;
const bySize = [...chapters].sort((a, b) => a - b); // low surah numbers are the long ones
await pool(bySize, 16, async (ch) => {
  const r = await getJson(`https://api.qurancdn.com/api/qdc/audio/reciters/${RECITER}/audio_files?chapter=${ch}&segments=true`, `audio-${RECITER}-${ch}.json`);
  files[ch] = r.audio_files[0];
  await download(files[ch].audio_url, path.join(MP3, `${pad(ch)}.mp3`));
  if (++done % 10 === 0) console.log(`mp3 ${done}/114`);
});

// 2. Re-encode. The image holds only the ffmpeg binary (no shell), so one run per file,
// four at a time. Written to .part first so an interrupted run is redone.
const todo = chapters.filter((ch) => !fs.existsSync(path.join(OUT, "audio", `${pad(ch)}.ogg`)));
let encoded = 0;
await pool(todo, 4, async (ch) => {
  const name = pad(ch);
  await new Promise((resolve, reject) => {
    const p = spawn("docker", ["run", "--rm",
      "-v", `${MP3}:/in:ro`, "-v", `${path.join(OUT, "audio")}:/out`, FFMPEG_IMAGE,
      "-nostdin", "-loglevel", "error", "-y", "-i", `/in/${name}.mp3`,
      "-ac", "1", "-c:a", "libopus", "-b:a", BITRATE, "-application", "audio", "-vbr", "on",
      "-f", "ogg", `/out/${name}.ogg.part`], { stdio: "inherit", env: { ...process.env, MSYS_NO_PATHCONV: "1" } });
    p.on("exit", (code) => (code === 0 ? resolve() : reject(new Error(`ffmpeg ${name}: ${code}`))));
  });
  fs.renameSync(path.join(OUT, "audio", `${name}.ogg.part`), path.join(OUT, "audio", `${name}.ogg`));
  if (++encoded % 10 === 0) console.log(`ogg ${encoded}/${todo.length}`);
});
console.log("audio encoded");

// 3. Word times: surah -> ayah -> position -> [from, to]
const verseTime = {}; // "s:a" -> [from, to]
const wordTime = {};  // "s:a:pos" -> [from, to]
for (const ch of chapters) {
  for (const v of files[ch].verse_timings) {
    verseTime[v.verse_key] = [v.timestamp_from, v.timestamp_to];
    for (const s of v.segments || []) {
      // A reciter may repeat a phrase, so a word can be read more than once: keep every reading.
      const k = `${v.verse_key}:${s[0]}`;
      if (s.length >= 3 && s[2] > s[1]) (wordTime[k] ??= []).push([s[1], s[2]]);
    }
  }
}

// 4. Lines: words per mushaf line from the page cache made by fetch-data.mjs
const lineWords = new Map(); // "p:l" -> [{key, pos, end}]
for (let p = 1; p <= 548; p++) {
  const d = JSON.parse(fs.readFileSync(path.join(CACHE, `page-${p}.json`), "utf8"));
  for (const v of d.verses) {
    for (const w of v.words) {
      if (w.page_number !== p) continue;
      const k = `${p}:${w.line_number}`;
      if (!lineWords.has(k)) lineWords.set(k, []);
      lineWords.get(k).push({ key: v.verse_key, pos: w.position, end: w.char_type_name === "end" });
    }
  }
}
const order = (a, b) => {
  const [ca, va] = a.key.split(":").map(Number), [cb, vb] = b.key.split(":").map(Number);
  return ca - cb || va - vb || a.pos - b.pos;
};

// Lines are cut in reading order. A line starts at the first reading of its first
// word that comes after the previous line ended ([cursor]), and ends at the first
// reading of its last word after that start — one pass, skipping repeats and the
// odd mis-tagged segment that sits earlier in the verse.
function startOf(w, cursor) {
  const t = wordTime[`${w.key}:${w.pos}`];
  if (t) {
    const starts = t.map((x) => x[0]).sort((a, b) => a - b);
    return starts.find((s) => s >= cursor - 300) ?? starts[0];
  }
  return w.pos === 1 ? verseTime[w.key][0] : null;
}
function endOf(w, from) {
  const t = wordTime[`${w.key}:${w.pos}`];
  if (!t) return null;
  const after = t.map((x) => x[1]).filter((e) => from == null || e > from).sort((a, b) => a - b);
  return after[0] ?? null;
}

const rows = [];
let gaps = 0;
let cursorSurah = 0;
let cursor = 0;
for (const r of fs.readFileSync(path.join(OUT, "pages.txt"), "utf8").split("\n")) {
  if (!r) continue;
  const [p, l, type] = r.split("\t");
  if (type === "W") {
    const ws = lineWords.get(`${p}:${l}`).sort(order);
    const surah = +ws[0].key.split(":")[0];
    if (surah !== cursorSurah) { cursorSurah = surah; cursor = 0; }
    let from = null, to = null;
    for (const w of ws) { from = startOf(w, cursor); if (from != null) break; }
    for (const w of ws.filter((x) => !x.end).reverse()) { to = endOf(w, from); if (to != null) break; }
    // A line that ends an ayah keeps the last sound (madd, breath), up to the ayah's end.
    if (to != null && ws.at(-1).end) to = Math.min(verseTime[ws.at(-1).key][1], to + 600);
    // Fall back to the ayah bounds when a word has no timing.
    from ??= verseTime[ws[0].key][0];
    to ??= verseTime[ws.at(-1).key][1];
    if (!(to > from)) { gaps++; continue; }
    cursor = to;
    rows.push([p, l, surah, from, to].join("\t"));
  } else if (type === "B" || type === "H") {
    // These surah files carry no separate bismillah, so a bismillah line plays al-Fatiha 1:1.
    rows.push([p, l, 1, verseTime["1:1"][0], verseTime["1:1"][1]].join("\t"));
  }
}
fs.writeFileSync(path.join(OUT, "audio_lines.tsv"), rows.join("\n") + "\n");

const verseRows = Object.entries(verseTime)
  .sort((a, b) => { const [ca, va] = a[0].split(":").map(Number), [cb, vb] = b[0].split(":").map(Number); return ca - cb || va - vb; })
  .map(([k, [f, t]]) => `${k}\t${f}\t${t}`);
if (verseRows.length !== 6236) throw new Error(`verse timings: ${verseRows.length}`);
fs.writeFileSync(path.join(OUT, "audio_verses.tsv"), verseRows.join("\n") + "\n");
console.log(`lines with audio: ${rows.length}, skipped: ${gaps}`);
