import { ref } from 'vue';
import { useChat } from '../store.js';

export default {
  setup() {
    const store = useChat();

    // Local UI state for the "new group" form
    const creating = ref(false);
    const groupName = ref('');
    const picked = ref([]);

    function toggleForm() {
      creating.value = !creating.value;
      groupName.value = '';
      picked.value = [];
    }
    async function submit() {
      if (!groupName.value.trim() || picked.value.length < 1) return;
      await store.createGroup(groupName.value, picked.value);
      toggleForm();
    }

    return { ...store, creating, groupName, picked, toggleForm, submit };
  },
  template: `
    <div class="panel">
      <div class="d-flex align-items-center justify-content-between p-2">
        <span class="text-secondary text-uppercase small fw-semibold">Chats</span>
        <button class="btn btn-link btn-sm p-0" @click="toggleForm">{{ creating ? 'Cancel' : '+ New group' }}</button>
      </div>

      <div v-if="creating" class="p-2 border-top">
        <input class="form-control form-control-sm mb-2" v-model="groupName" placeholder="Group name" @keyup.enter="submit" />
        <div class="border rounded p-2 mb-2" style="max-height: 40vh; overflow-y: auto">
          <div v-for="c in contacts" :key="c.contactId" class="form-check">
            <input class="form-check-input" type="checkbox" :id="'g-' + c.contactId" :value="c.contactId" v-model="picked" />
            <label class="form-check-label" :for="'g-' + c.contactId">{{ c.displayName || c.contactId }}</label>
          </div>
          <div v-if="!contacts.length" class="text-secondary small">Add friends first to put them in a group.</div>
        </div>
        <button class="btn btn-primary btn-sm w-100" :disabled="!groupName.trim() || !picked.length" @click="submit">
          Create group ({{ picked.length }})
        </button>
      </div>

      <div v-else class="panel-scroll list-group list-group-flush">
        <button v-for="c in conversations" :key="c.id"
                class="list-group-item list-group-item-action"
                :class="{ active: c.id === activeId }" @click="openConversation(c.id)">
          {{ convTitle(c) }}
        </button>
        <div v-if="!conversations.length" class="text-secondary small p-3">Pick a friend to start chatting.</div>
      </div>
    </div>
  `,
};
