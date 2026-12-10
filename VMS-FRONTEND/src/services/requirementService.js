import { api } from './apiClient'

export const requirementService = {
    search: async (params) => (await api.get('/api/requirements', { params })).data,
    stats: async () => (await api.get('/api/requirements/stats')).data,
    get: async (id) => (await api.get(`/api/requirements/${id}`)).data,
    create: async (payload) => (await api.post('/api/requirements', payload)).data,
    update: async (id, payload) => (await api.put(`/api/requirements/${id}`, payload)).data,
    submit: async (id) => (await api.post(`/api/requirements/${id}/submit`)).data,
    approve: async (id, comments) => (await api.post(`/api/requirements/${id}/approve`, { comments })).data,
    reject: async (id, comments) => (await api.post(`/api/requirements/${id}/reject`, { comments })).data,
    hold: async (id, reason) => (await api.post(`/api/requirements/${id}/hold`, { reason })).data,
    reopen: async (id, comments) => (await api.post(`/api/requirements/${id}/reopen`, { comments })).data,
    close: async (id, reason) => (await api.post(`/api/requirements/${id}/close`, { reason })).data,
    approvals: async (id) => (await api.get(`/api/requirements/${id}/approvals`)).data,
    history: async (id) => (await api.get(`/api/requirements/${id}/history`)).data,
    attachments: {
        list: async (id) => (await api.get(`/api/requirements/${id}/attachments`)).data,
        upload: async (id, file, documentType = 'JOB_DESCRIPTION', description = '') => {
            const form = new FormData()
            form.append('file', file)
            if (documentType) form.append('documentType', documentType)
            if (description) form.append('description', description)
            return (await api.post(`/api/requirements/${id}/attachments`, form)).data
        },
        download: async (id, docId) => api.get(`/api/requirements/${id}/attachments/${docId}/download`, { blob: true }),
        remove: async (id, docId) => (await api.delete(`/api/requirements/${id}/attachments/${docId}`)).message,
    },
}