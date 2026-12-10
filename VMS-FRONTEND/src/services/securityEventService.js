import { api } from './apiClient'

export const securityEventService = {
  mine: async (params) => (await api.get('/api/login-history/me', { params })).data,
  search: async (params) => (await api.get('/api/login-history', { params })).data,
}
