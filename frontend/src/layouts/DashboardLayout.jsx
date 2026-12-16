import React, { useState, useRef, useEffect } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  Cpu,
  LayoutDashboard,
  FlaskConical,
  Wrench,
  CalendarCheck,
  CalendarPlus,
  ClipboardCheck,
  AlertTriangle,
  Bell,
  User,
  Building2,
  Users,
  GraduationCap,
  HardHat,
  BarChart3,
  FileSpreadsheet,
  ShieldAlert,
  Settings,
  LogOut,
  Menu,
  X,
  ChevronDown,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import NotificationBell from '../components/common/NotificationBell';
import GeminiChatbotWidget from '../components/common/GeminiChatbotWidget';

const ROLE_MENUS = {
  STUDENT: [
    { label: 'Dashboard', to: '/student', icon: LayoutDashboard, end: true },
    { label: 'Equipment Catalog', to: '/student/equipment', icon: FlaskConical },
    { label: 'Book Equipment', to: '/student/book', icon: CalendarPlus },
    { label: 'My Bookings', to: '/student/bookings', icon: CalendarCheck },
    { label: 'Fault Reports', to: '/student/faults', icon: AlertTriangle },
    { label: 'Notifications', to: '/student/notifications', icon: Bell },
    { label: 'Profile', to: '/student/profile', icon: User },
  ],
  FACULTY: [
    { label: 'Dashboard', to: '/faculty', icon: LayoutDashboard, end: true },
    { label: 'Review Queue', to: '/faculty/review-queue', icon: ClipboardCheck },
    { label: 'Sessions & QR Pass', to: '/faculty/bookings', icon: CalendarCheck },
    { label: 'Dept. Equipment', to: '/faculty/equipment', icon: FlaskConical },
    { label: 'Fault Reports', to: '/faculty/faults', icon: AlertTriangle },
    { label: 'Maintenance', to: '/faculty/maintenance', icon: Wrench },
    { label: 'Notifications', to: '/faculty/notifications', icon: Bell },
  ],
  TECHNICIAN: [
    { label: 'My Repair Tasks', to: '/technician', icon: Wrench, end: true },
    { label: 'Notifications', to: '/technician/notifications', icon: Bell },
  ],
  ADMIN: [
    { label: 'Dashboard', to: '/admin', icon: LayoutDashboard, end: true },
    { label: 'Departments', to: '/admin/departments', icon: Building2 },
    { label: 'Laboratories', to: '/admin/laboratories', icon: FlaskConical },
    { label: 'Equipment', to: '/admin/equipment', icon: Cpu },
    { label: 'Students', to: '/admin/students', icon: GraduationCap },
    { label: 'Faculty', to: '/admin/faculty', icon: Users },
    { label: 'Technicians', to: '/admin/technicians', icon: HardHat },
    { label: 'Bookings', to: '/admin/bookings', icon: CalendarCheck },
    { label: 'Fault Reports', to: '/admin/faults', icon: AlertTriangle },
    { label: 'Maintenance', to: '/admin/maintenance', icon: Wrench },
    { label: 'AI Analytics', to: '/admin/analytics', icon: BarChart3 },
    { label: 'Reports & CSV', to: '/admin/reports', icon: FileSpreadsheet },
    { label: 'Audit Logs', to: '/admin/audit-logs', icon: ShieldAlert },
    { label: 'Notifications', to: '/admin/notifications', icon: Bell },
    { label: 'System Settings', to: '/admin/settings', icon: Settings },
  ],
};

export default function DashboardLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);
  const profileRef = useRef(null);

  const role = user?.role || 'STUDENT';
  const menuItems = ROLE_MENUS[role] || ROLE_MENUS.STUDENT;
  const notifPath = `/${role.toLowerCase()}/notifications`;

  useEffect(() => {
    const close = (e) => {
      if (profileRef.current && !profileRef.current.contains(e.target)) setProfileOpen(false);
    };
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, []);

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const renderNavLinks = (onNavigate) => (
    <nav className="flex-1 space-y-1 overflow-y-auto px-3 py-4">
      {menuItems.map((item) => {
        const Icon = item.icon;
        return (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.end}
            onClick={onNavigate}
            className={({ isActive }) =>
              `flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium transition ${
                isActive
                  ? 'bg-orange-500 text-white shadow-sm shadow-orange-500/30'
                  : 'text-slate-300 hover:bg-slate-800/80 hover:text-white'
              }`
            }
          >
            <Icon className="h-4 w-4 shrink-0" />
            <span className="truncate">{item.label}</span>
          </NavLink>
        );
      })}
    </nav>
  );

  return (
    <div className="flex min-h-screen bg-slate-50 text-slate-900">
      {/* Desktop Dark Slate Sidebar */}
      <aside className="hidden w-64 shrink-0 flex-col bg-slate-900 text-slate-100 lg:flex">
        <div className="flex items-center gap-2.5 border-b border-slate-800 px-5 py-4">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-orange-500 text-white">
            <Cpu className="h-5 w-5" />
          </div>
          <div>
            <p className="text-sm font-bold text-white">
              SmartLab <span className="text-orange-400">AI</span>
            </p>
            <p className="text-[10px] uppercase tracking-wider text-slate-400">{role} PORTAL</p>
          </div>
        </div>

        {renderNavLinks()}

        <div className="border-t border-slate-800 p-3">
          <button
            type="button"
            onClick={handleLogout}
            className="flex w-full items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium text-rose-300 transition hover:bg-rose-500/10 hover:text-rose-200"
          >
            <LogOut className="h-4 w-4" />
            <span>Sign Out</span>
          </button>
        </div>
      </aside>

      {/* Mobile Sidebar Drawer */}
      {sidebarOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div className="fixed inset-0 bg-slate-950/60 backdrop-blur-sm" onClick={() => setSidebarOpen(false)} />
          <aside className="relative z-10 flex w-64 flex-col bg-slate-900 text-slate-100 shadow-2xl">
            <div className="flex items-center justify-between border-b border-slate-800 px-5 py-4">
              <div className="flex items-center gap-2">
                <Cpu className="h-5 w-5 text-orange-400" />
                <span className="text-sm font-bold text-white">SmartLab AI</span>
              </div>
              <button onClick={() => setSidebarOpen(false)} className="rounded-lg p-1 text-slate-400 hover:text-white">
                <X className="h-5 w-5" />
              </button>
            </div>
            {renderNavLinks(() => setSidebarOpen(false))}
            <div className="border-t border-slate-800 p-3">
              <button
                type="button"
                onClick={handleLogout}
                className="flex w-full items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium text-rose-300 hover:bg-rose-500/10"
              >
                <LogOut className="h-4 w-4" />
                <span>Sign Out</span>
              </button>
            </div>
          </aside>
        </div>
      )}

      {/* Main Content Area */}
      <div className="flex min-w-0 flex-1 flex-col">
        {/* White Top Header */}
        <header className="sticky top-0 z-30 flex items-center justify-between border-b border-slate-200 bg-white px-4 py-3 sm:px-6">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setSidebarOpen(true)}
              className="rounded-lg border border-slate-200 p-2 text-slate-600 hover:bg-slate-100 lg:hidden"
              aria-label="Open menu"
            >
              <Menu className="h-5 w-5" />
            </button>
            <div className="flex items-center gap-2">
              <span className="rounded-lg bg-slate-900 px-2.5 py-1 text-xs font-semibold text-white">
                {user?.departmentCode || 'INSTITUTIONAL'}
              </span>
              <span className="hidden text-xs font-medium text-slate-500 sm:inline">
                Department-Isolated Access Control Active
              </span>
            </div>
          </div>

          <div className="flex items-center gap-3">
            <NotificationBell onViewHistory={() => navigate(notifPath)} />

            <div ref={profileRef} className="relative">
              <button
                type="button"
                onClick={() => setProfileOpen((p) => !p)}
                className="flex items-center gap-2.5 rounded-xl border border-slate-200 bg-white px-2.5 py-1.5 text-left transition hover:border-slate-300"
              >
                <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-orange-500 text-xs font-bold text-white">
                  {(user?.name || 'U').slice(0, 2).toUpperCase()}
                </div>
                <div className="hidden sm:block">
                  <p className="text-xs font-semibold text-slate-900">{user?.name}</p>
                  <p className="text-[11px] text-slate-500">{role}</p>
                </div>
                <ChevronDown className="h-4 w-4 text-slate-400" />
              </button>

              {profileOpen && (
                <div className="absolute right-0 z-50 mt-2 w-56 rounded-2xl border border-slate-200 bg-white p-2 shadow-xl">
                  <div className="border-b border-slate-100 px-3 py-2">
                    <p className="text-xs font-semibold text-slate-900">{user?.name}</p>
                    <p className="truncate text-[11px] text-slate-500">{user?.email}</p>
                  </div>
                  <div className="mt-1 space-y-1">
                    {role === 'STUDENT' && (
                      <button
                        type="button"
                        onClick={() => {
                          setProfileOpen(false);
                          navigate('/student/profile');
                        }}
                        className="flex w-full items-center gap-2 rounded-xl px-3 py-2 text-xs font-medium text-slate-700 hover:bg-slate-100"
                      >
                        <User className="h-3.5 w-3.5" />
                        My Profile
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => {
                        setProfileOpen(false);
                        navigate(notifPath);
                      }}
                      className="flex w-full items-center gap-2 rounded-xl px-3 py-2 text-xs font-medium text-slate-700 hover:bg-slate-100"
                    >
                      <Bell className="h-3.5 w-3.5" />
                      Notifications
                    </button>
                    <button
                      type="button"
                      onClick={handleLogout}
                      className="flex w-full items-center gap-2 rounded-xl px-3 py-2 text-xs font-medium text-rose-600 hover:bg-rose-50"
                    >
                      <LogOut className="h-3.5 w-3.5" />
                      Sign Out
                    </button>
                  </div>
                </div>
              )}
            </div>
          </div>
        </header>

        {/* Light-Grey Content Surface */}
        <main className="flex-1 p-4 sm:p-6 lg:p-8">
          <div className="mx-auto max-w-7xl">
            <Outlet />
          </div>
        </main>
      </div>

      <GeminiChatbotWidget />
    </div>
  );
}
