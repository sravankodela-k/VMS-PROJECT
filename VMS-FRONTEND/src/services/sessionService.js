import { api } from './apiClient'

export const sessionService = {
  mine: async () => (await api.get('/api/sessions/me')).data,
  revokeMine: async (sessionId) => (await api.delete(`/api/sessions/me/${sessionId}`)).message,
  revokeMyOthers: async () => (await api.delete('/api/sessions/me/others')).data,
  forUser: async (userId) => (await api.get(`/api/sessions/user/${userId}`)).data,
  revokeForUser: async (userId, sessionId) => (await api.delete(`/api/sessions/user/${userId}/${sessionId}`)).message,
  revokeAllForUser: async (userId) => (await api.delete(`/api/sessions/user/${userId}`)).data,
}
