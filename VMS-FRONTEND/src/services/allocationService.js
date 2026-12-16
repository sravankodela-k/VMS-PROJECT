import { api } from './apiClient'

/** Module 5 - vendor allocation. Every call returns the unwrapped `data` of the API envelope. */
export const allocationService = {
    search: async (params) => (await api.get('/api/allocations', { params })).data,
    stats: async () => (await api.get('/api/allocations/stats')).data,
    get: async (id) => (await api.get(`/api/allocations/${id}`)).data,
    history: async (id) => (await api.get(`/api/allocations/${id}/history`)).data,
    eligibility: async (id) => (await api.get(`/api/allocations/${id}/eligibility`)).data,
    /** The integration contract used by candidate submission. `vendorRef` is a vendor id or "me". */
    forVendor: async (vendorRef = 'me', status) =>
        (await api.get(`/api/allocations/vendor/${vendorRef}`, { params: { status } })).data,

    accept: async (id) => (await api.post(`/api/allocations/${id}/accept`)).data,
    decline: async (id, reason) => (await api.post(`/api/allocations/${id}/decline`, { reason })).data,
    revoke: async (id, reason) => (await api.post(`/api/allocations/${id}/revoke`, { reason })).data,
    updateTerms: async (id, payload) => (await api.put(`/api/allocations/${id}/terms`, payload)).data,
    reallocate: async (id, payload) => (await api.post(`/api/allocations/${id}/reallocate`, payload)).data,

    // requirement-centred
    forRequirement: async (requirementId) => (await api.get(`/api/requirements/${requirementId}/allocations`)).data,
    suggestions: async (requirementId, includeAll = true) =>
        (await api.get(`/api/requirements/${requirementId}/vendor-suggestions`, { params: { includeAll } })).data,
    allocate: async (requirementId, payload) => (await api.post(`/api/requirements/${requirementId}/allocations`, payload)).data,

    // matching rules and the skills / locations each vendor is configured for
    rules: {
        get: async () => (await api.get('/api/allocation-rules')).data,
        update: async (payload) => (await api.put('/api/allocation-rules', payload)).data,
        vendors: async () => (await api.get('/api/allocation-rules/vendors')).data,
        saveCapabilities: async (vendorId, payload) =>
            (await api.put(`/api/allocation-rules/vendors/${vendorId}/capabilities`, payload)).data,
    },
}
