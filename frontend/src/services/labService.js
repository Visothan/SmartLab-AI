import api from './api';

export const labService = {
  // Departments
  getPublicDepartments: (params) => api.get('/api/business/departments/public', { params }).then((r) => r.data),
  getAllDepartments: (params) => api.get('/api/business/departments/all', { params }).then((r) => r.data),
  getDepartmentStats: (id) => api.get(`/api/business/departments/${id}/stats`).then((r) => r.data),
  createDepartment: (payload) => api.post('/api/business/departments', payload).then((r) => r.data),
  updateDepartment: (id, payload) => api.put(`/api/business/departments/${id}`, payload).then((r) => r.data),
  assignHod: (id, hodName) => api.patch(`/api/business/departments/${id}/hod`, { hodName }).then((r) => r.data),
  toggleDepartmentStatus: (id) => api.patch(`/api/business/departments/${id}/status`).then((r) => r.data),
  deleteDepartment: (id) => api.delete(`/api/business/departments/${id}`).then((r) => r.data),

  // Laboratories
  getPublicLabs: (params) => api.get('/api/business/laboratories/public', { params }).then((r) => r.data),
  getLabs: (params) => api.get('/api/business/laboratories', { params }).then((r) => r.data),
  getLabEquipment: (id, params) => api.get(`/api/business/laboratories/${id}/equipment`, { params }).then((r) => r.data),
  createLab: (payload) => api.post('/api/business/laboratories', payload).then((r) => r.data),
  updateLab: (id, payload) => api.put(`/api/business/laboratories/${id}`, payload).then((r) => r.data),
  toggleLabStatus: (id) => api.patch(`/api/business/laboratories/${id}/status`).then((r) => r.data),
  deleteLab: (id) => api.delete(`/api/business/laboratories/${id}`).then((r) => r.data),

  // Equipment
  getStudentEquipmentCatalog: (params) => api.get('/api/business/equipments/student-catalog', { params }).then((r) => r.data),
  getAvailableForStudent: (params) => api.get('/api/business/equipments/available-for-student', { params }).then((r) => r.data),
  getAllEquipment: (params) => api.get('/api/business/equipments/all', { params }).then((r) => r.data),
  getEquipmentById: (id) => api.get(`/api/business/equipments/${id}`).then((r) => r.data),
  getEquipmentBookings: (id, params) => api.get(`/api/business/equipments/${id}/bookings`, { params }).then((r) => r.data),
  getEquipmentFaults: (id, params) => api.get(`/api/business/equipments/${id}/faults`, { params }).then((r) => r.data),
  getEquipmentMaintenance: (id, params) => api.get(`/api/business/equipments/${id}/maintenance`, { params }).then((r) => r.data),
  createEquipment: (payload) => api.post('/api/business/equipments', payload).then((r) => r.data),
  updateEquipment: (id, payload) => api.put(`/api/business/equipments/${id}`, payload).then((r) => r.data),
  updateEquipmentStatus: (id, status) => api.patch(`/api/business/equipments/${id}/status`, { status }).then((r) => r.data),
  deleteEquipment: (id) => api.delete(`/api/business/equipments/${id}`).then((r) => r.data),
  importEquipmentCsv: (formData) =>
    api.post('/api/business/equipments/import-csv', formData, { headers: { 'Content-Type': 'multipart/form-data' } }).then((r) => r.data),
  exportEquipmentCsv: (params) => api.get('/api/business/equipments/export-csv', { params, responseType: 'blob' }),

  // Students
  getMyStudentProfile: () => api.get('/api/business/students/me').then((r) => r.data),
  updateMyStudentProfile: (payload) => api.patch('/api/business/students/me', payload).then((r) => r.data),
  getAllStudents: (params) => api.get('/api/business/students/all', { params }).then((r) => r.data),
  createStudent: (payload) => api.post('/api/business/students', payload).then((r) => r.data),
  updateStudent: (id, payload) => api.put(`/api/business/students/${id}`, payload).then((r) => r.data),
  toggleStudentStatus: (id) => api.patch(`/api/business/students/${id}/activate`).then((r) => r.data),
  importStudentsCsv: (formData) =>
    api.post('/api/business/students/import-csv', formData, { headers: { 'Content-Type': 'multipart/form-data' } }).then((r) => r.data),
  exportStudentsCsv: (params) => api.get('/api/business/students/export-csv', { params, responseType: 'blob' }),

  // Faculty
  getAllFaculty: (params) => api.get('/api/business/faculty/all', { params }).then((r) => r.data),
  createFaculty: (payload) => api.post('/api/business/faculty', payload).then((r) => r.data),
  assignFacultyLab: (id, labId) => api.post(`/api/business/faculty/${id}/laboratories`, { labId }).then((r) => r.data),
  importFacultyCsv: (formData) =>
    api.post('/api/business/faculty/import-csv', formData, { headers: { 'Content-Type': 'multipart/form-data' } }).then((r) => r.data),
  exportFacultyCsv: (params) => api.get('/api/business/faculty/export-csv', { params, responseType: 'blob' }),

  // Technicians
  getAllTechnicians: (params) => api.get('/api/business/technicians/all', { params }).then((r) => r.data),
  getTechnicianWorkload: () => api.get('/api/business/technicians/workload').then((r) => r.data),
  createTechnician: (payload) => api.post('/api/business/technicians', payload).then((r) => r.data),
};
