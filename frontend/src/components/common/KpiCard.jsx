import React from 'react';

const TONE_MAP = {
  orange: 'bg-orange-50 text-orange-600 ring-orange-200/70',
  green: 'bg-emerald-50 text-emerald-600 ring-emerald-200/70',
  red: 'bg-rose-50 text-rose-600 ring-rose-200/70',
  blue: 'bg-sky-50 text-sky-600 ring-sky-200/70',
  slate: 'bg-slate-100 text-slate-700 ring-slate-200',
};

export default function KpiCard({ title, value, subtitle, icon: Icon, tone = 'orange' }) {
  const toneCls = TONE_MAP[tone] || TONE_MAP.orange;
  return (
    <div className="saas-card flex items-start justify-between p-5 transition hover:shadow-md">
      <div className="min-w-0">
        <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">{title}</p>
        <p className="mt-2 text-2xl font-bold text-slate-900">{value}</p>
        {subtitle && <p className="mt-1 truncate text-xs text-slate-500">{subtitle}</p>}
      </div>
      {Icon && (
        <div className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-xl ring-1 ${toneCls}`}>
          <Icon className="h-5 w-5" />
        </div>
      )}
    </div>
  );
}
