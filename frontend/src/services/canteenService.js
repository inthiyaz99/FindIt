import { apiRequest } from './apiClient'

export const canteenService = {
  listSpots: () => apiRequest('/api/canteen/spots'),

  getMyBookings: () => apiRequest('/api/canteen/bookings'),

  createBooking: (payload) =>
    apiRequest('/api/canteen/bookings', { method: 'POST', body: payload }),

  updateStatus: (bookingId, status) =>
    apiRequest(`/api/canteen/bookings/${bookingId}/status`, {
      method: 'PATCH',
      body: { status },
    }),
}
