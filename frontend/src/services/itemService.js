import { apiRequest } from './apiClient'

function buildQuery(params) {
  const sp = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      sp.set(key, String(value))
    }
  })
  const qs = sp.toString()
  return qs ? `?${qs}` : ''
}

export const itemService = {
  searchItems: (params = {}) => apiRequest(`/api/items${buildQuery(params)}`),

  getRecentItems: () => apiRequest('/api/items/recent'),

  getItemById: (id) => apiRequest(`/api/items/${id}`),

  getMyItems: (params = {}) => apiRequest(`/api/items/my${buildQuery(params)}`),

  createItem: (data, imageFile) => {
    if (imageFile) {
      const formData = new FormData()
      formData.append('type', data.type)
      formData.append('title', data.title)
      formData.append('category', data.category)
      formData.append('description', data.description)
      if (data.privateVerificationNote) {
        formData.append('privateVerificationNote', data.privateVerificationNote)
      }
      formData.append('location', data.location)
      formData.append('incidentDate', data.incidentDate)
      formData.append('image', imageFile)
      return apiRequest('/api/items', {
        method: 'POST',
        body: formData,
        isFormData: true,
      })
    }
    return apiRequest('/api/items', { method: 'POST', body: data })
  },

  updateItem: (id, data) =>
    apiRequest(`/api/items/${id}`, { method: 'PUT', body: data }),

  uploadItemImage: (id, imageFile) => {
    const formData = new FormData()
    formData.append('image', imageFile)
    return apiRequest(`/api/items/${id}/image`, {
      method: 'POST',
      body: formData,
      isFormData: true,
    })
  },

  updateItemStatus: (id, status) =>
    apiRequest(`/api/items/${id}/status`, {
      method: 'PATCH',
      body: { status },
    }),

  deleteItem: (id) =>
    apiRequest(`/api/items/${id}`, { method: 'DELETE' }),
}
