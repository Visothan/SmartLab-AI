import React, { useEffect, useState, useCallback } from 'react';
import { Link } from 'react-router-dom';
import { CalendarCheck2, Clock, CheckCircle2, AlertTriangle, Cpu, FlaskConical, ArrowRight } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { analyticsService } from '../../services/analyticsService';
import { labService } from '../../services/labService';
import { extractErrorMessage } from '../../services/api';
import KpiCard from '../../components/common/KpiCard';
import StatusBadge from '../../components/common/StatusBadge';
import ErrorState from '../../components/common/ErrorState';
import { CardSkeleton, LoadingSkeleton } from '../../components/common/LoadingSkeleton';
import { formatTime } from '../../utils/formatters';

export default function StudentDashboard() {
  const { user } = useAuth();
  const [summary, setSummary] = useState(null);
  const [labs, setLabs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [dashRes, labsRes] = await Promise.all([
        analyticsService.getStudentDashboard(),
        labService.getLabs({ page: 0, size: 6 }),
      ]);
      setSummary(dashRes.data);
      setLabs(labsRes.data?.content || []);
    } catch (err) {
      setError(extractErrorMessage(err, 'Unable to load student dashboard.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Welcome back, {user?.name}</h1>
          <p className="mt-1 text-sm text-slate-500">
            Department of <span className="font-semibold text-orange-600">{user?.departmentCode || 'Authorized'}</span> — Real-time equipment availability & booking activity
          </p>
        </div>
        <div className="flex flex-wrap gap-2.5">
          <Link to="/student/equipment" className="saas-btn-secondary">
            <Cpu className="h-4 w-4" /> Browse Equipment
          </Link>
          <Link to="/student/book" className="saas-btn-primary">
            <CalendarCheck2 className="h-4 w-4" /> Reserve Equipment
          </Link>
        </div>
      </div>

      {error && <ErrorState message={error} onRetry={loadData} />}

      {loading ? (
        <CardSkeleton count={4} />
      ) : (
        summary && (
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <KpiCard title="Total Bookings" value={summary.totalBookings} subtitle="All submitted reservations" icon={CalendarCheck2} tone="blue" />
            <KpiCard title="Active Bookings" value={summary.activeBookings} subtitle="Pending, approved or in use" icon={Clock} tone="orange" />
            <KpiCard title="Completed Sessions" value={summary.completedBookings} subtitle="Finished lab sessions" icon={CheckCircle2} tone="green" />
            <KpiCard title="Reported Faults" value={summary.reportedFaults} subtitle="Issues flagged by you" icon={AlertTriangle} tone="red" />
          </div>
        )
      )}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <div className="saas-card p-5 lg:col-span-2">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <h2 className="text-base font-semibold text-slate-900">Recent Reservations</h2>
              <p className="text-xs text-slate-500">Live booking statuses from your department queue</p>
            </div>
            <Link to="/student/bookings" className="inline-flex items-center gap-1 text-xs font-semibold text-orange-600 hover:text-orange-700">
              View All <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>

          {loading ? (
            <LoadingSkeleton rows={4} />
          ) : !summary?.recentActivity?.length ? (
            <div className="rounded-xl border border-dashed border-slate-200 bg-slate-50 p-8 text-center text-sm text-slate-500">
              No reservations yet. Reserve department equipment to get started.
            </div>
          ) : (
            <div className="divide-y divide-slate-100">
              {summary.recentActivity.map((b) => (
                <div key={b.id} className="flex flex-col gap-2 py-3 sm:flex-row sm:items-center sm:justify-between">
                  <div>
                    <p className="text-sm font-semibold text-slate-900">
                      {b.equipmentName} <span className="text-xs font-normal text-slate-500">({b.equipmentAssetCode})</span>
                    </p>
                    <p className="text-xs text-slate-500">
                      {b.labName} • {b.bookingDate} • {formatTime(b.startTime)}–{formatTime(b.endTime)}
                    </p>
                  </div>
                  <StatusBadge status={b.status} />
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="saas-card p-5">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <h2 className="text-base font-semibold text-slate-900">Department Laboratories</h2>
              <p className="text-xs text-slate-500">Authorized workspaces in {user?.departmentCode}</p>
            </div>
            <FlaskConical className="h-5 w-5 text-orange-500" />
          </div>

          {loading ? (
            <LoadingSkeleton rows={3} />
          ) : labs.length === 0 ? (
            <p className="text-sm text-slate-500">No active laboratories found.</p>
          ) : (
            <div className="space-y-3">
              {labs.map((lab) => (
                <div key={lab.id} className="rounded-xl border border-slate-200 bg-slate-50/70 p-3.5">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <p className="text-sm font-semibold text-slate-900">{lab.name}</p>
                      <p className="text-xs text-slate-500">{lab.code} • {lab.location}</p>
                    </div>
                    <StatusBadge status={lab.status} />
                  </div>
                  <p className="mt-2 text-xs text-slate-600">Capacity: {lab.capacity} seats</p>
                </div>
              ))}
            </div>
          )}

          <div className="mt-4 border-t border-slate-200 pt-4">
            <Link to="/student/faults" className="flex w-full items-center justify-center gap-1.5 rounded-xl border border-rose-200 bg-rose-50 px-3 py-2 text-xs font-semibold text-rose-700 hover:bg-rose-100">
              <AlertTriangle className="h-4 w-4" /> Report Faulty Equipment
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
}
