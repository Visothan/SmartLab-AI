import React, { useEffect, useState, useCallback } from 'react';
import { Link } from 'react-router-dom';
import { Building2, FlaskConical, Cpu, Users, CalendarCheck2, AlertTriangle, Wrench, LineChart, ArrowRight } from 'lucide-react';
import { analyticsService } from '../../services/analyticsService';
import { extractErrorMessage } from '../../services/api';
import KpiCard from '../../components/common/KpiCard';
import StatusBadge from '../../components/common/StatusBadge';
import ErrorState from '../../components/common/ErrorState';
import { CardSkeleton, LoadingSkeleton } from '../../components/common/LoadingSkeleton';
import { formatTime } from '../../utils/formatters';

export default function AdminDashboard() {
  const [summary, setSummary] = useState(null);
  const [telemetry, setTelemetry] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [dashRes, telRes] = await Promise.all([
        analyticsService.getAdminDashboard(),
        analyticsService.getAdminAnalytics(),
      ]);
      setSummary(dashRes.data);
      setTelemetry(telRes.data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load institutional dashboard.'));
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
          <h1 className="text-2xl font-bold text-slate-900">Institutional Control Center</h1>
          <p className="mt-1 text-sm text-slate-500">Live database-driven overview across all SmartLab departments, assets, and maintenance queues.</p>
        </div>
        <div className="flex flex-wrap gap-2.5">
          <Link to="/admin/analytics" className="saas-btn-primary">
            <LineChart className="h-4 w-4" /> Predictive Analytics
          </Link>
          <Link to="/admin/maintenance" className="saas-btn-secondary">
            <Wrench className="h-4 w-4" /> Maintenance Hub
          </Link>
        </div>
      </div>

      {error && <ErrorState message={error} onRetry={loadData} />}

      {loading ? (
        <CardSkeleton count={4} />
      ) : (
        summary && (
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <KpiCard title="Departments & Labs" value={`${summary.totalDepartments} / ${summary.totalLaboratories}`} subtitle="Active institutional units" icon={Building2} tone="slate" />
            <KpiCard title="Tracked Equipment" value={summary.totalEquipment} subtitle={telemetry ? `${telemetry.hardwareHealthIndex}% Hardware Health` : ''} icon={Cpu} tone="blue" />
            <KpiCard title="Students & Faculty" value={`${summary.totalStudents} / ${summary.totalFaculty}`} subtitle="Registered academic profiles" icon={Users} tone="green" />
            <KpiCard title="Open Faults / Maint" value={`${summary.pendingFaults} / ${summary.pendingMaintenance}`} subtitle="Requiring triage or repair" icon={AlertTriangle} tone="red" />
          </div>
        )
      )}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <div className="saas-card p-5 lg:col-span-2">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <h2 className="text-base font-semibold text-slate-900">Recent Institutional Reservations</h2>
              <p className="text-xs text-slate-500">Live bookings across all departments ({summary?.todaysBookings ?? 0} scheduled today)</p>
            </div>
            <Link to="/admin/bookings" className="inline-flex items-center gap-1 text-xs font-semibold text-orange-600 hover:text-orange-700">
              All Bookings <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>
          {loading ? (
            <LoadingSkeleton rows={5} />
          ) : !summary?.recentBookings?.length ? (
            <p className="text-sm text-slate-500">No bookings recorded yet.</p>
          ) : (
            <div className="divide-y divide-slate-100">
              {summary.recentBookings.map((b) => (
                <div key={b.id} className="flex flex-col gap-2 py-3 sm:flex-row sm:items-center sm:justify-between">
                  <div>
                    <p className="text-sm font-semibold text-slate-900">
                      {b.equipmentName} <span className="text-xs font-normal text-slate-500">({b.departmentCode} • {b.studentName})</span>
                    </p>
                    <p className="text-xs text-slate-500">{b.bookingDate} • {formatTime(b.startTime)}–{formatTime(b.endTime)}</p>
                  </div>
                  <StatusBadge status={b.status} />
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="saas-card p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-slate-900">Live Rule-Based Telemetry</h2>
            <FlaskConical className="h-5 w-5 text-orange-500" />
          </div>
          {telemetry ? (
            <div className="space-y-3 text-sm">
              <div className="rounded-xl border border-slate-200 bg-slate-50 p-3.5">
                <span className="text-xs text-slate-500 block">Equipment Usage Rate</span>
                <span className="text-xl font-bold text-slate-900">{telemetry.equipmentUsageLoad}%</span>
              </div>
              <div className="rounded-xl border border-slate-200 bg-slate-50 p-3.5">
                <span className="text-xs text-slate-500 block">Hardware Health Index</span>
                <span className="text-xl font-bold text-emerald-700">{telemetry.hardwareHealthIndex}%</span>
              </div>
              <div className="rounded-xl border border-orange-200 bg-orange-50/70 p-3.5">
                <span className="text-xs font-medium text-orange-700 block">{telemetry.aiConfidenceLabel || 'Data-Density Confidence'}</span>
                <span className="text-xl font-bold text-orange-600">{telemetry.aiConfidenceIndicator}%</span>
              </div>
              <Link to="/admin/analytics" className="saas-btn-secondary w-full justify-center">
                Explore Full Analytics <CalendarCheck2 className="h-4 w-4" />
              </Link>
            </div>
          ) : (
            <LoadingSkeleton rows={3} />
          )}
        </div>
      </div>
    </div>
  );
}
