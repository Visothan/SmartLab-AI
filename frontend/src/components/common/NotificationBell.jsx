import React, { useState, useEffect, useRef, useCallback } from 'react';
import { Bell, Check, CheckCheck, Calendar, AlertTriangle, Wrench, Info, ExternalLink } from 'lucide-react';
import axiosClient from '../../api/axiosClient';
import { useAuth } from '../../context/AuthContext';

const TYPE_STYLES = {
  BOOKING: { icon: Calendar, color: 'text-sky-600 bg-sky-50' },
  FAULT: { icon: AlertTriangle, color: 'text-rose-600 bg-rose-50' },
  MAINTENANCE: { icon: Wrench, color: 'text-amber-600 bg-amber-50' },
  SYSTEM: { icon: Info, color: 'text-slate-600 bg-slate-100' },
};

export default function NotificationBell({ onViewHistory }) {
  const { isAuthenticated } = useAuth();
  const [open, setOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(false);
  const containerRef = useRef(null);

  const fetchUnreadCount = useCallback(async () => {
    if (!isAuthenticated) return;
    try {
      const { data } = await axiosClient.get('/api/business/notifications/count');
      setUnreadCount(data?.data?.unreadCount ?? 0);
    } catch {
      // Ignore background poll error
    }
  }, [isAuthenticated]);

  const fetchDropdownItems = useCallback(async () => {
    if (!isAuthenticated) return;
    setLoading(true);
    try {
      const { data } = await axiosClient.get('/api/business/notifications/all?page=0&size=8');
      setItems(data?.data?.content ?? []);
    } catch {
      // Ignore transient error
    } finally {
      setLoading(false);
    }
  }, [isAuthenticated]);

  useEffect(() => {
    fetchUnreadCount();
    const timer = setInterval(fetchUnreadCount, 30000);
    return () => clearInterval(timer);
  }, [fetchUnreadCount]);

  useEffect(() => {
    if (open) {
      fetchDropdownItems();
      fetchUnreadCount();
    }
  }, [open, fetchDropdownItems, fetchUnreadCount]);

  useEffect(() => {
    const handleClickOutside = (e) => {
      if (containerRef.current && !containerRef.current.contains(e.target)) {
        setOpen(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  if (!isAuthenticated) return null;

  const markOneRead = async (id) => {
    try {
      await axiosClient.patch(`/api/business/notifications/${id}/read`);
      setItems((prev) => prev.map((n) => (n.id === id ? { ...n, read: true } : n)));
      setUnreadCount((c) => Math.max(0, c - 1));
    } catch {
      // Ignore
    }
  };

  const markAllRead = async () => {
    try {
      await axiosClient.patch('/api/business/notifications/read-all');
      setItems((prev) => prev.map((n) => ({ ...n, read: true })));
      setUnreadCount(0);
    } catch {
      // Ignore
    }
  };

  return (
    <div ref={containerRef} className="relative">
      <button
        type="button"
        onClick={() => setOpen((prev) => !prev)}
        aria-label="Notifications"
        className="relative flex h-10 w-10 items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-600 transition hover:border-orange-400 hover:text-orange-600"
      >
        <Bell className="h-5 w-5" />
        {unreadCount > 0 && (
          <span className="absolute -right-1 -top-1 flex min-w-[18px] items-center justify-center rounded-full bg-orange-500 px-1 text-[10px] font-bold text-white shadow">
            {unreadCount > 99 ? '99+' : unreadCount}
          </span>
        )}
      </button>

      {open && (
        <div className="absolute right-0 z-50 mt-2 w-80 overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl sm:w-96">
          <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3">
            <div>
              <h4 className="text-sm font-semibold text-slate-900">Notifications</h4>
              <p className="text-[11px] text-slate-500">{unreadCount} unread</p>
            </div>
            {unreadCount > 0 && (
              <button
                type="button"
                onClick={markAllRead}
                className="flex items-center gap-1 rounded-lg bg-orange-50 px-2.5 py-1 text-[11px] font-semibold text-orange-600 transition hover:bg-orange-100"
              >
                <CheckCheck className="h-3.5 w-3.5" />
                Mark all read
              </button>
            )}
          </div>

          <div className="max-h-80 divide-y divide-slate-100 overflow-y-auto">
            {loading && <div className="px-4 py-8 text-center text-xs text-slate-500">Loading notifications...</div>}
            {!loading && items.length === 0 && (
              <div className="px-4 py-8 text-center text-xs text-slate-500">No notifications yet.</div>
            )}
            {!loading &&
              items.map((n) => {
                const cfg = TYPE_STYLES[n.type] || TYPE_STYLES.SYSTEM;
                const Icon = cfg.icon;
                return (
                  <div
                    key={n.id}
                    className={`flex items-start gap-3 px-4 py-3 transition ${
                      n.read ? 'bg-white opacity-75' : 'bg-orange-50/40'
                    }`}
                  >
                    <div className={`mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg ${cfg.color}`}>
                      <Icon className="h-4 w-4" />
                    </div>
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center justify-between gap-2">
                        <p className="truncate text-xs font-semibold text-slate-900">{n.title}</p>
                        {!n.read && <span className="h-2 w-2 shrink-0 rounded-full bg-orange-500" />}
                      </div>
                      <p className="mt-0.5 text-xs leading-snug text-slate-600">{n.message}</p>
                      <div className="mt-1.5 flex items-center justify-between text-[10px] text-slate-400">
                        <span>{new Date(n.createdAt).toLocaleString()}</span>
                        {!n.read && (
                          <button
                            type="button"
                            onClick={() => markOneRead(n.id)}
                            className="flex items-center gap-0.5 font-semibold text-sky-600 hover:text-sky-700"
                          >
                            <Check className="h-3 w-3" />
                            Mark read
                          </button>
                        )}
                      </div>
                    </div>
                  </div>
                );
              })}
          </div>

          {onViewHistory && (
            <button
              type="button"
              onClick={() => {
                setOpen(false);
                onViewHistory();
              }}
              className="flex w-full items-center justify-center gap-1.5 border-t border-slate-200 bg-slate-50 py-2.5 text-xs font-semibold text-orange-600 transition hover:bg-slate-100"
            >
              <span>View full notification history</span>
              <ExternalLink className="h-3.5 w-3.5" />
            </button>
          )}
        </div>
      )}
    </div>
  );
}
