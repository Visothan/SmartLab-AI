import React from 'react';

const STATUS_MAP = {
  AVAILABLE: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  ACTIVE: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  APPROVED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  COMPLETED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  RESOLVED: 'bg-emerald-50 text-emerald-700 border-emerald-200',

  PENDING: 'bg-amber-50 text-amber-700 border-amber-200',
  SCHEDULED: 'bg-sky-50 text-sky-700 border-sky-200',
  IN_USE: 'bg-sky-50 text-sky-700 border-sky-200',
  IN_PROGRESS: 'bg-sky-50 text-sky-700 border-sky-200',
  PENDING_VERIFICATION: 'bg-orange-50 text-orange-700 border-orange-200',
  UNDER_MAINTENANCE: 'bg-amber-50 text-amber-700 border-amber-200',
  MAINTENANCE: 'bg-amber-50 text-amber-700 border-amber-200',

  FAULTY: 'bg-rose-50 text-rose-700 border-rose-200',
  REJECTED: 'bg-rose-50 text-rose-700 border-rose-200',
  REPORTED: 'bg-rose-50 text-rose-700 border-rose-200',
  CRITICAL: 'bg-rose-100 text-rose-800 border-rose-300',
  HIGH: 'bg-orange-50 text-orange-700 border-orange-200',
  MEDIUM: 'bg-sky-50 text-sky-700 border-sky-200',
  LOW: 'bg-slate-100 text-slate-700 border-slate-200',

  INACTIVE: 'bg-slate-100 text-slate-600 border-slate-200',
  CANCELLED: 'bg-slate-100 text-slate-600 border-slate-200',
};

export default function StatusBadge({ status }) {
  const key = String(status || '').toUpperCase();
  const cls = STATUS_MAP[key] || 'bg-slate-100 text-slate-700 border-slate-200';
  return (
    <span className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-[11px] font-semibold tracking-wide ${cls}`}>
      {key.replace(/_/g, ' ')}
    </span>
  );
}
