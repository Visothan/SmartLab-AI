import React, { useEffect, useState, useCallback } from 'react';
import { Plus, Edit3, Trash2, UserCog, BarChart3, Power } from 'lucide-react';
import toast from 'react-hot-toast';
import { labService } from '../../services/labService';
import { extractErrorMessage } from '../../services/api';
import { useDebounce } from '../../hooks/useDebounce';
import SearchFilterBar from '../../components/common/SearchFilterBar';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import Modal from '../../components/common/Modal';
import ConfirmDialog from '../../components/common/ConfirmDialog';

const EMPTY_FORM = { name: '', code: '', hodName: '', description: '', status: 'ACTIVE' };

export default function AdminDepartmentsPage() {
  const [departments, setDepartments] = useState([]);
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search, 300);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [formModal, setFormModal] = useState({ open: false, editing: null, data: EMPTY_FORM });
  const [saving, setSaving] = useState(false);

  const [hodModal, setHodModal] = useState({ open: false, dept: null, hodName: '' });
  const [statsModal, setStatsModal] = useState({ open: false, dept: null, stats: null });
  const [deleteTarget, setDeleteTarget] = useState(null);

  const loadDepartments = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await labService.getAllDepartments({ search: debouncedSearch || undefined, page, size: 10 });
      setDepartments(res.data?.content || []);
      setTotalPages(res.data?.totalPages || 1);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch departments.'));
    } finally {
      setLoading(false);
    }
  }, [debouncedSearch, page]);

  useEffect(() => {
    loadDepartments();
  }, [loadDepartments]);

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      if (formModal.editing) {
        await labService.updateDepartment(formModal.editing.id, formModal.data);
        toast.success('Department updated.');
      } else {
        await labService.createDepartment(formModal.data);
        toast.success('Department created.');
      }
      setFormModal({ open: false, editing: null, data: EMPTY_FORM });
      loadDepartments();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to save department.'));
    } finally {
      setSaving(false);
    }
  };

  const handleAssignHod = async (e) => {
    e.preventDefault();
    try {
      await labService.assignHod(hodModal.dept.id, hodModal.hodName.trim());
      toast.success('HOD updated.');
      setHodModal({ open: false, dept: null, hodName: '' });
      loadDepartments();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to assign HOD.'));
    }
  };

  const handleToggleStatus = async (dept) => {
    try {
      await labService.toggleDepartmentStatus(dept.id);
      toast.success(`Department ${dept.code} status toggled.`);
      loadDepartments();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to update status.'));
    }
  };

  const handleDelete = async () => {
    try {
      await labService.deleteDepartment(deleteTarget.id);
      toast.success('Department deactivated / removed.');
      setDeleteTarget(null);
      loadDepartments();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Cannot delete department with active dependencies.'));
    }
  };

  const openStats = async (dept) => {
    setStatsModal({ open: true, dept, stats: null });
    try {
      const res = await labService.getDepartmentStats(dept.id);
      setStatsModal({ open: true, dept, stats: res.data });
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Unable to load statistics.'));
    }
  };

  const columns = [
    {
      key: 'name',
      header: 'Department',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.name}</p>
          <p className="text-xs font-mono text-orange-600">{r.code}</p>
        </div>
      ),
    },
    { key: 'hodName', header: 'Head of Department', render: (r) => <span className="text-xs font-medium text-slate-700">{r.hodName || 'Unassigned'}</span> },
    {
      key: 'counts',
      header: 'Labs / Eq / Users',
      render: (r) => (
        <span className="text-xs text-slate-600">{r.labCount} Labs • {r.equipmentCount} Assets • {r.studentCount + r.facultyCount} Users</span>
      ),
    },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
    {
      key: 'actions',
      header: 'Actions',
      render: (r) => (
        <div className="flex flex-wrap items-center gap-1.5">
          <button type="button" onClick={() => openStats(r)} title="View Stats" className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-50"><BarChart3 className="h-3.5 w-3.5" /></button>
          <button type="button" onClick={() => setHodModal({ open: true, dept: r, hodName: r.hodName || '' })} title="Assign HOD" className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-50"><UserCog className="h-3.5 w-3.5" /></button>
          <button type="button" onClick={() => setFormModal({ open: true, editing: r, data: { name: r.name, code: r.code, hodName: r.hodName || '', description: r.description || '', status: r.status } })} title="Edit" className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-50"><Edit3 className="h-3.5 w-3.5" /></button>
          <button type="button" onClick={() => handleToggleStatus(r)} title="Activate / Deactivate" className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-50"><Power className="h-3.5 w-3.5" /></button>
          <button type="button" onClick={() => setDeleteTarget(r)} title="Delete safely" className="rounded-lg border border-rose-200 p-1.5 text-rose-600 hover:bg-rose-50"><Trash2 className="h-3.5 w-3.5" /></button>
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Department Management</h1>
          <p className="mt-1 text-sm text-slate-500">Manage academic departments, assign Heads of Department, and inspect live statistics.</p>
        </div>
        <button type="button" onClick={() => setFormModal({ open: true, editing: null, data: EMPTY_FORM })} className="saas-btn-primary">
          <Plus className="h-4 w-4" /> Add Department
        </button>
      </div>

      <div className="saas-card p-5 space-y-4">
        <SearchFilterBar searchValue={search} onSearchChange={(v) => { setSearch(v); setPage(0); }} searchPlaceholder="Search department name, code, or HOD..." />
        <DataTable columns={columns} data={departments} loading={loading} error={error} onRetry={loadDepartments} page={page} totalPages={totalPages} totalElements={totalElements} onPageChange={setPage} />
      </div>

      <Modal open={formModal.open} onClose={() => setFormModal({ open: false, editing: null, data: EMPTY_FORM })} title={formModal.editing ? 'Edit Department' : 'Create Department'}>
        <form onSubmit={handleSave} className="space-y-4">
          <div className="grid grid-cols-3 gap-3">
            <div className="col-span-2">
              <label className="mb-1 block text-xs font-semibold text-slate-600">Department Name *</label>
              <input type="text" value={formModal.data.name} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, name: e.target.value } }))} className="saas-input" required />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Code *</label>
              <input type="text" value={formModal.data.code} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, code: e.target.value.toUpperCase() } }))} className="saas-input" required />
            </div>
          </div>
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-600">HOD Name</label>
            <input type="text" value={formModal.data.hodName} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, hodName: e.target.value } }))} className="saas-input" />
          </div>
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-600">Description</label>
            <textarea rows={2} value={formModal.data.description} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, description: e.target.value } }))} className="saas-input" />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setFormModal({ open: false, editing: null, data: EMPTY_FORM })} className="saas-btn-secondary">Cancel</button>
            <button type="submit" disabled={saving} className="saas-btn-primary">{saving ? 'Saving...' : 'Save'}</button>
          </div>
        </form>
      </Modal>

      <Modal open={hodModal.open} onClose={() => setHodModal({ open: false, dept: null, hodName: '' })} title={`Assign HOD — ${hodModal.dept?.code || ''}`} maxWidth="max-w-sm">
        <form onSubmit={handleAssignHod} className="space-y-4">
          <input type="text" value={hodModal.hodName} onChange={(e) => setHodModal((p) => ({ ...p, hodName: e.target.value }))} placeholder="Dr. Full Name" className="saas-input" required />
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setHodModal({ open: false, dept: null, hodName: '' })} className="saas-btn-secondary">Cancel</button>
            <button type="submit" className="saas-btn-primary">Assign HOD</button>
          </div>
        </form>
      </Modal>

      <Modal open={statsModal.open} onClose={() => setStatsModal({ open: false, dept: null, stats: null })} title={`Department Statistics — ${statsModal.dept?.name || ''}`}>
        {!statsModal.stats ? (
          <p className="text-sm text-slate-500">Loading telemetry...</p>
        ) : (
          <div className="grid grid-cols-2 gap-3 text-sm sm:grid-cols-3">
            <div className="rounded-xl bg-slate-50 p-3 border border-slate-200"><span className="text-xs text-slate-500 block">Labs (Active)</span><strong>{statsModal.stats.totalLabs} ({statsModal.stats.activeLabs})</strong></div>
            <div className="rounded-xl bg-slate-50 p-3 border border-slate-200"><span className="text-xs text-slate-500 block">Students</span><strong>{statsModal.stats.totalStudents}</strong></div>
            <div className="rounded-xl bg-slate-50 p-3 border border-slate-200"><span className="text-xs text-slate-500 block">Faculty</span><strong>{statsModal.stats.totalFaculty}</strong></div>
            <div className="rounded-xl bg-emerald-50 p-3 border border-emerald-200"><span className="text-xs text-emerald-700 block">Available Assets</span><strong>{statsModal.stats.availableEquipment} / {statsModal.stats.totalEquipment}</strong></div>
            <div className="rounded-xl bg-rose-50 p-3 border border-rose-200"><span className="text-xs text-rose-700 block">Open Faults</span><strong>{statsModal.stats.openFaults}</strong></div>
            <div className="rounded-xl bg-sky-50 p-3 border border-sky-200"><span className="text-xs text-sky-700 block">Active Bookings</span><strong>{statsModal.stats.activeBookings}</strong></div>
          </div>
        )}
      </Modal>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
        danger
        title="Delete / Deactivate Department"
        message={`Safely remove or deactivate ${deleteTarget?.name} (${deleteTarget?.code})? Departments with active laboratories or equipment will be rejected by server validation.`}
        confirmLabel="Confirm Delete"
      />
    </div>
  );
}
