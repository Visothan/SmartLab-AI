import React, { useEffect, useState, useCallback } from 'react';
import { Plus, Wrench } from 'lucide-react';
import toast from 'react-hot-toast';
import { labService } from '../../services/labService';
import { extractErrorMessage } from '../../services/api';
import { useDebounce } from '../../hooks/useDebounce';
import SearchFilterBar from '../../components/common/SearchFilterBar';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import Modal from '../../components/common/Modal';

const EMPTY_FORM = { departmentId: '', name: '', email: '', employeeCode: '', specialization: '', phone: '', status: 'ACTIVE' };

export default function AdminTechniciansPage() {
  const [technicians, setTechnicians] = useState([]);
  const [workload, setWorkload] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search, 300);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [createModal, setCreateModal] = useState({ open: false, data: EMPTY_FORM });
  const [saving, setSaving] = useState(false);

  const loadAll = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [techRes, workRes, deptRes] = await Promise.all([
        labService.getAllTechnicians({ search: debouncedSearch || undefined, page, size: 10 }),
        labService.getTechnicianWorkload(),
        labService.getAllDepartments({ page: 0, size: 50 }),
      ]);
      setTechnicians(techRes.data?.content || []);
      setTotalPages(techRes.data?.totalPages || 1);
      setTotalElements(techRes.data?.totalElements || 0);
      setWorkload(workRes.data || []);
      setDepartments(deptRes.data?.content || []);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch technicians.'));
    } finally {
      setLoading(false);
    }
  }, [debouncedSearch, page]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleCreate = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await labService.createTechnician({
        ...createModal.data,
        departmentId: createModal.data.departmentId ? Number(createModal.data.departmentId) : undefined,
      });
      toast.success('Technician added to maintenance team.');
      setCreateModal({ open: false, data: EMPTY_FORM });
      loadAll();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to create technician.'));
    } finally {
      setSaving(false);
    }
  };

  const columns = [
    {
      key: 'name',
      header: 'Technician & Code',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.name}</p>
          <p className="text-xs font-mono text-slate-500">{r.employeeCode}</p>
        </div>
      ),
    },
    { key: 'specialization', header: 'Specialization', render: (r) => <span className="text-xs font-medium text-slate-700">{r.specialization}</span> },
    { key: 'email', header: 'Contact', render: (r) => <span className="text-xs text-slate-600">{r.email} {r.phone ? `• ${r.phone}` : ''}</span> },
    { key: 'departmentCode', header: 'Dept', render: (r) => <span className="text-xs font-semibold text-orange-600">{r.departmentCode || 'CENTRAL'}</span> },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Technicians & Live Workload</h1>
          <p className="mt-1 text-sm text-slate-500">Manage maintenance engineers and balance repair/preventive workloads.</p>
        </div>
        <button type="button" onClick={() => setCreateModal({ open: true, data: EMPTY_FORM })} className="saas-btn-primary">
          <Plus className="h-4 w-4" /> Add Technician
        </button>
      </div>

      {workload.length > 0 && (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {workload.map((w) => (
            <div key={w.technicianId} className="saas-card p-4 space-y-2">
              <div className="flex items-start justify-between">
                <div>
                  <p className="text-sm font-bold text-slate-900">{w.name}</p>
                  <p className="text-xs text-slate-500">{w.employeeCode} • {w.specialization}</p>
                </div>
                <span className="inline-flex items-center gap-1 rounded-full bg-orange-50 px-2.5 py-0.5 text-xs font-semibold text-orange-700">
                  <Wrench className="h-3 w-3" /> {w.activeTotal} Active
                </span>
              </div>
              <div className="grid grid-cols-4 gap-1.5 text-center text-[11px] pt-1">
                <div className="rounded-lg bg-slate-50 p-1.5"><span className="block text-slate-400">Sched</span><strong>{w.scheduledCount}</strong></div>
                <div className="rounded-lg bg-sky-50 p-1.5"><span className="block text-sky-600">Prog</span><strong>{w.inProgressCount}</strong></div>
                <div className="rounded-lg bg-amber-50 p-1.5"><span className="block text-amber-700">Verify</span><strong>{w.pendingVerificationCount}</strong></div>
                <div className="rounded-lg bg-emerald-50 p-1.5"><span className="block text-emerald-700">Done</span><strong>{w.completedCount}</strong></div>
              </div>
            </div>
          ))}
        </div>
      )}

      <div className="saas-card p-5 space-y-4">
        <SearchFilterBar searchValue={search} onSearchChange={(v) => { setSearch(v); setPage(0); }} searchPlaceholder="Search technician name or specialization..." />
        <DataTable columns={columns} data={technicians} loading={loading} error={error} onRetry={loadAll} page={page} totalPages={totalPages} totalElements={totalElements} onPageChange={setPage} />
      </div>

      <Modal open={createModal.open} onClose={() => setCreateModal({ open: false, data: EMPTY_FORM })} title="Register Maintenance Technician">
        <form onSubmit={handleCreate} className="space-y-3">
          <div className="grid grid-cols-2 gap-3">
            <input type="text" placeholder="Full Name *" value={createModal.data.name} onChange={(e) => setCreateModal((p) => ({ ...p, data: { ...p.data, name: e.target.value } }))} className="saas-input" required />
            <input type="email" placeholder="Email *" value={createModal.data.email} onChange={(e) => setCreateModal((p) => ({ ...p, data: { ...p.data, email: e.target.value } }))} className="saas-input" required />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <input type="text" placeholder="Employee Code *" value={createModal.data.employeeCode} onChange={(e) => setCreateModal((p) => ({ ...p, data: { ...p.data, employeeCode: e.target.value } }))} className="saas-input" required />
            <input type="text" placeholder="Specialization *" value={createModal.data.specialization} onChange={(e) => setCreateModal((p) => ({ ...p, data: { ...p.data, specialization: e.target.value } }))} className="saas-input" required />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <select value={createModal.data.departmentId} onChange={(e) => setCreateModal((p) => ({ ...p, data: { ...p.data, departmentId: e.target.value } }))} className="saas-input">
              <option value="">Central Institutional Team</option>
              {departments.map((d) => <option key={d.id} value={d.id}>{d.code}</option>)}
            </select>
            <input type="text" placeholder="Phone" value={createModal.data.phone} onChange={(e) => setCreateModal((p) => ({ ...p, data: { ...p.data, phone: e.target.value } }))} className="saas-input" />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setCreateModal({ open: false, data: EMPTY_FORM })} className="saas-btn-secondary">Cancel</button>
            <button type="submit" disabled={saving} className="saas-btn-primary">{saving ? 'Saving...' : 'Add Technician'}</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
