import { apiRequest } from './apiClient'

export const claimService = {
  submitClaim: (itemId, ownershipDetails) =>
    apiRequest('/api/claims', {
      method: 'POST',
      body: { itemId, ownershipDetails },
    }),

  getSubmittedClaims: () => apiRequest('/api/claims/submitted'),

  getReceivedClaims: () => apiRequest('/api/claims/received'),

  respondToMoreInfo: (claimId, additionalInfoResponse) =>
    apiRequest(`/api/claims/${claimId}/respond`, {
      method: 'PATCH',
      body: { additionalInfoResponse },
    }),

  reviewClaim: (claimId, status, reasonOrNote) =>
    apiRequest(`/api/claims/${claimId}/review`, {
      method: 'PATCH',
      body: { status, reasonOrNote },
    }),

  completeHandover: (claimId) =>
    apiRequest(`/api/claims/${claimId}/complete`, { method: 'PATCH' }),
}
