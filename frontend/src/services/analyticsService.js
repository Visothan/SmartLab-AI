import api from './api';

export const analyticsService = {
  getPublicTelemetry: () => api.get('/api/business/dashboard/public/telemetry').then((r) => r.data),
  getAdminDashboard: () => api.get('/api/business/dashboard/admin').then((r) => r.data),
  getFacultyDashboard: () => api.get('/api/business/dashboard/faculty').then((r) => r.data),
  getStudentDashboard: () => api.get('/api/business/dashboard/student').then((r) => r.data),
  getAdminAnalytics: (params) => api.get('/api/business/analytics/admin-dashboard', { params }).then((r) => r.data),
  getDepartmentAnalytics: (params) => api.get('/api/business/analytics/department', { params }).then((r) => r.data),
  getAuditLogs: (params) => api.get('/api/business/audit-logs', { params }).then((r) => r.data),
  getSettings: () => api.get('/api/business/settings').then((r) => r.data),
  updateSettings: (payload) => api.put('/api/business/settings', payload).then((r) => r.data),
  submitContact: (payload) => api.post('/api/business/contact', payload).then((r) => r.data),
  getContactMessages: (params) => api.get('/api/business/contact/all', { params }).then((r) => r.data),
  replyContactMessage: (id, replyMessage) => api.patch(`/api/business/contact/${id}/reply`, { replyMessage }).then((r) => r.data),
  getSmsSimulatorLogs: () => api.get('/api/business/notifications/sms-simulator').then((r) => r.data),
};
