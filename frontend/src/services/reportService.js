import { apiRequest } from './apiClient'

export const reportService = {
  submitReport: (payload) =>
    apiRequest('/api/reports', { method: 'POST', body: payload }),
}
