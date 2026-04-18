# frontend

A simple chat UI built with Vue 3 from a CDN - no build step, no `node_modules`.
It talks to a `chatservice` node over REST + WebSocket. ES modules are wired with
an import map (`index.html`), so the code is split into small files rather than one blob.

## Structure

```
index.html              shell + import map (maps "vue" -> the CDN ESM build)
styles.css              styles
js/
  api.js                REST client for chatservice
  format.js             pure view helpers (time, ticks, initials, avatar colour)
  store.js              shared reactive state + all REST/WebSocket logic
  main.js               app root + mount
  components/
    LoginView.js        sign-in form
    TopBar.js           "signed in as" identity badge
    FriendsPanel.js     friends list + search/add/remove + presence
    ConversationsPanel.js   the list of chats
    ChatWindow.js       history, composer, receipt ticks, typing indicator
```

> Because it uses ES modules, open it via a static server (below), not `file://`.

## Features

- **Sign in** as any `userId` (no auth) with a display name.
- **Friends** - list with live presence (online / last-seen), search, add, remove.
- **Chats** - the list of your conversations; click a friend to start/open a direct chat.
- **Chat window** - history, send, delivery/read ticks (`✓` sent, `✓✓` delivered,
  `✓✓ read`), and a live "typing…" indicator.

Everything updates in real time over the WebSocket (`message.new`, `message.delivered`,
`message.read`, `typing`, `presence`).

## Run

1. Start the infra and a chatservice node (see the root README):

   ```shell
   docker compose up -d
   cd chatservice && ../mvnw quarkus:dev      # http://localhost:8080
   ```

   Dev mode enables CORS, so the page may be served from any origin.

2. Serve this folder statically (any static server works):

   ```shell
   cd frontend && python3 -m http.server 5173
   ```

   Open http://localhost:5173 and sign in. The **Server** field defaults to
   `http://<host>:8080`; point it at any node (e.g. `http://localhost:8082` for a
   second node) to watch cross-node delivery and presence.

3. To see two people chat, open a second browser tab/window and sign in as a
   different user. Add each other as friends, click a friend, and chat.

> Loads Vue from `unpkg.com`, so the first load needs internet access.
