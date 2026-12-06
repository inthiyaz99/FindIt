import { apiRequest } from './apiClient'

function qs(params) {
  const sp = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') sp.set(k, String(v))
  })
  const s = sp.toString()
  return s ? `?${s}` : ''
}

export const adminService = {
  getStats: () => apiRequest('/api/admin/stats'),
  listUsers: (params = {}) => apiRequest(`/api/admin/users${qs(params)}`),
  updateUserStatus: (id, status) =>
    apiRequest(`/api/admin/users/${id}/status`, { method: 'PATCH', body: { status } }),
  listItems: (params = {}) => apiRequest(`/api/admin/items${qs(params)}`),
  moderateItem: (id, status, moderationNote) =>
    apiRequest(`/api/admin/items/${id}/moderate`, {
      method: 'PATCH',
      body: { status, moderationNote },
    }),
  listClaims: (params = {}) => apiRequest(`/api/admin/claims${qs(params)}`),
  decideClaim: (id, status, reasonOrNote) =>
    apiRequest(`/api/admin/claims/${id}/decision`, {
      method: 'PATCH',
      body: { status, reasonOrNote },
    }),
  listReports: (params = {}) => apiRequest(`/api/admin/reports${qs(params)}`),
  resolveReport: (id, payload) =>
    apiRequest(`/api/admin/reports/${id}`, { method: 'PATCH', body: payload }),
  getAuditLogs: () => apiRequest('/api/admin/audit-logs'),
}
