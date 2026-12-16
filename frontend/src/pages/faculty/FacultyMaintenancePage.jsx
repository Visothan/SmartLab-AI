import React, { useEffect, useState, useCallback } from 'react';
import { ShieldCheck } from 'lucide-react';
import toast from 'react-hot-toast';
import { faultService } from '../../services/faultService';
import { extractErrorMessage } from '../../services/api';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import KpiCard from '../../components/common/KpiCard';
import { Wrench, Clock, CheckCircle2, AlertTriangle } from 'lucide-react';

export default function FacultyMaintenancePage() {
  const [records, setRecords] = useState([]);
  const [dash, setDash] = useState(null);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [recRes, dashRes] = await Promise.all([
        faultService.getMaintenance({ page, size: 10 }),
        faultService.getMaintenanceDashboard(),
      ]);
      setRecords(recRes.data?.content || []);
      setTotalPages(recRes.data?.totalPages || 1);
      setTotalElements(recRes.data?.totalElements || 0);
      setDash(dashRes.data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load department maintenance records.'));
    } finally {
      setLoading(false);
    }
  }, [page]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleVerify = async (id) => {
    try {
      await faultService.verifyMaintenance(id, 'Verified operational by Department Faculty.');
      toast.success('Repair verified and equipment restored to AVAILABLE.');
      loadData();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Verification failed.'));
    }
  };

  const columns = [
    {
      key: 'equipmentName',
      header: 'Asset & Lab',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.equipmentName}</p>
          <p className="text-xs text-slate-500">{r.equipmentAssetCode} • {r.labName}</p>
        </div>
      ),
    },
    { key: 'maintenanceType', header: 'Type', render: (r) => <span className="text-xs font-semibold text-slate-700">{r.maintenanceType}</span> },
    { key: 'technicianName', header: 'Technician', render: (r) => <span className="text-xs">{r.technicianName || 'Unassigned'}</span> },
    { key: 'scheduledDate', header: 'Scheduled', render: (r) => <span className="text-xs">{r.scheduledDate}</span> },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
    {
      key: 'actions',
      header: 'Verification',
      render: (r) =>
        r.status === 'PENDING_VERIFICATION' ? (
          <button type="button" onClick={() => handleVerify(r.id)} className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-2.5 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700">
            <ShieldCheck className="h-3.5 w-3.5" /> Verify & Restore
          </button>
        ) : (
          <span className="text-xs text-slate-400">{r.completionDate || '—'}</span>
        ),
    },
  ];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Department Maintenance Overview</h1>
        <p className="mt-1 text-sm text-slate-500">Monitor scheduled servicing, verify completed repairs, and track overdue preventive work.</p>
      </div>

      {dash && (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <KpiCard title="Open / Active Faults" value={dash.openFaultsCount + dash.inProgressFaultsCount} icon={AlertTriangle} tone="red" />
          <KpiCard title="Upcoming Preventive" value={dash.upcomingPreventiveCount} icon={Clock} tone="blue" />
          <KpiCard title="Pending Verification" value={dash.pendingVerificationCount} icon={Wrench} tone="orange" />
          <KpiCard title="Completed Maintenance" value={dash.completedMaintenanceCount} icon={CheckCircle2} tone="green" />
        </div>
      )}

      <div className="saas-card p-5">
        <DataTable columns={columns} data={records} loading={loading} error={error} onRetry={loadData} page={page} totalPages={totalPages} totalElements={totalElements} onPageChange={setPage} />
      </div>
    </div>
  );
}
