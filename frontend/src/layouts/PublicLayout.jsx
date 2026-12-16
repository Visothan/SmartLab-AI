import React, { useState } from 'react';
import { Link, NavLink, Outlet } from 'react-router-dom';
import { Menu, X } from 'lucide-react';
import smartlabLogo from '../assets/smartlab-logo.svg';
import { useAuth } from '../context/AuthContext';
import { getRoleHome } from '../routes/ProtectedRoute';

export default function PublicLayout() {
  const { isAuthenticated, user } = useAuth();
  const [mobileOpen, setMobileOpen] = useState(false);

  const navCls = ({ isActive }) =>
    `text-sm font-medium transition ${isActive ? 'text-orange-400' : 'text-slate-300 hover:text-white'}`;

  return (
    <div className="flex min-h-screen flex-col bg-slate-950 text-slate-100">
      <header className="sticky top-0 z-40 border-b border-slate-800/80 bg-slate-950/90 backdrop-blur-xl">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-3.5 sm:px-6 lg:px-8">
          <Link to="/" className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl overflow-hidden shadow-md shadow-orange-500/20">
              <img src={smartlabLogo} alt="SmartLab AI" className="h-9 w-9" />
            </div>
            <div>
              <span className="text-base font-bold tracking-tight text-white">
                SmartLab <span className="text-orange-400">AI</span>
              </span>
              <p className="text-[10px] font-medium uppercase tracking-wider text-slate-400">
                Lab &amp; Predictive Maintenance
              </p>
            </div>
          </Link>

          <nav className="hidden items-center gap-7 md:flex">
            <NavLink to="/" end className={navCls}>Home</NavLink>
            <NavLink to="/features" className={navCls}>Features</NavLink>
            <NavLink to="/about" className={navCls}>About SmartLab</NavLink>
          </nav>

          <div className="hidden items-center gap-2.5 md:flex">
            {isAuthenticated && user ? (
              <Link to={getRoleHome(user.role)} className="saas-btn-primary">
                Go to {user.role} Portal
              </Link>
            ) : (
              <>
                <Link
                  to="/activate"
                  className="rounded-xl border border-slate-700 px-3.5 py-2 text-xs font-semibold text-slate-200 transition hover:border-slate-500 hover:bg-slate-900"
                >
                  Activate Account
                </Link>
                <Link
                  to="/register"
                  className="rounded-xl border border-slate-700 px-3.5 py-2 text-xs font-semibold text-slate-200 transition hover:border-slate-500 hover:bg-slate-900"
                >
                  Register
                </Link>
                <Link to="/login" className="saas-btn-primary text-xs">
                  Sign In
                </Link>
              </>
            )}
          </div>

          <button
            type="button"
            onClick={() => setMobileOpen((o) => !o)}
            className="rounded-lg p-2 text-slate-300 hover:bg-slate-800 md:hidden"
            aria-label="Toggle Menu"
          >
            {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>
        </div>

        {mobileOpen && (
          <div className="border-t border-slate-800 bg-slate-900 px-4 py-4 space-y-3 md:hidden">
            <div className="flex flex-col space-y-2.5">
              <NavLink to="/" end onClick={() => setMobileOpen(false)} className={navCls}>Home</NavLink>
              <NavLink to="/features" onClick={() => setMobileOpen(false)} className={navCls}>Features</NavLink>
              <NavLink to="/about" onClick={() => setMobileOpen(false)} className={navCls}>About SmartLab</NavLink>
              <NavLink to="/activate" onClick={() => setMobileOpen(false)} className={navCls}>Activate Account</NavLink>
              <NavLink to="/register" onClick={() => setMobileOpen(false)} className={navCls}>Register</NavLink>
            </div>
            <Link to="/login" onClick={() => setMobileOpen(false)} className="saas-btn-primary w-full text-center">
              Sign In
            </Link>
          </div>
        )}
      </header>

      <main className="flex-1">
        <Outlet />
      </main>

      <footer className="border-t border-slate-800/80 bg-slate-950 py-8 text-center text-xs text-slate-400">
        <div className="mx-auto max-w-7xl px-4">
          SMARTLAB AI – Laboratory Management &amp; Predictive Maintenance Platform • Karpagam College of Engineering
        </div>
      </footer>
    </div>
  );
}
