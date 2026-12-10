import { api } from './apiClient'

export const userService = {
  search: async (params) => (await api.get('/api/users', { params })).data,
  get: async (id) => (await api.get(`/api/users/${id}`)).data,
  create: async (payload) => (await api.post('/api/users', payload)).data,
  update: async (id, payload) => (await api.put(`/api/users/${id}`, payload)).data,
  changeStatus: async (id, status) => (await api.patch(`/api/users/${id}/status`, { status })).data,
  unlock: async (id) => (await api.post(`/api/users/${id}/unlock`)).data,
  resetPassword: async (id, newPassword) => (await api.post(`/api/users/${id}/reset-password`, { newPassword })).message,
}
