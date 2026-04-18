import { ref, reactive, computed, nextTick, watch } from 'vue';
import { createApi } from './api.js';

// local storage
function createStore() {
  //meh
  const server = ref(localStorage.getItem('chat.server')
    || (location.hostname ? `http://${location.hostname}:8080` : 'http://localhost:8080'));

  const userId = ref(localStorage.getItem('chat.userId') || '');
  const displayName = ref(localStorage.getItem('chat.displayName') || '');
  const me = ref(null);
  let ws = null;

  const api = createApi(() => server.value);

  // ---- state ----
  const contacts = ref([]);        // [{ contactId, displayName, visibleStatus }]
  const newContact = ref('');
  const conversations = ref([]);   // [{ id, type, name, memberIds }]
  const activeId = ref(null);
  const messages = reactive({});   // conversationId -> array of messages
  const typingFrom = reactive({}); // conversationId -> userId currently typing
  const presence = reactive({});   // userId -> { visibleStatus }
  const self = ref({ selectedStatus: 'ONLINE', visibleStatus: 'OFFLINE' });
  const draft = ref('');
  const msgsEl = ref(null);

  // higest message id, that was has seen, used to "reconnect" reload
  let cursor = 0;
  const cursorKey = () => `chat.cursor.${me.value.id}`;
  function advanceCursor(messageId) {
    if (typeof messageId === 'number' && messageId > cursor) {
      cursor = messageId;
      localStorage.setItem(cursorKey(), String(cursor));
    }
  }

  async function login() {
    if (!userId.value.trim()) return;
    me.value = { id: userId.value.trim(), displayName: displayName.value.trim() || userId.value.trim() };


    cursor = Number(localStorage.getItem(`chat.cursor.${me.value.id}`) || 0);

    //create/get user
    await api.upsertUser(me.value.id, me.value.displayName);
    localStorage.setItem('chat.server', server.value);
    localStorage.setItem('chat.userId', me.value.id);
    localStorage.setItem('chat.displayName', me.value.displayName);
    connectWs();
    await Promise.all([loadContacts(), loadConversations()]);
  }

  function logout() {
    if (ws) { ws.close(); ws = null; }
    me.value = null;
    contacts.value = []; conversations.value = []; activeId.value = null;
  }

  // ---- websocket ----
  function connectWs() {
    const wsUrl = server.value.replace(/^http/, 'ws') + '/chat/' + encodeURIComponent(me.value.id);
    ws = new WebSocket(wsUrl);
    ws.onopen = () => sendCmd({ type: 'sync', after: cursor }); // catch up on missed messages
    ws.onmessage = (ev) => handleEvent(JSON.parse(ev.data));
    ws.onclose = () => { if (me.value) setTimeout(connectWs, 1500); }; // simple reconnect
  }
  const sendCmd = (obj) => { if (ws && ws.readyState === 1) ws.send(JSON.stringify(obj)); };

  function handleEvent(e) {
    switch (e.type) {
      case 'message.new': return onMessageNew(e);
      case 'message.ack': return onAck(e);
      case 'message.delivered': return updateStatus(e, 'delivered');
      case 'message.read': return updateStatus(e, 'read');
      case 'presence.snapshot': return onSnapshot(e);
      case 'friend.presence.changed': return onFriendPresence(e);
      case 'self.presence.changed': return onSelfPresence(e);
      case 'contact.added': return onContactAdded(e);
      case 'contact.removed': return onContactRemoved(e);
      case 'typing': return onTyping(e);
      case 'error': return console.warn('server error:', e.error);
    }
  }

  const bucket = (cid) => (messages[cid] || (messages[cid] = []));

  // Keep messages ordered by messageId (live delivery order isn't guaranteed).
  // Optimistic 'sending' messages have no id yet, so they sort last until their ack.
  function insertOrdered(list, msg) {
    const key = (m) => (m.messageId ?? Number.MAX_SAFE_INTEGER);
    let i = list.length;
    while (i > 0 && key(list[i - 1]) > key(msg)) i--;
    list.splice(i, 0, msg);
  }

  async function onMessageNew(e) {
    advanceCursor(e.messageId);
    if (!conversations.value.some(c => c.id === e.conversationId)) await loadConversations();
    const list = bucket(e.conversationId);
    if (!list.some(m => m.messageId === e.messageId)) {
      insertOrdered(list, { messageId: e.messageId, senderId: e.senderId, content: e.content, sentAt: e.sentAt, status: 'read' });
    }
    if (e.conversationId === activeId.value) {
      scrollSoon();
      if (e.senderId !== me.value.id) sendCmd({ type: 'message.read', conversationId: e.conversationId, messageId: e.messageId });
    }
  }

  function onAck(e) {
    advanceCursor(e.messageId);
    const pending = bucket(e.conversationId).find(m => m.clientMsgId === e.clientMsgId);
    if (pending) { pending.messageId = e.messageId; pending.sentAt = e.sentAt; pending.status = 'sent'; }
  }

  const RANK = { sending: 0, sent: 1, delivered: 2, read: 3 };
  function updateStatus(e, status) {
    const m = (messages[e.conversationId] || []).find(x => x.messageId === e.messageId);
    if (m && m.senderId === me.value.id && (RANK[status] ?? 0) >= (RANK[m.status] ?? 0)) m.status = status;
  }

  // Apply a friend's visible status (last event wins; a connect snapshot repairs any miss).
  function applyFriend(userId, visibleStatus) {
    presence[userId] = { visibleStatus };
  }

  function onSnapshot(e) {
    if (e.self) self.value = { ...e.self };
    (e.friends || []).forEach(f => applyFriend(f.userId, f.visibleStatus));
  }

  function onFriendPresence(e) {
    applyFriend(e.userId, e.visibleStatus);
  }

  function onSelfPresence(e) {
    self.value = { selectedStatus: e.selectedStatus, visibleStatus: e.visibleStatus };
  }

  // user added by someoneelse
  function onContactAdded() {
    loadContacts();
  }

  function onContactRemoved(e) {
    contacts.value = contacts.value.filter(c => c.contactId !== e.userId);
  }

  const typingTimers = {};

  function onTyping(e) {
    if (e.userId === me.value.id) return;
    typingFrom[e.conversationId] = e.state === 'started' ? e.userId : null;
    clearTimeout(typingTimers[e.conversationId]);
    if (e.state === 'started') typingTimers[e.conversationId] = setTimeout(() => { typingFrom[e.conversationId] = null; }, 5000);
  }


  async function loadContacts() {
    contacts.value = await api.listContacts(me.value.id);
    contacts.value.forEach(c => applyFriend(c.contactId, c.visibleStatus));
  }

  function statusOf(userId) {
    return presence[userId]?.visibleStatus || 'OFFLINE';
  }

  function changeStatus(status) {
    sendCmd({ type: 'status.change', status });
  }
  async function addContact() {
    const id = newContact.value.trim();
    if (!id) return;
    await api.addContact(me.value.id, id);
    newContact.value = '';
    await loadContacts();
  }
  async function removeContact(contactId) {
    await api.removeContact(me.value.id, contactId);
    await loadContacts();
  }

  // ---- conversations ----
  async function loadConversations() {
    conversations.value = await api.listConversations(me.value.id);
  }

  async function openDirect(contactId) {
    const conv = await api.createConversation({ type: 'DIRECT', memberIds: [me.value.id, contactId] });
    if (!conversations.value.some(c => c.id === conv.id)) conversations.value.unshift(conv);
    await openConversation(conv.id);
  }

  // The creator is always a member, so they can see and send to the group.
  async function createGroup(name, memberIds) {
    const members = Array.from(new Set([me.value.id, ...memberIds]));
    const conv = await api.createConversation({
      type: 'GROUP', name: (name || '').trim() || 'Group', memberIds: members,
    });
    if (!conversations.value.some(c => c.id === conv.id)) conversations.value.unshift(conv);
    await openConversation(conv.id);
  }

  async function openConversation(id) {
    activeId.value = id;
    typingFrom[id] = null;
    const history = await api.history(id);
    messages[id] = history.map(m => ({
      messageId: m.messageId, senderId: m.senderId, content: m.content, sentAt: m.sentAt,
      status: m.senderId === me.value.id ? (m.read ? 'read' : m.delivered ? 'delivered' : 'sent') : 'read',
    }));
    messages[id].filter(m => m.senderId !== me.value.id).forEach(m =>
      sendCmd({ type: 'message.read', conversationId: id, messageId: m.messageId }));
    scrollSoon();
  }

  // ---- sending / typing ----
  function send() {
    const content = draft.value.trim();
    if (!content || !activeId.value) return;
    const clientMsgId = crypto.randomUUID();
    bucket(activeId.value).push({ clientMsgId, senderId: me.value.id, content, sentAt: new Date().toISOString(), status: 'sending' });
    sendCmd({ type: 'message.send', conversationId: activeId.value, content, clientMsgId });
    sendCmd({ type: 'typing', conversationId: activeId.value, state: 'stopped' });
    draft.value = '';
    amTyping = false;
    scrollSoon();
  }

  let amTyping = false, stopTypingTimer = null;
  function onInput() {
    if (!activeId.value) return;
    if (!amTyping) { amTyping = true; sendCmd({ type: 'typing', conversationId: activeId.value, state: 'started' }); }
    clearTimeout(stopTypingTimer);
    stopTypingTimer = setTimeout(() => {
      amTyping = false; sendCmd({ type: 'typing', conversationId: activeId.value, state: 'stopped' });
    }, 2000);
  }

  // ---- state-dependent view helpers ----
  const activeConversation = computed(() => conversations.value.find(c => c.id === activeId.value) || null);
  const activeMessages = computed(() => (activeId.value && messages[activeId.value]) || []);

  function convTitle(c) {
    if (!c) return '';
    if (c.type === 'GROUP') return c.name || 'Group';
    const other = (c.memberIds || []).find(id => id !== me.value.id) || '?';
    const contact = contacts.value.find(ct => ct.contactId === other);
    return (contact && contact.displayName) || other;
  }
  function senderName(id) {
    if (id === me.value.id) return 'You';
    const c = contacts.value.find(ct => ct.contactId === id);
    return (c && c.displayName) || id;
  }
  function scrollSoon() { nextTick(() => { const el = msgsEl.value; if (el) el.scrollTop = el.scrollHeight; }); }

  // label the browser tab with the current user (handy with several tabs open)
  watch(me, (u) => { document.title = u ? `${u.id} · chats` : 'chats'; }, { immediate: true });

  return {
    server, userId, displayName, me, login, logout,
    contacts, newContact, addContact, removeContact, openDirect,
    presence, self, statusOf, changeStatus,
    conversations, activeId, activeConversation, openConversation, convTitle, createGroup,
    messages, activeMessages, senderName, typingFrom,
    draft, send, onInput, msgsEl,
  };
}

const store = createStore();
export const useChat = () => store;
