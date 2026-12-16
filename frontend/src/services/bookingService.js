import api from './api';

export const bookingService = {
  create: (payload) => api.post('/api/business/bookings', payload).then((r) => r.data),
  getBookedSlots: (equipmentId, date) =>
    api.get('/api/business/bookings/booked-slots', { params: { equipmentId, date } }).then((r) => r.data),
  getMyBookings: (params) => api.get('/api/business/bookings/my-bookings', { params }).then((r) => r.data),
  getReviewQueue: (params) => api.get('/api/business/bookings/my-review-queue', { params }).then((r) => r.data),
  getAllBookings: (params) => api.get('/api/business/bookings/all', { params }).then((r) => r.data),
  getById: (id) => api.get(`/api/business/bookings/${id}`).then((r) => r.data),
  getAuditHistory: (id) => api.get(`/api/business/bookings/${id}/audit`).then((r) => r.data),
  verifyQrPass: (code) => api.get(`/api/business/bookings/qr/${encodeURIComponent(code)}`).then((r) => r.data),
  cancel: (id) => api.post(`/api/business/bookings/${id}/cancel`).then((r) => r.data),
  approve: (id, remarks) => api.post(`/api/business/bookings/${id}/approve`, { remarks }).then((r) => r.data),
  reject: (id, reason) => api.post(`/api/business/bookings/${id}/reject`, { reason }).then((r) => r.data),
  issue: (id) => api.post(`/api/business/bookings/${id}/issue`).then((r) => r.data),
  complete: (id) => api.post(`/api/business/bookings/${id}/complete`).then((r) => r.data),
};
