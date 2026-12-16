import React, { useEffect, useState, useCallback } from 'react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid, Cell, PieChart, Pie, Legend } from 'recharts';
import { Activity, ShieldCheck, Cpu, Gauge, Info, TrendingUp, AlertTriangle, Wrench } from 'lucide-react';
import { analyticsService } from '../../services/analyticsService';
import { labService } from '../../services/labService';
import { extractErrorMessage } from '../../services/api';
import KpiCard from '../../components/common/KpiCard';
import StatusBadge from '../../components/common/StatusBadge';
import ErrorState from '../../components/common/ErrorState';
import { CardSkeleton, LoadingSkeleton } from '../../components/common/LoadingSkeleton';

const SEVERITY_COLORS = {
  CRITICAL: '#e11d48',
  HIGH: '#f97316',
  MEDIUM: '#0284c7',
  LOW: '#64748b',
};

export default function AdminAnalyticsPage() {
  const [departments, setDepartments] = useState([]);
  const [deptFilter, setDeptFilter] = useState('');
  const [telemetry, setTelemetry] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    labService.getAllDepartments({ page: 0, size: 50 }).then((r) => setDepartments(r.data?.content || [])).catch(() => {});
  }, []);

  const loadAnalytics = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await analyticsService.getAdminAnalytics({ departmentId: deptFilter || undefined });
      setTelemetry(res.data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to compute live predictive analytics.'));
    } finally {
      setLoading(false);
    }
  }, [deptFilter]);

  useEffect(() => {
    loadAnalytics();
  }, [loadAnalytics]);

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Predictive Maintenance & Analytics Engine</h1>
          <p className="mt-1 text-sm text-slate-500">Rule-based and mathematical indicators computed live from MySQL operational telemetry.</p>
        </div>
        <select value={deptFilter} onChange={(e) => setDeptFilter(e.target.value)} className="saas-input w-56">
          <option value="">All Departments (Institutional)</option>
          {departments.map((d) => <option key={d.id} value={d.id}>{d.name} ({d.code})</option>)}
        </select>
      </div>

      {telemetry?.methodologyNote && (
        <div className="flex items-start gap-3 rounded-2xl border border-sky-200 bg-sky-50/70 px-4 py-3 text-xs text-sky-900">
          <Info className="mt-0.5 h-4 w-4 shrink-0 text-sky-600" />
          <div>
            <p className="font-semibold">{telemetry.aiConfidenceLabel}: {telemetry.aiConfidenceIndicator}%</p>
            <p className="mt-0.5 text-sky-800">{telemetry.methodologyNote}</p>
          </div>
        </div>
      )}

      {error && <ErrorState message={error} onRetry={loadAnalytics} />}

      {loading ? (
        <CardSkeleton count={4} />
      ) : (
        telemetry && (
          <>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
              <KpiCard title="Equipment Usage Rate" value={`${telemetry.equipmentUsageLoad}%`} subtitle={`${telemetry.totalBookingsCount} total bookings (${telemetry.pendingBookingsCount} pending)`} icon={Activity} tone="orange" />
              <KpiCard title="Monitored Assets" value={telemetry.monitoredAssetsCount} subtitle={`${telemetry.availableEquipmentCount} avail • ${telemetry.inUseEquipmentCount} in use`} icon={Cpu} tone="blue" />
              <KpiCard title="Hardware Health Index" value={`${telemetry.hardwareHealthIndex}%`} subtitle={`${telemetry.faultyEquipmentCount} faulty • ${telemetry.underMaintenanceEquipmentCount} maint`} icon={ShieldCheck} tone="green" />
              <KpiCard title="Data-Density Confidence" value={`${telemetry.aiConfidenceIndicator}%`} subtitle={telemetry.aiConfidenceLabel} icon={Gauge} tone="slate" />
            </div>

            <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
              <div className="saas-card p-5 lg:col-span-2">
                <div className="mb-4 flex items-center justify-between">
                  <div>
                    <h2 className="text-base font-semibold text-slate-900">Weekly Demand Distribution (Mon–Sun)</h2>
                    <p className="text-xs text-slate-500">
                      Peak days: <span className="font-semibold text-orange-600">{telemetry.peakDemandDays?.join(', ') || 'None'}</span>
                    </p>
                  </div>
                  <TrendingUp className="h-5 w-5 text-orange-500" />
                </div>
                <div className="h-64 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={telemetry.weeklyDemandSeries || []}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                      <XAxis dataKey="day" tick={{ fontSize: 12 }} />
                      <YAxis allowDecimals={false} tick={{ fontSize: 12 }} />
                      <Tooltip />
                      <Bar dataKey="bookings" name="Reservations" radius={[6, 6, 0, 0]}>
                        {(telemetry.weeklyDemandSeries || []).map((entry, idx) => (
                          <Cell key={idx} fill={entry.peak ? '#f97316' : '#0f172a'} />
                        ))}
                      </Bar>
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </div>

              <div className="saas-card p-5">
                <h2 className="text-base font-semibold text-slate-900">Fault Severity Distribution</h2>
                <p className="text-xs text-slate-500 mb-3">Active faults: {telemetry.activeFaultsCount} • Upcoming maint: {telemetry.upcomingMaintenanceCount}</p>
                <div className="h-60 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <PieChart>
                      <Pie
                        data={(telemetry.faultSeverityDistribution || []).filter((s) => s.count > 0)}
                        dataKey="count"
                        nameKey="severity"
                        cx="50%"
                        cy="50%"
                        innerRadius={45}
                        outerRadius={78}
                        paddingAngle={3}
                      >
                        {(telemetry.faultSeverityDistribution || []).filter((s) => s.count > 0).map((entry, idx) => (
                          <Cell key={idx} fill={SEVERITY_COLORS[entry.severity] || '#64748b'} />
                        ))}
                      </Pie>
                      <Tooltip />
                      <Legend verticalAlign="bottom" height={32} />
                    </PieChart>
                  </ResponsiveContainer>
                </div>
              </div>
            </div>

            {telemetry.departmentComparisons?.length > 0 && (
              <div className="saas-card p-5">
                <h2 className="text-base font-semibold text-slate-900 mb-1">Department-Wise Usage & Health Comparison</h2>
                <p className="text-xs text-slate-500 mb-4">Comparative usage rates and hardware health index across departments</p>
                <div className="h-64 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={telemetry.departmentComparisons}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                      <XAxis dataKey="departmentCode" tick={{ fontSize: 12 }} />
                      <YAxis domain={[0, 100]} tick={{ fontSize: 12 }} />
                      <Tooltip />
                      <Legend />
                      <Bar dataKey="usageRate" name="Usage Rate %" fill="#f97316" radius={[4, 4, 0, 0]} />
                      <Bar dataKey="healthIndex" name="Health Index %" fill="#10b981" radius={[4, 4, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </div>
            )}

            <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
              <div className="saas-card p-5 space-y-4">
                <h2 className="text-base font-semibold text-slate-900">Demand Forecast & Frequent Assets</h2>
                {telemetry.demandForecast && (
                  <div className="space-y-3">
                    <p className="rounded-xl bg-slate-50 border border-slate-200 p-3 text-xs text-slate-700 leading-relaxed">
                      {telemetry.demandForecast.summary}
                    </p>
                    <div className="grid grid-cols-3 gap-2 text-center text-xs">
                      <div className="rounded-xl border border-slate-200 p-2.5"><span className="text-slate-500 block">Avg/Day</span><strong>{telemetry.demandForecast.averageBookingsPerDay}</strong></div>
                      <div className="rounded-xl border border-slate-200 p-2.5"><span className="text-slate-500 block">Last 14d</span><strong>{telemetry.demandForecast.recent14DayBookings}</strong></div>
                      <div className="rounded-xl border border-slate-200 p-2.5"><span className="text-slate-500 block">Trend</span><strong>{telemetry.demandForecast.trendPercent}%</strong></div>
                    </div>
                    <div className="space-y-1.5">
                      <p className="text-xs font-semibold text-slate-600">Top Requested Equipment</p>
                      {(telemetry.demandForecast.frequentlyRequestedEquipment || []).map((item) => (
                        <div key={item.equipmentId} className="flex items-center justify-between rounded-lg border border-slate-100 bg-slate-50 px-3 py-2 text-xs">
                          <span className="font-medium text-slate-800">{item.equipmentName} ({item.assetCode})</span>
                          <span className="font-bold text-orange-600">{item.totalRequests} req</span>
                        </div>
                      ))}
                    </div>
                  </div>
                )}
              </div>

              <div className="saas-card p-5 space-y-3">
                <h2 className="text-base font-semibold text-slate-900">Rule-Based Prescriptive Recommendations</h2>
                {(telemetry.prescriptiveRecommendations || []).length === 0 ? (
                  <p className="text-sm text-slate-500">All monitored metrics are within nominal thresholds.</p>
                ) : (
                  telemetry.prescriptiveRecommendations.map((rec, i) => (
                    <div key={i} className="rounded-xl border border-slate-200 bg-slate-50 p-3.5 text-xs">
                      <div className="flex items-center justify-between">
                        <span className="font-bold text-slate-900 flex items-center gap-1.5">
                          <AlertTriangle className="h-3.5 w-3.5 text-orange-500" /> {rec.title}
                        </span>
                        <StatusBadge status={rec.severity} />
                      </div>
                      <p className="mt-1.5 text-slate-600">{rec.recommendation}</p>
                    </div>
                  ))
                )}
              </div>
            </div>

            <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
              <div className="saas-card p-5 space-y-3">
                <div className="flex items-center justify-between">
                  <h2 className="text-base font-semibold text-slate-900">Asset Utilization Load</h2>
                  <Activity className="h-4 w-4 text-slate-400" />
                </div>
                <div className="space-y-2 max-h-72 overflow-y-auto">
                  {(telemetry.assetUtilizationLoad || []).map((a) => (
                    <div key={a.equipmentId} className="rounded-xl border border-slate-200 p-3 text-xs">
                      <div className="flex justify-between font-semibold text-slate-800">
                        <span>{a.equipmentName} ({a.assetCode})</span>
                        <span className={a.heavilyUtilized ? 'text-orange-600' : 'text-slate-600'}>{a.utilizationPercent}% load</span>
                      </div>
                      <p className="text-slate-500 mt-0.5">{a.departmentCode} • {a.bookingCount} bookings • {a.reservedMinutes} min reserved</p>
                    </div>
                  ))}
                </div>
              </div>

              <div className="saas-card p-5 space-y-3">
                <div className="flex items-center justify-between">
                  <h2 className="text-base font-semibold text-slate-900">Technician Triage Priority Queue</h2>
                  <Wrench className="h-4 w-4 text-slate-400" />
                </div>
                <div className="space-y-2 max-h-72 overflow-y-auto">
                  {(telemetry.technicianPriorityQueue || []).length === 0 ? (
                    <p className="text-sm text-slate-500">No active fault reports in technician queue.</p>
                  ) : (
                    telemetry.technicianPriorityQueue.map((q) => (
                      <div key={q.faultId} className="flex items-center justify-between rounded-xl border border-slate-200 p-3 text-xs">
                        <div>
                          <p className="font-semibold text-slate-900">{q.title}</p>
                          <p className="text-slate-500">{q.equipmentName} ({q.assetCode}) • Rule: {q.triageRuleMatched}</p>
                        </div>
                        <StatusBadge status={q.severity} />
                      </div>
                    ))
                  )}
                </div>
              </div>
            </div>
          </>
        )
      )}
    </div>
  );
}
