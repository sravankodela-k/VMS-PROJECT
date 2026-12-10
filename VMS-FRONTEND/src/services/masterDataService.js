
import { api } from './apiClient'

export const masterDataService = {
    list: async (category, includeInactive = false) =>
        (await api.get('/api/master-data', { params: { category, includeInactive } })).data,
    grouped: async () => (await api.get('/api/master-data/grouped')).data,
    create: async (payload) => (await api.post('/api/master-data', payload)).data,
    update: async (id, payload) => (await api.put(`/api/master-data/${id}`, payload)).data,
    remove: async (id) => (await api.delete(`/api/master-data/${id}`)).message,
}