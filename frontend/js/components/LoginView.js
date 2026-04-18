import { useChat } from '../store.js';

export default {
  setup() {
    return { ...useChat() };
  },
  template: `
    <div class="d-flex vh-100 align-items-center justify-content-center">
      <div class="card shadow-sm" style="width: 22rem">
        <div class="card-body">
          <h1 class="h4 mb-3">chats</h1>
          <label class="form-label">Server</label>
          <input class="form-control mb-2" v-model="server" />
          <label class="form-label">User ID</label>
          <input class="form-control mb-2" v-model="userId" @keyup.enter="login" placeholder="e.g. alice" />
          <label class="form-label">Display name</label>
          <input class="form-control mb-3" v-model="displayName" @keyup.enter="login" placeholder="Alice" />
          <button class="btn btn-primary w-100" @click="login">Connect</button>
        </div>
      </div>
    </div>
  `,
};
