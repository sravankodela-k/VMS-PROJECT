import { api } from './apiClient'

/** Everything an agency-scoped screen needs. ref = "me" (a vendor user) or a numeric vendor id (VMS staff). */
export function vendorScope(ref) {
  const base = `/api/vendors/${ref}`
  return {
    get: async () => (await api.get(base)).data,
    update: async (payload) => (await api.put(base, payload)).data,
    resubmit: async () => (await api.post(`${base}/resubmit`)).data,
    history: async () => (await api.get(`${base}/status-history`)).data,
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
    bank: {
      get: async () => (await api.get(`${base}/bank-details`)).data,
      save: async (payload) => (await api.put(`${base}/bank-details`, payload)).data,
      reveal: async () => (await api.get(`${base}/bank-details/reveal`)).data,
    },
    agreements: {
      list: async () => (await api.get(`${base}/agreements`)).data,
      create: async (payload) => (await api.post(`${base}/agreements`, payload)).data,
      update: async (id, payload) => (await api.put(`${base}/agreements/${id}`, payload)).data,
      terminate: async (id, reason) => (await api.post(`${base}/agreements/${id}/terminate`, { reason })).data,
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

export const vendorService = {
  registrationConfig: async () => (await api.get('/api/vendors/registration-config', { auth: false })).data,
  register: async (formData) => api.post('/api/vendors/register', formData, { auth: false }),
  search: async (params) => (await api.get('/api/vendors', { params })).data,
  approved: async (params) => (await api.get('/api/vendors/approved', { params })).data,
  approve: async (id, tier) => (await api.post(`/api/vendors/${id}/approve`, { tier })).data,
  reject: async (id, reason) => (await api.post(`/api/vendors/${id}/reject`, { reason })).data,
  suspend: async (id, reason) => (await api.post(`/api/vendors/${id}/suspend`, { reason })).data,
  activate: async (id) => (await api.post(`/api/vendors/${id}/activate`)).data,
  blacklist: async (id, reason) => (await api.post(`/api/vendors/${id}/blacklist`, { reason })).data,
  liftBlacklist: async (id, reason) => (await api.post(`/api/vendors/${id}/lift-blacklist`, { reason })).data,
  changeTier: async (id, tier, reason) => (await api.post(`/api/vendors/${id}/tier`, { tier, reason })).data,
}
