# alquran.foxses.com — the static site behind nginx. Coolify builds this (base directory /website).
# Environment: DISCORD_WEBHOOK = the Discord webhook URL that receives the feedback form.
FROM nginx:1.27-alpine
# njs runs the feedback relay; its module ships with the image but is not loaded by default.
RUN sed -i '1i load_module modules/ngx_http_js_module.so;' /etc/nginx/nginx.conf && rm /etc/nginx/conf.d/default.conf
# Empty by default so the template always resolves; the form answers "not set up" until it is set.
ENV DISCORD_WEBHOOK=""
COPY nginx.conf /etc/nginx/templates/default.conf.template
COPY njs /etc/nginx/njs
COPY index.html 404.html favicon.png /usr/share/nginx/html/
COPY bn /usr/share/nginx/html/bn
COPY privacy /usr/share/nginx/html/privacy
COPY terms /usr/share/nginx/html/terms
COPY credits /usr/share/nginx/html/credits
COPY feedback /usr/share/nginx/html/feedback
COPY assets /usr/share/nginx/html/assets
HEALTHCHECK --interval=10s --timeout=3s --start-period=5s --retries=3 CMD wget -qO- http://127.0.0.1/nginx-health >/dev/null || exit 1
