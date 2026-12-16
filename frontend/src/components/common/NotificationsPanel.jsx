import React, { useState, useEffect, useCallback } from 'react';
import { Bell, Check, CheckCheck, RefreshCw, Calendar, AlertTriangle, Wrench, Info } from 'lucide-react';
import toast from 'react-hot-toast';
import axiosClient from '../../api/axiosClient';
import Pagination from './Pagination';

const TYPE_BADGES = {
  BOOKING: { icon: Calendar, cls: 'bg-sky-50 text-sky-700 border-sky-200' },
  FAULT: { icon: AlertTriangle, cls: 'bg-rose-50 text-rose-700 border-rose-200' },
  MAINTENANCE: { icon: Wrench, cls: 'bg-amber-50 text-amber-700 border-amber-200' },
  SYSTEM: { icon: Info, cls: 'bg-slate-100 text-slate-700 border-slate-200' },
};

export default function NotificationsPanel() {
  const [notifications, setNotifications] = useState([]);
  const [filterMode, setFilterMode] = useState('ALL');
  const [typeFilter, setTypeFilter] = useState('ALL');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(false);

  const loadNotifications = useCallback(async () => {
    setLoading(true);
    try {
      const { data } = await axiosClient.get(`/api/business/notifications/all?page=${page}&size=15`);
      const paged = data?.data;
      setNotifications(paged?.content ?? []);
      setTotalPages(Math.max(1, paged?.totalPages ?? 1));
      setTotalElements(paged?.totalElements ?? 0);
    } catch (err) {
      toast.error(err?.response?.data?.message || 'Failed to load notification history');
    } finally {
      setLoading(false);
    }
  }, [page]);

  useEffect(() => {
    loadNotifications();
  }, [loadNotifications]);

  const handleMarkRead = async (id) => {
    try {
      await axiosClient.patch(`/api/business/notifications/${id}/read`);
      setNotifications((prev) => prev.map((n) => (n.id === id ? { ...n, read: true } : n)));
      toast.success('Notification marked as read');
    } catch {
      toast.error('Unable to mark notification as read');
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await axiosClient.patch('/api/business/notifications/read-all');
      setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
      toast.success('All notifications marked as read');
    } catch {
      toast.error('Unable to mark all notifications as read');
    }
  };

  const visible = notifications.filter((n) => {
    if (filterMode === 'UNREAD' && n.read) return false;
    if (typeFilter !== 'ALL' && n.type !== typeFilter) return false;
    return true;
  });

  const unreadCount = notifications.filter((n) => !n.read).length;

  return (
    <div className="saas-card p-6">
      <div className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-200 pb-4">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-orange-50 text-orange-600 ring-1 ring-orange-200">
            <Bell className="h-5 w-5" />
          </div>
          <div>
            <h2 className="text-lg font-semibold text-slate-900">Notification History</h2>
            <p className="text-xs text-slate-500">
              {unreadCount} unread on current page • Booking, fault &amp; maintenance alerts
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button type="button" onClick={loadNotifications} disabled={loading} className="saas-btn-secondary">
            <RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />
            Refresh
          </button>
          <button type="button" onClick={handleMarkAllRead} className="saas-btn-primary">
            <CheckCheck className="h-4 w-4" />
            Mark All Read
          </button>
        </div>
      </div>

      <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
        <div className="flex gap-1.5">
          {['ALL', 'UNREAD'].map((mode) => (
            <button
              key={mode}
              type="button"
              onClick={() => setFilterMode(mode)}
              className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                filterMode === mode
                  ? 'bg-orange-500 text-white'
                  : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
              }`}
            >
              {mode === 'ALL' ? 'All' : 'Unread Only'}
            </button>
          ))}
        </div>

        <select
          value={typeFilter}
          onChange={(e) => setTypeFilter(e.target.value)}
          className="rounded-xl border border-slate-300 bg-white px-3 py-1.5 text-xs text-slate-700 focus:border-orange-500 focus:outline-none"
        >
          <option value="ALL">All Types</option>
          <option value="BOOKING">Booking</option>
          <option value="FAULT">Fault</option>
          <option value="MAINTENANCE">Maintenance</option>
          <option value="SYSTEM">System</option>
        </select>
      </div>

      <div className="mt-4 space-y-2.5">
        {loading && <div className="py-10 text-center text-sm text-slate-500">Loading notification history...</div>}
        {!loading && visible.length === 0 && (
          <div className="rounded-xl border border-dashed border-slate-300 bg-slate-50 py-10 text-center text-sm text-slate-500">
            No notifications match the selected filter.
          </div>
        )}
        {!loading &&
          visible.map((n) => {
            const badge = TYPE_BADGES[n.type] || TYPE_BADGES.SYSTEM;
            const Icon = badge.icon;
            return (
              <div
                key={n.id}
                className={`flex flex-col justify-between gap-3 rounded-xl border p-4 sm:flex-row sm:items-center ${
                  n.read ? 'border-slate-200 bg-white opacity-80' : 'border-orange-200 bg-orange-50/40'
                }`}
              >
                <div className="flex items-start gap-3">
                  <div className={`mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-lg border ${badge.cls}`}>
                    <Icon className="h-4 w-4" />
                  </div>
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <h4 className="text-sm font-semibold text-slate-900">{n.title}</h4>
                      <span className={`rounded-full border px-2 py-0.5 text-[10px] font-semibold ${badge.cls}`}>
                        {n.type}
                      </span>
                      {!n.read && (
                        <span className="rounded-full bg-orange-100 px-2 py-0.5 text-[10px] font-semibold text-orange-700">
                          UNREAD
                        </span>
                      )}
                    </div>
                    <p className="mt-1 text-xs text-slate-600">{n.message}</p>
                    <p className="mt-1 text-[11px] text-slate-400">{new Date(n.createdAt).toLocaleString()}</p>
                  </div>
                </div>

                {!n.read && (
                  <button
                    type="button"
                    onClick={() => handleMarkRead(n.id)}
                    className="flex shrink-0 items-center gap-1 self-start rounded-lg border border-sky-200 bg-sky-50 px-3 py-1.5 text-xs font-semibold text-sky-700 hover:bg-sky-100 sm:self-center"
                  >
                    <Check className="h-3.5 w-3.5" />
                    Mark Read
                  </button>
                )}
              </div>
            );
          })}
      </div>

      <Pagination page={page} totalPages={totalPages} totalElements={totalElements} onPageChange={setPage} />
    </div>
  );
}
