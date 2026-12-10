import { api } from './apiClient'

export const authService = {
  login: async (email, password) => (await api.post('/api/auth/login', { email, password }, { auth: false })).data,
  verifyOtp: async (challengeId, otp) => (await api.post('/api/auth/verify-otp', { challengeId, otp }, { auth: false })).data,
  logout: () => api.post('/api/auth/logout'),
  forgotPassword: async (email) => (await api.post('/api/auth/forgot-password', { email }, { auth: false })).message,
  resetPassword: async (token, newPassword) => (await api.post('/api/auth/reset-password', { token, newPassword }, { auth: false })).message,
  changePassword: async (currentPassword, newPassword) => (await api.post('/api/auth/change-password', { currentPassword, newPassword })).message,
  me: async () => (await api.get('/api/auth/me')).data,
  updateProfile: async (fullName, phone) => (await api.put('/api/auth/me', { fullName, phone })).data,
}
