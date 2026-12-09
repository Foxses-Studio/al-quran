// Vercel function: POST /api/feedback → a message in the Foxses Discord channel.
// Same rules as the nginx relay (njs/feedback.js) used on Docker/Coolify.
// The webhook URL lives only in Vercel's environment (DISCORD_WEBHOOK).

const TYPES = {
  bug:   { title: "Problem",               color: 0xB0302A },
  idea:  { title: "Suggestion",            color: 0x3E7FA6 },
  text:  { title: "Text or meaning error", color: 0xB8952E },
  other: { title: "Other",                 color: 0x6B6455 },
};

// Five messages a minute per visitor. Kept in memory, so it holds per running
// instance only — enough to stop a careless flood, not a determined attacker.
const hits = new Map();
function limited(ip) {
  const now = Date.now(), recent = (hits.get(ip) || []).filter(t => now - t < 60000);
  recent.push(now); hits.set(ip, recent);
  if (hits.size > 5000) hits.clear();
  return recent.length > 5;
}

function clean(v, max) {
  if (typeof v !== "string") return "";
  return v.replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, "").trim().slice(0, max);
}

module.exports = async (req, res) => {
  res.setHeader("Cache-Control", "no-store");
  if (req.method !== "POST") { res.setHeader("Allow", "POST"); return res.status(405).end(); }
  const hook = process.env.DISCORD_WEBHOOK || "";
  if (!/^https:\/\/(discord|discordapp)\.com\/api\/webhooks\//.test(hook)) return res.status(503).end();

  const ip = String(req.headers["x-forwarded-for"] || "").split(",")[0].trim() || "?";
  if (limited(ip)) return res.status(429).end();

  let d = req.body;
  if (typeof d === "string") { try { d = JSON.parse(d); } catch (e) { return res.status(400).end(); } }
  if (!d || typeof d !== "object" || JSON.stringify(d).length > 8192) return res.status(400).end();
  if (d.website) return res.status(204).end();   // honeypot: bots fill every field

  const type = TYPES[d.type] ? d.type : "other";
  const message = clean(d.message, 2000);
  if (message.length < 3) return res.status(422).end();
  const name = clean(d.name, 80), email = clean(d.email, 120), device = clean(d.device, 80);

  const fields = [];
  if (name) fields.push({ name: "Name", value: name, inline: true });
  if (email) fields.push({ name: "Email", value: email, inline: true });
  if (device) fields.push({ name: "Phone", value: device, inline: true });
  fields.push({ name: "Page language", value: d.lang === "bn" ? "বাংলা" : "English", inline: true });

  try {
    const r = await fetch(hook, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        username: "Al Quran feedback",
        allowed_mentions: { parse: [] },
        embeds: [{
          title: TYPES[type].title, description: message, color: TYPES[type].color, fields,
          footer: { text: "alquran.foxses.com/feedback" }, timestamp: new Date().toISOString(),
        }],
      }),
    });
    return res.status(r.status === 429 ? 429 : r.ok ? 204 : 502).end();
  } catch (e) {
    console.error("feedback:", e);
    return res.status(502).end();
  }
};
