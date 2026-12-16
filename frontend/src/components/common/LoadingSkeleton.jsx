import React from 'react';

export function LoadingSkeleton({ rows = 5 }) {
  return (
    <div className="space-y-3 animate-pulse">
      {Array.from({ length: rows }).map((_, i) => (
        <div key={i} className="h-12 w-full rounded-xl bg-slate-200/70" />
      ))}
    </div>
  );
}

export function CardSkeleton({ count = 4 }) {
  return (
    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4 animate-pulse">
      {Array.from({ length: count }).map((_, i) => (
        <div key={i} className="h-28 rounded-2xl border border-slate-200 bg-white p-5">
          <div className="h-3 w-24 rounded bg-slate-200" />
          <div className="mt-4 h-7 w-16 rounded bg-slate-200" />
        </div>
      ))}
    </div>
  );
}
