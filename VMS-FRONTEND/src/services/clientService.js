import { api } from './apiClient'

/** Everything a company-scoped screen needs. ref = "me" (a client user) or a numeric client id (VMS staff). */
export function clientScope(ref) {
  const base = `/api/clients/${ref}`
  return {
    get: async () => (await api.get(base)).data,
    update: async (payload) => (await api.put(base, payload)).data,
    resubmit: async () => (await api.post(`${base}/resubmit`)).data,
    history: async () => (await api.get(`${base}/status-history`)).data,
    billing: async () => (await api.get(`${base}/billing`)).data,
    saveBilling: async (payload) => (await api.put(`${base}/billing`, payload)).data,
    documents: {
      list: async () => (await api.get(`${base}/documents`)).data,
      upload: async (file, documentType) => {
        const form = new FormData()
        form.append('file', file)
        form.append('documentType', documentType)
        return (await api.post(`${base}/documents`, form)).data
      },
      remove: async (id) => (await api.delete(`${base}/documents/${id}`)).message,
      review: async (id, status, remark) => (await api.patch(`${base}/documents/${id}/review`, { status, remark })).data,
      download: async (id) => api.get(`${base}/documents/${id}/download`, { blob: true }),
    },
    contacts: {
      list: async () => (await api.get(`${base}/contacts`)).data,
      create: async (payload) => (await api.post(`${base}/contacts`, payload)).data,
      update: async (id, payload) => (await api.put(`${base}/contacts/${id}`, payload)).data,
      remove: async (id) => (await api.delete(`${base}/contacts/${id}`)).message,
    },
    users: {
      list: async () => (await api.get(`${base}/users`)).data,
      create: async (payload) => (await api.post(`${base}/users`, payload)).data,
      update: async (id, payload) => (await api.put(`${base}/users/${id}`, payload)).data,
      changeStatus: async (id, status) => (await api.patch(`${base}/users/${id}/status`, { status })).data,
      resetPassword: async (id, newPassword) => (await api.post(`${base}/users/${id}/reset-password`, { newPassword })).message,
    },
  }
}

export const clientService = {
  registrationConfig: async () => (await api.get('/api/clients/registration-config', { auth: false })).data,
  register: async (formData) => api.post('/api/clients/register', formData, { auth: false }),
  search: async (params) => (await api.get('/api/clients', { params })).data,
  approve: async (id) => (await api.post(`/api/clients/${id}/approve`)).data,
  reject: async (id, reason) => (await api.post(`/api/clients/${id}/reject`, { reason })).data,
  suspend: async (id, reason) => (await api.post(`/api/clients/${id}/suspend`, { reason })).data,
  activate: async (id) => (await api.post(`/api/clients/${id}/activate`)).data,
}

/** Saves a downloaded blob as a file in the browser. */
export function saveBlob(blob, filename) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename || 'document'
  document.body.appendChild(link)
  link.click()
  link.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}
