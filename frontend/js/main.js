import { createApp } from 'vue';
import { useChat } from './store.js';
import LoginView from './components/LoginView.js';
import TopBar from './components/TopBar.js';
import FriendsPanel from './components/FriendsPanel.js';
import ConversationsPanel from './components/ConversationsPanel.js';
import ChatWindow from './components/ChatWindow.js';

const App = {
  components: { LoginView, TopBar, FriendsPanel, ConversationsPanel, ChatWindow },
  setup() {
    return { ...useChat() };
  },
  template: `
    <LoginView v-if="!me" />
    <template v-else>
      <TopBar />
      <div class="layout">
        <FriendsPanel />
        <ConversationsPanel />
        <ChatWindow />
      </div>
    </template>
  `,
};

createApp(App).mount('#app');
