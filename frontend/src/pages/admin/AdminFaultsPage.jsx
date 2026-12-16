import React, { useEffect, useState, useCallback } from 'react';
import { UserPlus, CheckCircle2 } from 'lucide-react';
import toast from 'react-hot-toast';
import { faultService } from '../../services/faultService';
import { labService } from '../../services/labService';
import { extractErrorMessage } from '../../services/api';
import { useDebounce } from '../../hooks/useDebounce';
import SearchFilterBar from '../../components/common/SearchFilterBar';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import Modal from '../../components/common/Modal';

export default function AdminFaultsPage() {
  const todayStr = new Date().toISOString().split('T')[0];
  const [faults, setFaults] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [technicians, setTechnicians] = useState([]);
  const [deptFilter, setDeptFilter] = useState('');
  const [severityFilter, setSeverityFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search, 300);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [assignModal, setAssignModal] = useState({ open: false, fault: null, technicianId: '', priority: 'HIGH', scheduledDate: todayStr, maintenanceNotes: '' });
  const [resolveModal, setResolveModal] = useState({ open: false, fault: null, resolutionNotes: '' });
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    labService.getAllDepartments({ page: 0, size: 50 }).then((r) => setDepartments(r.data?.content || [])).catch(() => {});
    labService.getAllTechnicians({ page: 0, size: 100 }).then((r) => setTechnicians(r.data?.content || [])).catch(() => {});
  }, []);

  const loadFaults = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await faultService.getFaults({
        departmentId: deptFilter || undefined,
        severity: severityFilter || undefined,
        status: statusFilter || undefined,
        search: debouncedSearch || undefined,
        page,
        size: 10,
      });
      setFaults(res.data?.content || []);
      setTotalPages(res.data?.totalPages || 1);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch institutional fault reports.'));
    } finally {
      setLoading(false);
    }
  }, [deptFilter, severityFilter, statusFilter, debouncedSearch, page]);

  useEffect(() => {
    loadFaults();
  }, [loadFaults]);

  const handleAssign = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await faultService.assignTechnician(assignModal.fault.id, {
        technicianId: Number(assignModal.technicianId),
        priority: assignModal.priority,
        scheduledDate: assignModal.scheduledDate,
        maintenanceNotes: assignModal.maintenanceNotes.trim() || undefined,
      });
      toast.success('Technician assigned and maintenance task created.');
      setAssignModal({ open: false, fault: null, technicianId: '', priority: 'HIGH', scheduledDate: todayStr, maintenanceNotes: '' });
      loadFaults();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to assign technician.'));
    } finally {
      setSaving(false);
    }
  };

  const handleResolve = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await faultService.resolveFault(resolveModal.fault.id, resolveModal.resolutionNotes.trim());
      toast.success('Fault marked RESOLVED.');
      setResolveModal({ open: false, fault: null, resolutionNotes: '' });
      loadFaults();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to resolve fault.'));
    } finally {
      setSaving(false);
    }
  };

  const columns = [
    {
      key: 'title',
      header: 'Fault & Reporter',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.title}</p>
          <p className="text-xs text-slate-500">{r.departmentCode} • {r.reporterName} ({r.reporterRole}) • {r.reportedDate}</p>
        </div>
      ),
    },
    {
      key: 'equipmentName',
      header: 'Asset',
      render: (r) => (
        <div>
          <p className="font-medium text-slate-800">{r.equipmentName}</p>
          <p className="text-xs text-slate-500">{r.equipmentAssetCode} • {r.labName}</p>
        </div>
      ),
    },
    { key: 'severity', header: 'Severity', render: (r) => <StatusBadge status={r.severity} /> },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
    {
      key: 'actions',
      header: 'Triage Actions',
      render: (r) => (
        <div className="flex flex-wrap gap-1.5">
          {r.status === 'REPORTED' && (
            <button
              type="button"
              onClick={() => setAssignModal({ open: true, fault: r, technicianId: technicians[0]?.id ? String(technicians[0].id) : '', priority: r.severity || 'HIGH', scheduledDate: todayStr, maintenanceNotes: '' })}
              className="inline-flex items-center gap-1 rounded-lg bg-orange-500 px-2.5 py-1.5 text-xs font-semibold text-white hover:bg-orange-600"
            >
              <UserPlus className="h-3.5 w-3.5" /> Assign Technician
            </button>
          )}
          {r.status !== 'RESOLVED' && (
            <button
              type="button"
              onClick={() => setResolveModal({ open: true, fault: r, resolutionNotes: '' })}
              className="inline-flex items-center gap-1 rounded-lg border border-emerald-200 bg-emerald-50 px-2.5 py-1.5 text-xs font-semibold text-emerald-700 hover:bg-emerald-100"
            >
              <CheckCircle2 className="h-3.5 w-3.5" /> Resolve
            </button>
          )}
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Fault Management & Triage</h1>
        <p className="mt-1 text-sm text-slate-500">Filter reports by department and severity, assign technicians, and verify repair closures.</p>
      </div>

      <div className="saas-card p-5 space-y-4">
        <SearchFilterBar searchValue={search} onSearchChange={(v) => { setSearch(v); setPage(0); }} searchPlaceholder="Search fault title or equipment...">
          <select value={deptFilter} onChange={(e) => { setDeptFilter(e.target.value); setPage(0); }} className="saas-input w-36">
            <option value="">All Depts</option>
            {departments.map((d) => <option key={d.id} value={d.id}>{d.code}</option>)}
          </select>
          <select value={severityFilter} onChange={(e) => { setSeverityFilter(e.target.value); setPage(0); }} className="saas-input w-40">
            <option value="">All Severities</option>
            <option value="LOW">LOW</option>
            <option value="MEDIUM">MEDIUM</option>
            <option value="HIGH">HIGH</option>
            <option value="CRITICAL">CRITICAL</option>
          </select>
          <select value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setPage(0); }} className="saas-input w-40">
            <option value="">All Statuses</option>
            <option value="REPORTED">REPORTED</option>
            <option value="IN_PROGRESS">IN_PROGRESS</option>
            <option value="RESOLVED">RESOLVED</option>
          </select>
        </SearchFilterBar>
        <DataTable columns={columns} data={faults} loading={loading} error={error} onRetry={loadFaults} page={page} totalPages={totalPages} totalElements={totalElements} onPageChange={setPage} />
      </div>

      <Modal open={assignModal.open} onClose={() => setAssignModal((p) => ({ ...p, open: false }))} title={`Assign Technician — ${assignModal.fault?.equipmentName || ''}`}>
        <form onSubmit={handleAssign} className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-600">Select Technician *</label>
            <select value={assignModal.technicianId} onChange={(e) => setAssignModal((p) => ({ ...p, technicianId: e.target.value }))} className="saas-input" required>
              <option value="">-- Select Technician --</option>
              {technicians.map((t) => <option key={t.id} value={t.id}>{t.name} ({t.specialization})</option>)}
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Priority *</label>
              <select value={assignModal.priority} onChange={(e) => setAssignModal((p) => ({ ...p, priority: e.target.value }))} className="saas-input">
                <option value="LOW">LOW</option>
                <option value="MEDIUM">MEDIUM</option>
                <option value="HIGH">HIGH</option>
                <option value="CRITICAL">CRITICAL</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Scheduled Date *</label>
              <input type="date" value={assignModal.scheduledDate} onChange={(e) => setAssignModal((p) => ({ ...p, scheduledDate: e.target.value }))} className="saas-input" required />
            </div>
          </div>
          <textarea rows={2} placeholder="Diagnostic instructions / maintenance notes..." value={assignModal.maintenanceNotes} onChange={(e) => setAssignModal((p) => ({ ...p, maintenanceNotes: e.target.value }))} className="saas-input" />
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setAssignModal((p) => ({ ...p, open: false }))} className="saas-btn-secondary">Cancel</button>
            <button type="submit" disabled={saving} className="saas-btn-primary">{saving ? 'Assigning...' : 'Assign Task'}</button>
          </div>
        </form>
      </Modal>

      <Modal open={resolveModal.open} onClose={() => setResolveModal((p) => ({ ...p, open: false }))} title="Resolve Fault Report" maxWidth="max-w-md">
        <form onSubmit={handleResolve} className="space-y-4">
          <textarea rows={3} placeholder="Verification / resolution notes *" value={resolveModal.resolutionNotes} onChange={(e) => setResolveModal((p) => ({ ...p, resolutionNotes: e.target.value }))} className="saas-input" minLength={3} required />
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setResolveModal((p) => ({ ...p, open: false }))} className="saas-btn-secondary">Cancel</button>
            <button type="submit" disabled={saving} className="saas-btn-primary">{saving ? 'Resolving...' : 'Confirm Resolution'}</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
