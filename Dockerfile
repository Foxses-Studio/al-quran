# alquran.foxses.com — the static site behind nginx. Coolify builds this (base directory /website).
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY index.html 404.html favicon.png /usr/share/nginx/html/
COPY bn /usr/share/nginx/html/bn
COPY privacy /usr/share/nginx/html/privacy
COPY terms /usr/share/nginx/html/terms
COPY credits /usr/share/nginx/html/credits
COPY assets /usr/share/nginx/html/assets
HEALTHCHECK --interval=10s --timeout=3s --start-period=5s --retries=3 CMD wget -qO- http://127.0.0.1/nginx-health >/dev/null || exit 1
