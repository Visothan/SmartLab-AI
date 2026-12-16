import api from './api';

export const authService = {
  login: (payload) => api.post('/api/auth/login', payload).then((r) => r.data),
  register: (payload) => api.post('/api/auth/register', payload).then((r) => r.data),
  sendOtp: (payload) => api.post('/api/auth/otp/send', payload).then((r) => r.data),
  verifyOtp: (payload) => api.post('/api/auth/otp/verify', payload).then((r) => r.data),
  forgotPassword: (email) => api.post('/api/auth/forgot-password', { email }).then((r) => r.data),
  resetPassword: (payload) => api.post('/api/auth/reset-password', payload).then((r) => r.data),
  me: () => api.get('/api/auth/me').then((r) => r.data),
  logout: () => api.post('/api/auth/logout').then((r) => r.data),
  provisionUser: (payload) => api.post('/api/auth/internal/provision', payload).then((r) => r.data),
};
