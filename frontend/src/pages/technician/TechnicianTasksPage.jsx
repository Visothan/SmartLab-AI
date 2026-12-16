import React, { useEffect, useState, useCallback } from 'react';
import { Wrench, CheckCircle2, ClipboardEdit } from 'lucide-react';
import toast from 'react-hot-toast';
import { faultService } from '../../services/faultService';
import { extractErrorMessage } from '../../services/api';
import { useDebounce } from '../../hooks/useDebounce';
import SearchFilterBar from '../../components/common/SearchFilterBar';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import Modal from '../../components/common/Modal';

export default function TechnicianTasksPage() {
  const todayStr = new Date().toISOString().split('T')[0];
  const [tasks, setTasks] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search, 300);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [modal, setModal] = useState({ open: false, mode: null, task: null, repairNotes: '', completionNotes: '', completionDate: todayStr });
  const [saving, setSaving] = useState(false);

  const loadTasks = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await faultService.getMyTechnicianTasks({
        status: statusFilter || undefined,
        search: debouncedSearch || undefined,
        page,
        size: 10,
      });
      setTasks(res.data?.content || []);
      setTotalPages(res.data?.totalPages || 1);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch assigned technician tasks.'));
    } finally {
      setLoading(false);
    }
  }, [statusFilter, debouncedSearch, page]);

  useEffect(() => {
    loadTasks();
  }, [loadTasks]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      if (modal.mode === 'progress') {
        await faultService.updateRepairProgress(modal.task.id, modal.repairNotes.trim());
        toast.success('Repair progress updated.');
      } else {
        await faultService.submitRepair(modal.task.id, {
          repairNotes: modal.repairNotes.trim(),
          completionNotes: modal.completionNotes.trim(),
          completionDate: modal.completionDate || todayStr,
        });
        toast.success('Repair completion submitted for administrator verification.');
      }
      setModal({ open: false, mode: null, task: null, repairNotes: '', completionNotes: '', completionDate: todayStr });
      loadTasks();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to save repair update.'));
    } finally {
      setSaving(false);
    }
  };

  const columns = [
    {
      key: 'equipmentName',
      header: 'Equipment & Location',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.equipmentName}</p>
          <p className="text-xs text-slate-500">{r.equipmentAssetCode} • {r.labName} ({r.departmentCode})</p>
        </div>
      ),
    },
    {
      key: 'description',
      header: 'Task Description',
      render: (r) => (
        <div>
          <p className="text-xs font-medium text-slate-800">{r.maintenanceType} • {r.scheduledDate}</p>
          <p className="max-w-xs truncate text-xs text-slate-500">{r.description}</p>
        </div>
      ),
    },
    { key: 'priority', header: 'Priority', render: (r) => <StatusBadge status={r.priority || 'MEDIUM'} /> },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
    {
      key: 'actions',
      header: 'Actions',
      render: (r) => (
        <div className="flex flex-wrap gap-1.5">
          {(r.status === 'SCHEDULED' || r.status === 'IN_PROGRESS') && (
            <>
              <button
                type="button"
                onClick={() => setModal({ open: true, mode: 'progress', task: r, repairNotes: r.repairNotes || '', completionNotes: '', completionDate: todayStr })}
                className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
              >
                <ClipboardEdit className="inline h-3.5 w-3.5 mr-1" /> Log Progress
              </button>
              <button
                type="button"
                onClick={() => setModal({ open: true, mode: 'submit', task: r, repairNotes: r.repairNotes || '', completionNotes: '', completionDate: todayStr })}
                className="rounded-lg bg-emerald-600 px-2.5 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700"
              >
                <CheckCircle2 className="inline h-3.5 w-3.5 mr-1" /> Submit Repair
              </button>
            </>
          )}
          {r.status === 'PENDING_VERIFICATION' && <span className="text-xs text-orange-600 font-medium">Awaiting Admin Sign-off</span>}
          {r.status === 'COMPLETED' && <span className="text-xs text-emerald-700 font-medium">Completed {r.completionDate}</span>}
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-3">
        <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-orange-500 text-white">
          <Wrench className="h-5 w-5" />
        </div>
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Technician Maintenance Workbench</h1>
          <p className="mt-0.5 text-sm text-slate-500">Update repair diagnostics, add technical logs, and submit repairs for verification.</p>
        </div>
      </div>

      <div className="saas-card p-5 space-y-4">
        <SearchFilterBar searchValue={search} onSearchChange={(v) => { setSearch(v); setPage(0); }} searchPlaceholder="Search assigned equipment...">
          <select value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setPage(0); }} className="saas-input w-48">
            <option value="">All Task Statuses</option>
            <option value="SCHEDULED">SCHEDULED</option>
            <option value="IN_PROGRESS">IN_PROGRESS</option>
            <option value="PENDING_VERIFICATION">PENDING_VERIFICATION</option>
            <option value="COMPLETED">COMPLETED</option>
          </select>
        </SearchFilterBar>

        <DataTable columns={columns} data={tasks} loading={loading} error={error} onRetry={loadTasks} page={page} totalPages={totalPages} totalElements={totalElements} onPageChange={setPage} />
      </div>

      <Modal
        open={modal.open}
        onClose={() => setModal({ open: false, mode: null, task: null, repairNotes: '', completionNotes: '', completionDate: todayStr })}
        title={modal.mode === 'progress' ? 'Update Repair Progress' : 'Submit Repair Completion'}
        subtitle={modal.task ? `${modal.task.equipmentName} (${modal.task.equipmentAssetCode})` : ''}
      >
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-600">Repair / Diagnostics Notes *</label>
            <textarea rows={3} value={modal.repairNotes} onChange={(e) => setModal((p) => ({ ...p, repairNotes: e.target.value }))} className="saas-input" required />
          </div>
          {modal.mode === 'submit' && (
            <>
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-600">Completion Summary *</label>
                <textarea rows={2} value={modal.completionNotes} onChange={(e) => setModal((p) => ({ ...p, completionNotes: e.target.value }))} placeholder="Parts replaced, calibration verified..." className="saas-input" required />
              </div>
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-600">Completion Date *</label>
                <input type="date" max={todayStr} value={modal.completionDate} onChange={(e) => setModal((p) => ({ ...p, completionDate: e.target.value }))} className="saas-input" required />
              </div>
            </>
          )}
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setModal({ open: false, mode: null, task: null, repairNotes: '', completionNotes: '', completionDate: todayStr })} className="saas-btn-secondary">Cancel</button>
            <button type="submit" disabled={saving} className="saas-btn-primary">{saving ? 'Saving...' : 'Save Update'}</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
