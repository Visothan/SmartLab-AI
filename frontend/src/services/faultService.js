import api from './api';

export const faultService = {
  reportFault: (payload) => api.post('/api/business/faults', payload).then((r) => r.data),
  getFaults: (params) => api.get('/api/business/faults', { params }).then((r) => r.data),
  assignTechnician: (faultId, payload) => api.post(`/api/business/faults/${faultId}/assign`, payload).then((r) => r.data),
  resolveFault: (faultId, resolutionNotes) => api.post(`/api/business/faults/${faultId}/resolve`, { resolutionNotes }).then((r) => r.data),

  getMaintenance: (params) => api.get('/api/business/maintenance/all', { params }).then((r) => r.data),
  getMaintenanceDashboard: (params) => api.get('/api/business/maintenance/dashboard', { params }).then((r) => r.data),
  getMyTechnicianTasks: (params) => api.get('/api/business/maintenance/my-tasks', { params }).then((r) => r.data),
  scheduleMaintenance: (payload) => api.post('/api/business/maintenance/schedule', payload).then((r) => r.data),
  updateMaintenanceStatus: (id, payload) => api.patch(`/api/business/maintenance/${id}/status`, payload).then((r) => r.data),
  updateRepairProgress: (id, repairNotes) => api.patch(`/api/business/maintenance/${id}/progress`, { repairNotes }).then((r) => r.data),
  submitRepair: (id, payload) => api.post(`/api/business/maintenance/${id}/submit-repair`, payload).then((r) => r.data),
  verifyMaintenance: (id, verificationNotes) => api.post(`/api/business/maintenance/${id}/verify`, { verificationNotes }).then((r) => r.data),
  completeMaintenance: (id, completionNotes) => api.patch(`/api/business/maintenance/${id}/complete`, { completionNotes }).then((r) => r.data),
  dispatchReminders: () => api.post('/api/business/maintenance/preventive/reminders').then((r) => r.data),
};
