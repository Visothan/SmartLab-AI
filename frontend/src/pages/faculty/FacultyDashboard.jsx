import React, { useEffect, useState, useCallback } from 'react';
import { Link } from 'react-router-dom';
import { ClipboardCheck, Clock, CheckCircle2, AlertTriangle, ArrowRight, Activity } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { analyticsService } from '../../services/analyticsService';
import { extractErrorMessage } from '../../services/api';
import KpiCard from '../../components/common/KpiCard';
import StatusBadge from '../../components/common/StatusBadge';
import ErrorState from '../../components/common/ErrorState';
import { CardSkeleton, LoadingSkeleton } from '../../components/common/LoadingSkeleton';
import { formatTime } from '../../utils/formatters';

export default function FacultyDashboard() {
  const { user } = useAuth();
  const [summary, setSummary] = useState(null);
  const [telemetry, setTelemetry] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [dashRes, telRes] = await Promise.all([
        analyticsService.getFacultyDashboard(),
        analyticsService.getDepartmentAnalytics(),
      ]);
      setSummary(dashRes.data);
      setTelemetry(telRes.data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Unable to load faculty dashboard.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Faculty Operations Overview</h1>
          <p className="mt-1 text-sm text-slate-500">
            Department of <span className="font-semibold text-orange-600">{user?.departmentCode || 'Assigned'}</span> — Manage approval queues, active equipment sessions, and faults
          </p>
        </div>
        <Link to="/faculty/review-queue" className="saas-btn-primary">
          <ClipboardCheck className="h-4 w-4" /> Open Review Queue
        </Link>
      </div>

      {error && <ErrorState message={error} onRetry={loadData} />}

      {loading ? (
        <CardSkeleton count={4} />
      ) : (
        summary && (
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <KpiCard title="Pending Approvals" value={summary.pendingApprovals} subtitle="Awaiting faculty decision" icon={Clock} tone="orange" />
            <KpiCard title="Active Sessions" value={summary.activeBookings} subtitle="Approved or currently in use" icon={Activity} tone="blue" />
            <KpiCard title="Completed Sessions" value={summary.completedBookings} subtitle="Signed off in department" icon={CheckCircle2} tone="green" />
            <KpiCard title="Department Faults" value={summary.departmentFaultReports} subtitle="Total reported equipment faults" icon={AlertTriangle} tone="red" />
          </div>
        )
      )}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <div className="saas-card p-5 lg:col-span-2">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <h2 className="text-base font-semibold text-slate-900">Pending Approval Queue</h2>
              <p className="text-xs text-slate-500">Latest student reservation requests in your department</p>
            </div>
            <Link to="/faculty/review-queue" className="inline-flex items-center gap-1 text-xs font-semibold text-orange-600 hover:text-orange-700">
              Review All <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>

          {loading ? (
            <LoadingSkeleton rows={4} />
          ) : !summary?.pendingQueue?.length ? (
            <div className="rounded-xl border border-dashed border-slate-200 bg-slate-50 p-8 text-center text-sm text-slate-500">
              No pending reservation requests right now.
            </div>
          ) : (
            <div className="divide-y divide-slate-100">
              {summary.pendingQueue.map((b) => (
                <div key={b.id} className="flex flex-col gap-2 py-3 sm:flex-row sm:items-center sm:justify-between">
                  <div>
                    <p className="text-sm font-semibold text-slate-900">
                      {b.studentName} <span className="text-xs font-normal text-slate-500">({b.studentRegisterNumber})</span>
                    </p>
                    <p className="text-xs text-slate-500">
                      {b.equipmentName} • {b.bookingDate} • {formatTime(b.startTime)}–{formatTime(b.endTime)}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    {b.urgent && <span className="rounded-full bg-rose-100 px-2 py-0.5 text-[10px] font-bold text-rose-700">URGENT</span>}
                    <StatusBadge status={b.status} />
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="saas-card p-5 space-y-4">
          <h2 className="text-base font-semibold text-slate-900">Department Health Snapshot</h2>
          {telemetry ? (
            <div className="space-y-3 text-sm">
              <div className="rounded-xl border border-slate-200 bg-slate-50 p-3.5">
                <div className="flex justify-between text-xs text-slate-500">
                  <span>Hardware Health Index</span>
                  <span className="font-bold text-emerald-700">{telemetry.hardwareHealthIndex}%</span>
                </div>
                <div className="mt-2 h-2 rounded-full bg-slate-200">
                  <div className="h-2 rounded-full bg-emerald-500" style={{ width: `${Math.min(100, telemetry.hardwareHealthIndex)}%` }} />
                </div>
              </div>
              <div className="rounded-xl border border-slate-200 bg-slate-50 p-3.5">
                <div className="flex justify-between text-xs text-slate-500">
                  <span>Equipment Usage Rate</span>
                  <span className="font-bold text-orange-600">{telemetry.equipmentUsageLoad}%</span>
                </div>
                <div className="mt-2 h-2 rounded-full bg-slate-200">
                  <div className="h-2 rounded-full bg-orange-500" style={{ width: `${Math.min(100, telemetry.equipmentUsageLoad)}%` }} />
                </div>
              </div>
              <div className="grid grid-cols-2 gap-2.5 text-xs">
                <div className="rounded-xl border border-slate-200 p-3">
                  <span className="text-slate-500 block">Available</span>
                  <span className="mt-1 text-base font-bold text-emerald-700">{telemetry.availableEquipmentCount}</span>
                </div>
                <div className="rounded-xl border border-slate-200 p-3">
                  <span className="text-slate-500 block">Faulty / Maint</span>
                  <span className="mt-1 text-base font-bold text-rose-700">{telemetry.faultyEquipmentCount + telemetry.underMaintenanceEquipmentCount}</span>
                </div>
              </div>
            </div>
          ) : (
            <LoadingSkeleton rows={3} />
          )}
        </div>
      </div>
    </div>
  );
}
