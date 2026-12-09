// POST /api/feedback → a message in the Foxses Discord channel.
// The webhook URL lives only in the server environment (DISCORD_WEBHOOK); the page
// never sees it. Input is checked and trimmed here, and mentions are switched off,
// so the form cannot be used to ping or flood the channel with anything but text.

const TYPES = {
  bug:   { title: "Problem",                 color: 0xB0302A },
  idea:  { title: "Suggestion",              color: 0x0F5C34 },
  text:  { title: "Text or meaning error",   color: 0xB8952E },
  other: { title: "Other",                   color: 0x6B6455 },
};

// Printable text only, at most `max` characters.
function clean(v, max) {
  if (typeof v !== "string") return "";
  return v.replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, "").trim().slice(0, max);
}

async function send(r) {
  if (r.method !== "POST") { r.headersOut["Allow"] = "POST"; return r.return(405); }
  const hook = r.variables.discord_webhook || "";
  if (!/^https:\/\/(discord|discordapp)\.com\/api\/webhooks\//.test(hook)) return r.return(503);

  let d;
  try { d = JSON.parse(r.requestText || ""); } catch (e) { return r.return(400); }
  if (!d || typeof d !== "object") return r.return(400);
  if (d.website) return r.return(204);            // honeypot: bots fill every field

  const type = TYPES[d.type] ? d.type : "other";
  const message = clean(d.message, 2000);
  if (message.length < 3) return r.return(422);
  const name = clean(d.name, 80), email = clean(d.email, 120), device = clean(d.device, 80);
  const lang = d.lang === "bn" ? "বাংলা" : "English";

  const fields = [];
  if (name) fields.push({ name: "Name", value: name, inline: true });
  if (email) fields.push({ name: "Email", value: email, inline: true });
  if (device) fields.push({ name: "Phone", value: device, inline: true });
  fields.push({ name: "Page language", value: lang, inline: true });

  const body = JSON.stringify({
    username: "Al Quran feedback",
    allowed_mentions: { parse: [] },
    embeds: [{
      title: TYPES[type].title,
      description: message,
      color: TYPES[type].color,
      fields: fields,
      footer: { text: "alquran.foxses.com/feedback" },
      timestamp: new Date().toISOString(),
    }],
  });

  try {
    const res = await ngx.fetch(hook, { method: "POST", headers: { "Content-Type": "application/json" }, body: body });
    if (res.status === 429) return r.return(429);
    return r.return(res.status < 300 ? 204 : 502);
  } catch (e) {
    r.error("feedback: " + e);
    return r.return(502);
  }
}

export default { send };
