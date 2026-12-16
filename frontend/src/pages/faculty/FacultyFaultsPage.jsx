import React, { useEffect, useState, useCallback } from 'react';
import { Plus, AlertTriangle } from 'lucide-react';
import toast from 'react-hot-toast';
import { faultService } from '../../services/faultService';
import { labService } from '../../services/labService';
import { extractErrorMessage } from '../../services/api';
import { useDebounce } from '../../hooks/useDebounce';
import SearchFilterBar from '../../components/common/SearchFilterBar';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import Modal from '../../components/common/Modal';

export default function FacultyFaultsPage() {
  const todayStr = new Date().toISOString().split('T')[0];
  const [faults, setFaults] = useState([]);
  const [equipmentList, setEquipmentList] = useState([]);
  const [severity, setSeverity] = useState('');
  const [status, setStatus] = useState('');
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search, 300);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [modalOpen, setModalOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [form, setForm] = useState({ equipmentId: '', title: '', description: '', category: 'HARDWARE', severity: 'HIGH', reportedDate: todayStr });

  useEffect(() => {
    labService.getAllEquipment({ page: 0, size: 100 }).then((r) => setEquipmentList(r.data?.content || [])).catch(() => {});
  }, []);

  const loadFaults = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await faultService.getFaults({
        severity: severity || undefined,
        status: status || undefined,
        search: debouncedSearch || undefined,
        page,
        size: 10,
      });
      setFaults(res.data?.content || []);
      setTotalPages(res.data?.totalPages || 1);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch department faults.'));
    } finally {
      setLoading(false);
    }
  }, [severity, status, debouncedSearch, page]);

  useEffect(() => {
    loadFaults();
  }, [loadFaults]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await faultService.reportFault({ ...form, equipmentId: Number(form.equipmentId) });
      toast.success('Fault reported and escalated.');
      setModalOpen(false);
      setForm({ equipmentId: '', title: '', description: '', category: 'HARDWARE', severity: 'HIGH', reportedDate: todayStr });
      loadFaults();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Unable to submit fault.'));
    } finally {
      setSubmitting(false);
    }
  };

  const columns = [
    {
      key: 'title',
      header: 'Fault & Reporter',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.title}</p>
          <p className="text-xs text-slate-500">{r.reporterName} ({r.reporterRole}) • {r.reportedDate}</p>
        </div>
      ),
    },
    {
      key: 'equipmentName',
      header: 'Equipment',
      render: (r) => (
        <div>
          <p className="font-medium text-slate-800">{r.equipmentName}</p>
          <p className="text-xs text-slate-500">{r.equipmentAssetCode} • {r.labName}</p>
        </div>
      ),
    },
    { key: 'severity', header: 'Severity', render: (r) => <StatusBadge status={r.severity} /> },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Department Fault Monitor</h1>
          <p className="mt-1 text-sm text-slate-500">Track student-reported and faculty-logged hardware anomalies.</p>
        </div>
        <button type="button" onClick={() => setModalOpen(true)} className="saas-btn-primary">
          <Plus className="h-4 w-4" /> Log Fault
        </button>
      </div>

      <div className="saas-card p-5 space-y-4">
        <SearchFilterBar searchValue={search} onSearchChange={(v) => { setSearch(v); setPage(0); }} searchPlaceholder="Search faults...">
          <select value={severity} onChange={(e) => { setSeverity(e.target.value); setPage(0); }} className="saas-input w-40">
            <option value="">All Severities</option>
            <option value="LOW">LOW</option>
            <option value="MEDIUM">MEDIUM</option>
            <option value="HIGH">HIGH</option>
            <option value="CRITICAL">CRITICAL</option>
          </select>
          <select value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }} className="saas-input w-40">
            <option value="">All Statuses</option>
            <option value="REPORTED">REPORTED</option>
            <option value="IN_PROGRESS">IN_PROGRESS</option>
            <option value="RESOLVED">RESOLVED</option>
          </select>
        </SearchFilterBar>

        <DataTable columns={columns} data={faults} loading={loading} error={error} onRetry={loadFaults} page={page} totalPages={totalPages} totalElements={totalElements} onPageChange={setPage} />
      </div>

      <Modal open={modalOpen} onClose={() => setModalOpen(false)} title="Log Department Equipment Fault" maxWidth="max-w-lg">
        <form onSubmit={handleSubmit} className="space-y-4">
          <select value={form.equipmentId} onChange={(e) => setForm({ ...form, equipmentId: e.target.value })} className="saas-input" required>
            <option value="">-- Select Equipment --</option>
            {equipmentList.map((eq) => <option key={eq.id} value={eq.id}>{eq.name} ({eq.assetCode})</option>)}
          </select>
          <input type="text" placeholder="Fault title *" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} className="saas-input" required />
          <div className="grid grid-cols-2 gap-3">
            <select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} className="saas-input">
              <option value="HARDWARE">HARDWARE</option>
              <option value="ELECTRICAL">ELECTRICAL</option>
              <option value="CALIBRATION">CALIBRATION</option>
              <option value="SAFETY">SAFETY</option>
            </select>
            <select value={form.severity} onChange={(e) => setForm({ ...form, severity: e.target.value })} className="saas-input">
              <option value="LOW">LOW</option>
              <option value="MEDIUM">MEDIUM</option>
              <option value="HIGH">HIGH</option>
              <option value="CRITICAL">CRITICAL</option>
            </select>
          </div>
          <textarea rows={3} placeholder="Description *" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} className="saas-input" required />
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setModalOpen(false)} className="saas-btn-secondary">Cancel</button>
            <button type="submit" disabled={submitting} className="saas-btn-primary"><AlertTriangle className="h-4 w-4" /> Submit</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
