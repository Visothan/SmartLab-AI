import React, { useEffect, useState, useCallback } from 'react';
import { Plus, BellRing, ShieldCheck, AlertTriangle, Clock, Wrench, CheckCircle2 } from 'lucide-react';
import toast from 'react-hot-toast';
import { faultService } from '../../services/faultService';
import { labService } from '../../services/labService';
import { extractErrorMessage } from '../../services/api';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import KpiCard from '../../components/common/KpiCard';
import Modal from '../../components/common/Modal';

export default function AdminMaintenancePage() {
  const todayStr = new Date().toISOString().split('T')[0];
  const [records, setRecords] = useState([]);
  const [dash, setDash] = useState(null);
  const [equipmentList, setEquipmentList] = useState([]);
  const [technicians, setTechnicians] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [schedModal, setSchedModal] = useState(false);
  const [verifyModal, setVerifyModal] = useState({ open: false, item: null, notes: '' });
  const [saving, setSaving] = useState(false);
  const [form, setForm] = useState({ equipmentId: '', technicianId: '', maintenanceType: 'PREVENTIVE', priority: 'MEDIUM', scheduledDate: todayStr, description: '', maintenanceNotes: '' });

  useEffect(() => {
    labService.getAllEquipment({ page: 0, size: 100 }).then((r) => setEquipmentList(r.data?.content || [])).catch(() => {});
    labService.getAllTechnicians({ page: 0, size: 100 }).then((r) => setTechnicians(r.data?.content || [])).catch(() => {});
  }, []);

  const loadAll = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [recRes, dashRes] = await Promise.all([
        faultService.getMaintenance({ status: statusFilter || undefined, page, size: 10 }),
        faultService.getMaintenanceDashboard(),
      ]);
      setRecords(recRes.data?.content || []);
      setTotalPages(recRes.data?.totalPages || 1);
      setTotalElements(recRes.data?.totalElements || 0);
      setDash(dashRes.data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch maintenance data.'));
    } finally {
      setLoading(false);
    }
  }, [statusFilter, page]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleSchedule = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await faultService.scheduleMaintenance({
        ...form,
        equipmentId: Number(form.equipmentId),
        technicianId: form.technicianId ? Number(form.technicianId) : undefined,
      });
      toast.success('Preventive / corrective maintenance scheduled.');
      setSchedModal(false);
      setForm({ equipmentId: '', technicianId: '', maintenanceType: 'PREVENTIVE', priority: 'MEDIUM', scheduledDate: todayStr, description: '', maintenanceNotes: '' });
      loadAll();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to schedule maintenance.'));
    } finally {
      setSaving(false);
    }
  };

  const handleVerify = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await faultService.verifyMaintenance(verifyModal.item.id, verifyModal.notes.trim() || 'Verified and restored by Admin.');
      toast.success('Maintenance verified and equipment restored to AVAILABLE.');
      setVerifyModal({ open: false, item: null, notes: '' });
      loadAll();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Verification failed.'));
    } finally {
      setSaving(false);
    }
  };

  const handleReminders = async () => {
    try {
      const res = await faultService.dispatchReminders();
      toast.success(res.message || 'Maintenance reminders dispatched.');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to dispatch reminders.'));
    }
  };

  const columns = [
    {
      key: 'equipmentName',
      header: 'Asset & Dept',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.equipmentName}</p>
          <p className="text-xs text-slate-500">{r.equipmentAssetCode} • {r.departmentCode} ({r.labName})</p>
        </div>
      ),
    },
    {
      key: 'maintenanceType',
      header: 'Type / Priority',
      render: (r) => (
        <div className="flex items-center gap-1.5">
          <span className="text-xs font-semibold text-slate-700">{r.maintenanceType}</span>
          <StatusBadge status={r.priority || 'MEDIUM'} />
        </div>
      ),
    },
    { key: 'technicianName', header: 'Technician', render: (r) => <span className="text-xs">{r.technicianName || 'Unassigned'}</span> },
    { key: 'scheduledDate', header: 'Scheduled Date', render: (r) => <span className="text-xs">{r.scheduledDate}</span> },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
    {
      key: 'actions',
      header: 'Verification',
      render: (r) =>
        r.status === 'PENDING_VERIFICATION' ? (
          <button
            type="button"
            onClick={() => setVerifyModal({ open: true, item: r, notes: '' })}
            className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-2.5 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700"
          >
            <ShieldCheck className="h-3.5 w-3.5" /> Verify & Restore
          </button>
        ) : (
          <span className="text-xs text-slate-400">{r.completionDate || '—'}</span>
        ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Preventive & Corrective Maintenance</h1>
          <p className="mt-1 text-sm text-slate-500">Schedule preventive maintenance, dispatch overdue alerts, and verify completed repairs before restoring hardware.</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button type="button" onClick={handleReminders} className="saas-btn-secondary"><BellRing className="h-4 w-4" /> Send Reminders</button>
          <button type="button" onClick={() => setSchedModal(true)} className="saas-btn-primary"><Plus className="h-4 w-4" /> Schedule Maintenance</button>
        </div>
      </div>

      {dash && (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <KpiCard title="Overdue Preventive" value={dash.overduePreventiveCount} icon={AlertTriangle} tone="red" />
          <KpiCard title="Upcoming Preventive" value={dash.upcomingPreventiveCount} icon={Clock} tone="blue" />
          <KpiCard title="Pending Verification" value={dash.pendingVerificationCount} icon={Wrench} tone="orange" />
          <KpiCard title="Completed Jobs" value={dash.completedMaintenanceCount} icon={CheckCircle2} tone="green" />
        </div>
      )}

      {dash?.alerts?.length > 0 && (
        <div className="saas-card border-amber-200 bg-amber-50/60 p-4 space-y-2">
          <h3 className="text-xs font-bold uppercase tracking-wider text-amber-800">Active Preventive Reminders & Overdue Alerts</h3>
          <div className="grid grid-cols-1 gap-2 md:grid-cols-2">
            {dash.alerts.map((a, idx) => (
              <div key={idx} className="rounded-xl border border-amber-200 bg-white p-3 text-xs">
                <p className="font-semibold text-slate-900">{a.equipmentName} ({a.assetCode})</p>
                <p className="text-amber-800 mt-0.5">{a.message}</p>
              </div>
            ))}
          </div>
        </div>
      )}

      <div className="saas-card p-5 space-y-4">
        <div className="flex flex-wrap gap-2">
          {['', 'SCHEDULED', 'IN_PROGRESS', 'PENDING_VERIFICATION', 'COMPLETED'].map((st) => (
            <button
              key={st || 'ALL'}
              type="button"
              onClick={() => { setStatusFilter(st); setPage(0); }}
              className={`rounded-xl px-3 py-1.5 text-xs font-semibold ${statusFilter === st ? 'bg-slate-900 text-white' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'}`}
            >
              {st ? st.replace('_', ' ') : 'All'}
            </button>
          ))}
        </div>
        <DataTable columns={columns} data={records} loading={loading} error={error} onRetry={loadAll} page={page} totalPages={totalPages} totalElements={totalElements} onPageChange={setPage} />
      </div>

      <Modal open={schedModal} onClose={() => setSchedModal(false)} title="Schedule Preventive / Corrective Maintenance">
        <form onSubmit={handleSchedule} className="space-y-3">
          <select value={form.equipmentId} onChange={(e) => setForm({ ...form, equipmentId: e.target.value })} className="saas-input" required>
            <option value="">-- Select Equipment --</option>
            {equipmentList.map((eq) => <option key={eq.id} value={eq.id}>{eq.name} ({eq.assetCode})</option>)}
          </select>
          <div className="grid grid-cols-2 gap-3">
            <select value={form.maintenanceType} onChange={(e) => setForm({ ...form, maintenanceType: e.target.value })} className="saas-input">
              <option value="PREVENTIVE">PREVENTIVE</option>
              <option value="CORRECTIVE">CORRECTIVE</option>
              <option value="CALIBRATION">CALIBRATION</option>
            </select>
            <select value={form.priority} onChange={(e) => setForm({ ...form, priority: e.target.value })} className="saas-input">
              <option value="LOW">LOW</option>
              <option value="MEDIUM">MEDIUM</option>
              <option value="HIGH">HIGH</option>
              <option value="CRITICAL">CRITICAL</option>
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <select value={form.technicianId} onChange={(e) => setForm({ ...form, technicianId: e.target.value })} className="saas-input">
              <option value="">Optional Technician</option>
              {technicians.map((t) => <option key={t.id} value={t.id}>{t.name}</option>)}
            </select>
            <input type="date" value={form.scheduledDate} onChange={(e) => setForm({ ...form, scheduledDate: e.target.value })} className="saas-input" required />
          </div>
          <input type="text" placeholder="Task description *" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} className="saas-input" required />
          <textarea rows={2} placeholder="Maintenance checklist / notes" value={form.maintenanceNotes} onChange={(e) => setForm({ ...form, maintenanceNotes: e.target.value })} className="saas-input" />
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setSchedModal(false)} className="saas-btn-secondary">Cancel</button>
            <button type="submit" disabled={saving} className="saas-btn-primary">{saving ? 'Scheduling...' : 'Schedule'}</button>
          </div>
        </form>
      </Modal>

      <Modal open={verifyModal.open} onClose={() => setVerifyModal({ open: false, item: null, notes: '' })} title="Verify Repair & Restore Asset" maxWidth="max-w-md">
        <form onSubmit={handleVerify} className="space-y-4">
          {verifyModal.item && (
            <div className="rounded-xl bg-slate-50 border border-slate-200 p-3 text-xs space-y-1">
              <p><strong>Technician Repair Notes:</strong> {verifyModal.item.repairNotes || '—'}</p>
              <p><strong>Completion Notes:</strong> {verifyModal.item.completionNotes || '—'}</p>
            </div>
          )}
          <textarea rows={3} placeholder="Verification notes..." value={verifyModal.notes} onChange={(e) => setVerifyModal((p) => ({ ...p, notes: e.target.value }))} className="saas-input" />
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setVerifyModal({ open: false, item: null, notes: '' })} className="saas-btn-secondary">Cancel</button>
            <button type="submit" disabled={saving} className="saas-btn-primary">Approve & Restore Asset</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
