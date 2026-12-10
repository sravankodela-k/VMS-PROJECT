import { api } from './apiClient'

export const notificationService = {
  mine: async (params) => (await api.get('/api/notifications/me', { params })).data,
  unreadCount: async () => (await api.get('/api/notifications/me/unread-count')).data.count,
  markRead: (id) => api.post(`/api/notifications/${id}/read`),
  markAllRead: async () => (await api.post('/api/notifications/me/read-all')).data,
}
