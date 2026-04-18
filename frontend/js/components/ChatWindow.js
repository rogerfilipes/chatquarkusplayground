import { useChat } from '../store.js';
import { time, tick } from '../format.js';

export default {
  setup() {
    return { ...useChat(), time, tick };
  },
  template: `
    <div class="panel border-end-0">
      <template v-if="activeConversation">
        <div class="p-3 border-bottom">
          <strong>{{ convTitle(activeConversation) }}</strong>
          <span class="text-secondary small">· {{ activeConversation.type === 'GROUP' ? (activeConversation.memberIds.length + ' members') : 'direct' }}</span>
        </div>

        <div class="messages p-3" ref="msgsEl">
          <div v-for="m in activeMessages" :key="m.messageId || m.clientMsgId"
               class="bubble" :class="m.senderId === me.id ? 'mine bg-primary text-white' : 'bg-body-secondary'">
            <div v-if="activeConversation.type === 'GROUP' && m.senderId !== me.id" class="small text-secondary">{{ senderName(m.senderId) }}</div>
            <div>{{ m.content }}</div>
            <div class="small text-end opacity-75">{{ time(m.sentAt) }}<template v-if="m.senderId === me.id"> · {{ tick(m.status) }}</template></div>
          </div>
        </div>

        <div class="px-3 text-secondary small fst-italic" style="height: 1.3rem">
          {{ typingFrom[activeId] ? (senderName(typingFrom[activeId]) + ' is typing…') : '' }}
        </div>

        <div class="input-group p-3 border-top">
          <input class="form-control" v-model="draft" @input="onInput" @keyup.enter="send" placeholder="Type a message…" />
          <button class="btn btn-primary" @click="send">Send</button>
        </div>
      </template>

      <div v-else class="d-flex flex-grow-1 align-items-center justify-content-center text-secondary">
        Select a chat to begin.
      </div>
    </div>
  `,
};
