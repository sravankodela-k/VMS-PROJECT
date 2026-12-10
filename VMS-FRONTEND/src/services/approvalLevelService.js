import { api } from './apiClient'

export const approvalLevelService = {
    listDefault: async () => (await api.get('/api/approval-levels/default')).data,
    listForClient: async (clientId) => (await api.get(`/api/approval-levels/client/${clientId}`)).data,
    effective: async (clientId) => (await api.get('/api/approval-levels/effective', { params: clientId ? { clientId } : {} })).data,
    saveWorkflow: async (payload) => (await api.put('/api/approval-levels', payload)).data,
    resetClient: async (clientId) => (await api.delete(`/api/approval-levels/client/${clientId}`)).message,
}