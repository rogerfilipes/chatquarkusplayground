# Static Vue 3 UI (CDN import map, no build step) served by nginx.
# The browser loads Vue from unpkg.com, so the page needs internet access on first load.
FROM nginx:1.27-alpine
COPY index.html styles.css /usr/share/nginx/html/
COPY js/ /usr/share/nginx/html/js/
# COPY preserves the source files' restrictive perms; nginx's worker runs as the
# unprivileged `nginx` user, so make the assets world-readable (a+rX: read for
# files, traverse for dirs) or every request 403s.
RUN chmod -R a+rX /usr/share/nginx/html
# nginx listens on :80; compose maps it to a host port.
EXPOSE 80
