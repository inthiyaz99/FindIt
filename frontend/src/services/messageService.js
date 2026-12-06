import { apiRequest } from './apiClient'

export const messageService = {
  startOrGetConversation: (itemId, initialMessage) =>
    apiRequest('/api/conversations', {
      method: 'POST',
      body: { itemId, initialMessage: initialMessage || null },
    }),

  listConversations: () => apiRequest('/api/conversations'),

  getConversationMessages: (conversationId) =>
    apiRequest(`/api/conversations/${conversationId}/messages`),

  sendMessage: (conversationId, content) =>
    apiRequest(`/api/conversations/${conversationId}/messages`, {
      method: 'POST',
      body: { content },
    }),

  getUnreadCount: () => apiRequest('/api/conversations/unread-count'),
}
