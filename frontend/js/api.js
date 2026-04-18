
export function createApi(getServer) {

  const u = (s) => encodeURIComponent(s);

  const req = (path, opts) => fetch(getServer() + path, {
    headers: { 'Content-Type': 'application/json' }, ...opts,
  });

  const json = (path, opts) => req(path, opts).then(r => r.json());

  return {
    upsertUser: (id, displayName) => req('/users', { method: 'POST', body: JSON.stringify({ id, displayName }) }),

    listContacts: (userId, search) => json(`/users/${u(userId)}/contacts` + (search ? `?search=${u(search)}` : '')),

    addContact: (userId, contactId) => req(`/users/${u(userId)}/contacts`, { method: 'POST', body: JSON.stringify({ contactId }) }),


    removeContact: (userId, contactId) =>
      req(`/users/${u(userId)}/contacts/${u(contactId)}`, { method: 'DELETE' }),


    listConversations: (userId) => json(`/users/${u(userId)}/conversations`),


    createConversation: (body) =>
      json('/conversations', { method: 'POST', body: JSON.stringify(body) }),

    history: (conversationId) => json(`/conversations/${conversationId}/messages`),
  };
}
