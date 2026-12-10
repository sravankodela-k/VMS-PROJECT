import { api } from './apiClient'

export const roleService = {
  list: async () => (await api.get('/api/roles')).data,
  create: async (payload) => (await api.post('/api/roles', payload)).data,
  update: async (id, payload) => (await api.put(`/api/roles/${id}`, payload)).data,
  remove: async (id) => (await api.delete(`/api/roles/${id}`)).message,
  assignPermissions: async (id, permissionIds) => (await api.put(`/api/roles/${id}/permissions`, { permissionIds })).data,
}
