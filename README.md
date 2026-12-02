# alquran.foxses.com

The Al Quran app's website: home (English `/`, Bangla `/bn/`), privacy policy
(`/privacy/`, the Google Play privacy URL) and terms of use (`/terms/`). Plain
HTML and CSS behind nginx, no JavaScript, no cookies, no analytics.

| File | What |
|---|---|
| `index.html`, `bn/index.html` | **Generated** by `node tools/build-site.mjs` — edit the script, not these files. Its Quran text comes from the app's assets, never typed by hand |
| `privacy/`, `terms/`, `404.html` | Hand-written, bilingual |
| `assets/site.css` | Styles: the app's paper, frame blue, lozenge band, ruled lines, red ribbon |
| `assets/img/page-209.webp`, `page-210.webp` | Pages 209 and 210 drawn by the app's page renderer — the hero shows them as an open mushaf (209 right, 210 left) |
| `assets/fonts/indopak.ttf` | The app's IndoPak Nastaleeq font, for the Arabic |
| `Dockerfile`, `nginx.conf` | nginx 1.27-alpine, health check at `/nginx-health` |

## Deploy on Coolify

1. Put the `quran` project in a Git repository (GitHub, private is fine). The root
   `.gitignore` already keeps out `keystore/`, `dist/` and `tools/.cache/`.
2. Coolify → **+ New → Private Repository** → this repo, branch `main`.
   - Build pack: **Dockerfile**
   - Base directory: **`/website`**
   - Port: **80**
   - Domain: **`https://alquran.foxses.com`**
3. DNS for foxses.com: add an **A record** `alquran` → the Coolify server's IP
   (the same IP the other Foxses sites use). If the DNS is on Cloudflare with the
   proxy on, set SSL/TLS to **Full**.
4. Deploy. Coolify gets the HTTPS certificate itself.
5. Check: `https://alquran.foxses.com/privacy/` opens → use it as the **Privacy
   policy URL** in Google Play Console.

## When the app is live on Google Play

In `tools/build-site.mjs` set `LIVE_ON_PLAY = true`, run `node tools/build-site.mjs`,
commit and push. The "Coming soon" box becomes the Google Play link.
