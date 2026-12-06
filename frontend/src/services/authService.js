import { apiRequest } from './apiClient'

export const authService = {
  register: (payload) =>
    apiRequest('/api/auth/register', { method: 'POST', body: payload }),

  login: (payload) =>
    apiRequest('/api/auth/login', { method: 'POST', body: payload }),

  getMe: () => apiRequest('/api/users/me'),

  updateProfile: (payload) =>
    apiRequest('/api/users/me', { method: 'PUT', body: payload }),

  uploadAvatar: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiRequest('/api/users/me/avatar', {
      method: 'POST',
      body: formData,
      isFormData: true,
    })
  },

  changePassword: (payload) =>
    apiRequest('/api/users/me/password', { method: 'PUT', body: payload }),

  getDashboardSummary: () => apiRequest('/api/users/me/dashboard'),
}
