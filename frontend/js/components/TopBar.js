import { useChat } from '../store.js';
import { initials, avatarColor, statusColor } from '../format.js';

export default {
  setup() {
    return { ...useChat(), initials, avatarColor, statusColor };
  },
  template: `
    <nav class="navbar border-bottom px-3 py-2 d-flex justify-content-between">
      <div class="d-flex align-items-center gap-2">
        <span class="avatar position-relative" :style="{ background: avatarColor(me.id) }">
          {{ initials(me.displayName) }}
          <span class="dot position-absolute bottom-0 end-0 border border-2 border-body"
                :class="'bg-' + statusColor(self.visibleStatus)"></span>
        </span>
        <div>
          <div class="small text-secondary">Signed in as</div>
          <div><strong>{{ me.displayName }}</strong> <span class="text-secondary">@{{ me.id }}</span></div>
        </div>
      </div>
      <div class="d-flex align-items-center gap-2">
        <select class="form-select form-select-sm" style="width: auto"
                :value="self.selectedStatus" @change="changeStatus($event.target.value)">
          <option value="ONLINE">🟢 Online</option>
          <option value="AWAY">🟡 Away</option>
          <option value="BUSY">🔴 Busy</option>
          <option value="INVISIBLE">⚫ Invisible</option>
        </select>
        <button class="btn btn-outline-secondary btn-sm" @click="logout">Sign out</button>
      </div>
    </nav>
  `,
};
