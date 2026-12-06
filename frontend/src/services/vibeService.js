import { apiRequest } from './apiClient'

function qs(params) {
  const sp = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') sp.set(k, String(v))
  })
  const s = sp.toString()
  return s ? `?${s}` : ''
}

export const vibeService = {
  browseProfiles: (params = {}) => apiRequest(`/api/vibes${qs(params)}`),

  getMyProfile: () => apiRequest('/api/vibes/me'),

  upsertMyProfile: (payload) =>
    apiRequest('/api/vibes/me', { method: 'PUT', body: payload }),

  uploadPhoto: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiRequest('/api/vibes/me/photo', {
      method: 'POST',
      body: formData,
      isFormData: true,
    })
  },

  sendMatch: (receiverUserId, introNote) =>
    apiRequest('/api/vibes/matches', {
      method: 'POST',
      body: { receiverUserId, introNote: introNote || null },
    }),

  getMyMatches: () => apiRequest('/api/vibes/matches'),

  respondToMatch: (matchId, accept) =>
    apiRequest(`/api/vibes/matches/${matchId}/respond`, {
      method: 'PATCH',
      body: { accept },
    }),
}
