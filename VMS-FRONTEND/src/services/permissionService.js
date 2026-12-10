import { api } from './apiClient'

export const permissionService = {
  search: async (params) => (await api.get('/api/permissions', { params })).data,
  listAll: async () => (await api.get('/api/permissions/all')).data,
  create: async (payload) => (await api.post('/api/permissions', payload)).data,
  update: async (id, payload) => (await api.put(`/api/permissions/${id}`, payload)).data,
  remove: async (id) => (await api.delete(`/api/permissions/${id}`)).message,
}
