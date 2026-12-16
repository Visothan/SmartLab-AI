import React, { useEffect, useState, useCallback } from 'react';
import { Plus, Edit3, Power, Trash2, Cpu } from 'lucide-react';
import toast from 'react-hot-toast';
import { labService } from '../../services/labService';
import { extractErrorMessage } from '../../services/api';
import { useDebounce } from '../../hooks/useDebounce';
import SearchFilterBar from '../../components/common/SearchFilterBar';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import Modal from '../../components/common/Modal';
import ConfirmDialog from '../../components/common/ConfirmDialog';

const EMPTY_FORM = { departmentId: '', name: '', code: '', location: '', capacity: 30, description: '', status: 'ACTIVE' };

export default function AdminLaboratoriesPage() {
  const [labs, setLabs] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [deptFilter, setDeptFilter] = useState('');
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search, 300);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [formModal, setFormModal] = useState({ open: false, editing: null, data: EMPTY_FORM });
  const [saving, setSaving] = useState(false);
  const [eqModal, setEqModal] = useState({ open: false, lab: null, list: [] });
  const [deleteTarget, setDeleteTarget] = useState(null);

  useEffect(() => {
    labService.getAllDepartments({ page: 0, size: 50 }).then((r) => setDepartments(r.data?.content || [])).catch(() => {});
  }, []);

  const loadLabs = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await labService.getLabs({ departmentId: deptFilter || undefined, search: debouncedSearch || undefined, page, size: 10 });
      setLabs(res.data?.content || []);
      setTotalPages(res.data?.totalPages || 1);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch laboratories.'));
    } finally {
      setLoading(false);
    }
  }, [deptFilter, debouncedSearch, page]);

  useEffect(() => {
    loadLabs();
  }, [loadLabs]);

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = { ...formModal.data, departmentId: Number(formModal.data.departmentId), capacity: Number(formModal.data.capacity) };
      if (formModal.editing) {
        await labService.updateLab(formModal.editing.id, payload);
        toast.success('Laboratory updated.');
      } else {
        await labService.createLab(payload);
        toast.success('Laboratory created.');
      }
      setFormModal({ open: false, editing: null, data: EMPTY_FORM });
      loadLabs();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to save laboratory.'));
    } finally {
      setSaving(false);
    }
  };

  const openLabEquipment = async (lab) => {
    setEqModal({ open: true, lab, list: [] });
    try {
      const res = await labService.getLabEquipment(lab.id, { page: 0, size: 50 });
      setEqModal({ open: true, lab, list: res.data?.content || [] });
    } catch {
      // handled silently
    }
  };

  const columns = [
    {
      key: 'name',
      header: 'Laboratory',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.name}</p>
          <p className="text-xs font-mono text-slate-500">{r.code}</p>
        </div>
      ),
    },
    { key: 'departmentCode', header: 'Department', render: (r) => <span className="font-semibold text-orange-600 text-xs">{r.departmentCode}</span> },
    { key: 'location', header: 'Location & Capacity', render: (r) => <span className="text-xs text-slate-600">{r.location} • {r.capacity} seats</span> },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
    {
      key: 'actions',
      header: 'Actions',
      render: (r) => (
        <div className="flex items-center gap-1.5">
          <button type="button" onClick={() => openLabEquipment(r)} title="View Lab Equipment" className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-50"><Cpu className="h-3.5 w-3.5" /></button>
          <button type="button" onClick={() => setFormModal({ open: true, editing: r, data: { departmentId: String(r.departmentId), name: r.name, code: r.code, location: r.location, capacity: r.capacity, description: r.description || '', status: r.status } })} className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-50"><Edit3 className="h-3.5 w-3.5" /></button>
          <button type="button" onClick={() => labService.toggleLabStatus(r.id).then(loadLabs).catch((e) => toast.error(extractErrorMessage(e)))} className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-50"><Power className="h-3.5 w-3.5" /></button>
          <button type="button" onClick={() => setDeleteTarget(r)} className="rounded-lg border border-rose-200 p-1.5 text-rose-600 hover:bg-rose-50"><Trash2 className="h-3.5 w-3.5" /></button>
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Laboratory Management</h1>
          <p className="mt-1 text-sm text-slate-500">Configure departmental workspaces, seating capacity, location, and equipment assignments.</p>
        </div>
        <button type="button" onClick={() => setFormModal({ open: true, editing: null, data: { ...EMPTY_FORM, departmentId: departments[0]?.id ? String(departments[0].id) : '' } })} className="saas-btn-primary">
          <Plus className="h-4 w-4" /> Add Laboratory
        </button>
      </div>

      <div className="saas-card p-5 space-y-4">
        <SearchFilterBar searchValue={search} onSearchChange={(v) => { setSearch(v); setPage(0); }} searchPlaceholder="Search lab name, code, or location...">
          <select value={deptFilter} onChange={(e) => { setDeptFilter(e.target.value); setPage(0); }} className="saas-input w-48">
            <option value="">All Departments</option>
            {departments.map((d) => <option key={d.id} value={d.id}>{d.name} ({d.code})</option>)}
          </select>
        </SearchFilterBar>
        <DataTable columns={columns} data={labs} loading={loading} error={error} onRetry={loadLabs} page={page} totalPages={totalPages} totalElements={totalElements} onPageChange={setPage} />
      </div>

      <Modal open={formModal.open} onClose={() => setFormModal({ open: false, editing: null, data: EMPTY_FORM })} title={formModal.editing ? 'Edit Laboratory' : 'Add Laboratory'}>
        <form onSubmit={handleSave} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-600">Department *</label>
            <select value={formModal.data.departmentId} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, departmentId: e.target.value } }))} className="saas-input" required>
              <option value="">-- Select Department --</option>
              {departments.map((d) => <option key={d.id} value={d.id}>{d.name} ({d.code})</option>)}
            </select>
          </div>
          <div className="grid grid-cols-3 gap-3">
            <div className="col-span-2">
              <label className="mb-1 block text-xs font-semibold text-slate-600">Laboratory Name *</label>
              <input type="text" value={formModal.data.name} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, name: e.target.value } }))} className="saas-input" required />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Code *</label>
              <input type="text" value={formModal.data.code} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, code: e.target.value.toUpperCase() } }))} className="saas-input" required />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Location *</label>
              <input type="text" value={formModal.data.location} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, location: e.target.value } }))} className="saas-input" required />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Capacity *</label>
              <input type="number" min={1} value={formModal.data.capacity} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, capacity: e.target.value } }))} className="saas-input" required />
            </div>
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setFormModal({ open: false, editing: null, data: EMPTY_FORM })} className="saas-btn-secondary">Cancel</button>
            <button type="submit" disabled={saving} className="saas-btn-primary">{saving ? 'Saving...' : 'Save Laboratory'}</button>
          </div>
        </form>
      </Modal>

      <Modal open={eqModal.open} onClose={() => setEqModal({ open: false, lab: null, list: [] })} title={`Equipment in ${eqModal.lab?.name || ''}`}>
        <div className="space-y-2">
          {eqModal.list.length === 0 ? <p className="text-sm text-slate-500">No equipment assigned to this laboratory yet.</p> : eqModal.list.map((e) => (
            <div key={e.id} className="flex items-center justify-between rounded-xl border border-slate-200 p-3 text-xs">
              <div><p className="font-semibold text-slate-900">{e.name}</p><p className="text-slate-500">{e.assetCode} • {e.category}</p></div>
              <StatusBadge status={e.status} />
            </div>
          ))}
        </div>
      </Modal>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={() => labService.deleteLab(deleteTarget.id).then(() => { toast.success('Laboratory deleted.'); setDeleteTarget(null); loadLabs(); }).catch((e) => toast.error(extractErrorMessage(e)))}
        danger
        title="Delete Laboratory"
        message={`Delete ${deleteTarget?.name}? Laboratories with active equipment cannot be deleted.`}
        confirmLabel="Delete"
      />
    </div>
  );
}
