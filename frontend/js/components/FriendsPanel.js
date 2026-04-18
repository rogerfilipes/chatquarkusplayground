import { useChat } from '../store.js';
import { statusColor, statusLabel } from '../format.js';

export default {
  setup() {
    return { ...useChat(), statusColor, statusLabel };
  },
  template: `
    <div class="panel">
      <div class="p-2">
        <div class="text-secondary text-uppercase small fw-semibold px-1 mb-1">Friends</div>
        <div class="input-group input-group-sm">
          <input class="form-control" v-model="newContact" @keyup.enter="addContact" placeholder="Add by user id" />
          <button class="btn btn-primary" @click="addContact">Add</button>
        </div>
      </div>
      <div class="panel-scroll list-group list-group-flush">
        <button v-for="c in contacts" :key="c.contactId"
                class="list-group-item list-group-item-action d-flex align-items-center gap-2"
                @click="openDirect(c.contactId)">
          <span class="dot" :class="'bg-' + statusColor(statusOf(c.contactId))"></span>
          <span class="flex-grow-1 text-truncate text-start">
            {{ c.displayName || c.contactId }}
            <span class="d-block text-secondary small">{{ statusLabel(statusOf(c.contactId)) }}</span>
          </span>
          <span class="text-secondary" @click.stop="removeContact(c.contactId)" title="Remove">✕</span>
        </button>
      </div>
    </div>
  `,
};
