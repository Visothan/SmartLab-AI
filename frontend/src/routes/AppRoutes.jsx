import React from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import ProtectedRoute from './ProtectedRoute';
import PublicLayout from '../layouts/PublicLayout';
import DashboardLayout from '../layouts/DashboardLayout';
import NotificationsPanel from '../components/common/NotificationsPanel';

// Public & Auth pages
import HomePage from '../pages/public/HomePage';
import AboutPage from '../pages/public/AboutPage';
import FeaturesPage from '../pages/public/FeaturesPage';
import LoginPage from '../pages/auth/LoginPage';
import RegisterPage from '../pages/auth/RegisterPage';
import ActivateAccountPage from '../pages/auth/ActivateAccountPage';
import ForgotPasswordPage from '../pages/auth/ForgotPasswordPage';

// Student pages
import StudentDashboard from '../pages/student/StudentDashboard';
import StudentEquipmentPage from '../pages/student/StudentEquipmentPage';
import StudentBookEquipmentPage from '../pages/student/StudentBookEquipmentPage';
import StudentBookingsPage from '../pages/student/StudentBookingsPage';
import StudentFaultsPage from '../pages/student/StudentFaultsPage';
import StudentProfilePage from '../pages/student/StudentProfilePage';

// Faculty pages
import FacultyDashboard from '../pages/faculty/FacultyDashboard';
import FacultyReviewQueuePage from '../pages/faculty/FacultyReviewQueuePage';
import FacultyBookingsPage from '../pages/faculty/FacultyBookingsPage';
import FacultyEquipmentPage from '../pages/faculty/FacultyEquipmentPage';
import FacultyFaultsPage from '../pages/faculty/FacultyFaultsPage';
import FacultyMaintenancePage from '../pages/faculty/FacultyMaintenancePage';

// Technician pages
import TechnicianTasksPage from '../pages/technician/TechnicianTasksPage';

// Admin pages
import AdminDashboard from '../pages/admin/AdminDashboard';
import AdminDepartmentsPage from '../pages/admin/AdminDepartmentsPage';
import AdminLaboratoriesPage from '../pages/admin/AdminLaboratoriesPage';
import AdminEquipmentPage from '../pages/admin/AdminEquipmentPage';
import AdminStudentsPage from '../pages/admin/AdminStudentsPage';
import AdminFacultyPage from '../pages/admin/AdminFacultyPage';
import AdminTechniciansPage from '../pages/admin/AdminTechniciansPage';
import AdminBookingsPage from '../pages/admin/AdminBookingsPage';
import AdminFaultsPage from '../pages/admin/AdminFaultsPage';
import AdminMaintenancePage from '../pages/admin/AdminMaintenancePage';
import AdminAnalyticsPage from '../pages/admin/AdminAnalyticsPage';
import AdminReportsPage from '../pages/admin/AdminReportsPage';
import AdminAuditLogsPage from '../pages/admin/AdminAuditLogsPage';
import AdminSettingsPage from '../pages/admin/AdminSettingsPage';

export default function AppRoutes() {
  return (
    <Routes>
      {/* Public marketing & authentication routes */}
      <Route element={<PublicLayout />}>
        <Route path="/" element={<HomePage />} />
        <Route path="/about" element={<AboutPage />} />
        <Route path="/features" element={<FeaturesPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/activate" element={<ActivateAccountPage />} />
        <Route path="/forgot-password" element={<ForgotPasswordPage />} />
      </Route>

      {/* Student Portal */}
      <Route element={<ProtectedRoute allowedRoles={['STUDENT']} />}>
        <Route path="/student" element={<DashboardLayout />}>
          <Route index element={<StudentDashboard />} />
          <Route path="equipment" element={<StudentEquipmentPage />} />
          <Route path="book" element={<StudentBookEquipmentPage />} />
          <Route path="bookings" element={<StudentBookingsPage />} />
          <Route path="faults" element={<StudentFaultsPage />} />
          <Route path="notifications" element={<NotificationsPanel />} />
          <Route path="profile" element={<StudentProfilePage />} />
        </Route>
      </Route>

      {/* Faculty Portal */}
      <Route element={<ProtectedRoute allowedRoles={['FACULTY']} />}>
        <Route path="/faculty" element={<DashboardLayout />}>
          <Route index element={<FacultyDashboard />} />
          <Route path="review-queue" element={<FacultyReviewQueuePage />} />
          <Route path="bookings" element={<FacultyBookingsPage />} />
          <Route path="equipment" element={<FacultyEquipmentPage />} />
          <Route path="faults" element={<FacultyFaultsPage />} />
          <Route path="maintenance" element={<FacultyMaintenancePage />} />
          <Route path="notifications" element={<NotificationsPanel />} />
        </Route>
      </Route>

      {/* Technician Workbench */}
      <Route element={<ProtectedRoute allowedRoles={['TECHNICIAN']} />}>
        <Route path="/technician" element={<DashboardLayout />}>
          <Route index element={<TechnicianTasksPage />} />
          <Route path="notifications" element={<NotificationsPanel />} />
        </Route>
      </Route>

      {/* Admin Portal */}
      <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
        <Route path="/admin" element={<DashboardLayout />}>
          <Route index element={<AdminDashboard />} />
          <Route path="departments" element={<AdminDepartmentsPage />} />
          <Route path="laboratories" element={<AdminLaboratoriesPage />} />
          <Route path="equipment" element={<AdminEquipmentPage />} />
          <Route path="students" element={<AdminStudentsPage />} />
          <Route path="faculty" element={<AdminFacultyPage />} />
          <Route path="technicians" element={<AdminTechniciansPage />} />
          <Route path="bookings" element={<AdminBookingsPage />} />
          <Route path="faults" element={<AdminFaultsPage />} />
          <Route path="maintenance" element={<AdminMaintenancePage />} />
          <Route path="analytics" element={<AdminAnalyticsPage />} />
          <Route path="reports" element={<AdminReportsPage />} />
          <Route path="audit-logs" element={<AdminAuditLogsPage />} />
          <Route path="notifications" element={<NotificationsPanel />} />
          <Route path="settings" element={<AdminSettingsPage />} />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
