import React, { useEffect, useState, useCallback } from 'react';
import { AlertTriangle, Plus } from 'lucide-react';
import toast from 'react-hot-toast';
import { faultService } from '../../services/faultService';
import { labService } from '../../services/labService';
import { extractErrorMessage } from '../../services/api';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import Modal from '../../components/common/Modal';

export default function StudentFaultsPage() {
  const todayStr = new Date().toISOString().split('T')[0];
  const [faults, setFaults] = useState([]);
  const [equipmentList, setEquipmentList] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [modalOpen, setModalOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [form, setForm] = useState({
    equipmentId: '',
    title: '',
    description: '',
    category: 'HARDWARE',
    severity: 'MEDIUM',
    reportedDate: todayStr,
    imageUrl: '',
  });

  useEffect(() => {
    labService.getStudentEquipmentCatalog({ onlyAvailable: false, page: 0, size: 100 })
      .then((res) => setEquipmentList(res.data?.content || []))
      .catch(() => {});
  }, []);

  const loadFaults = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await faultService.getFaults({ myReportsOnly: true, page, size: 10 });
      setFaults(res.data?.content || []);
      setTotalPages(res.data?.totalPages || 1);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch your fault reports.'));
    } finally {
      setLoading(false);
    }
  }, [page]);

  useEffect(() => {
    loadFaults();
  }, [loadFaults]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!form.equipmentId) {
      toast.error('Please select the affected equipment.');
      return;
    }
    setSubmitting(true);
    try {
      await faultService.reportFault({
        ...form,
        equipmentId: Number(form.equipmentId),
        imageUrl: form.imageUrl.trim() || undefined,
      });
      toast.success('Fault reported. Equipment marked FAULTY and administrators alerted.');
      setModalOpen(false);
      setForm({ equipmentId: '', title: '', description: '', category: 'HARDWARE', severity: 'MEDIUM', reportedDate: todayStr, imageUrl: '' });
      loadFaults();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to report fault.'));
    } finally {
      setSubmitting(false);
    }
  };

  const columns = [
    {
      key: 'title',
      header: 'Fault Summary',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.title}</p>
          <p className="text-xs text-slate-500">{r.category} • Reported {r.reportedDate}</p>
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
    {
      key: 'status',
      header: 'Repair Status',
      render: (r) => (
        <div>
          <StatusBadge status={r.status} />
          {r.resolutionNotes && <p className="mt-1 text-[11px] text-emerald-700">Resolved: {r.resolutionNotes}</p>}
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Fault Reporting & Tracker</h1>
          <p className="mt-1 text-sm text-slate-500">
            Reporting a fault automatically places the equipment on hold (FAULTY) and alerts maintenance teams.
          </p>
        </div>
        <button type="button" onClick={() => setModalOpen(true)} className="saas-btn-primary">
          <Plus className="h-4 w-4" /> Report Equipment Fault
        </button>
      </div>

      <div className="saas-card p-5">
        <DataTable
          columns={columns}
          data={faults}
          loading={loading}
          error={error}
          onRetry={loadFaults}
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          onPageChange={setPage}
          emptyTitle="No fault reports submitted"
          emptyDescription="Any hardware, electrical, or calibration faults you report will appear here."
        />
      </div>

      <Modal open={modalOpen} onClose={() => setModalOpen(false)} title="Report Equipment Fault" subtitle="Equipment will be immediately locked from bookings until repaired." maxWidth="max-w-lg">
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-600">Equipment *</label>
            <select value={form.equipmentId} onChange={(e) => setForm({ ...form, equipmentId: e.target.value })} className="saas-input" required>
              <option value="">-- Select Equipment --</option>
              {equipmentList.map((eq) => (
                <option key={eq.id} value={eq.id}>{eq.name} ({eq.assetCode}) — {eq.labName}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-600">Fault Title *</label>
            <input type="text" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} placeholder="e.g., Power rail voltage drift / GPU thermal shutdown" className="saas-input" minLength={3} required />
          </div>
          <div className="grid grid-cols-3 gap-3">
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Category *</label>
              <select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} className="saas-input">
                <option value="HARDWARE">HARDWARE</option>
                <option value="ELECTRICAL">ELECTRICAL</option>
                <option value="CALIBRATION">CALIBRATION</option>
                <option value="SOFTWARE">SOFTWARE</option>
                <option value="SAFETY">SAFETY</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Severity *</label>
              <select value={form.severity} onChange={(e) => setForm({ ...form, severity: e.target.value })} className="saas-input">
                <option value="LOW">LOW</option>
                <option value="MEDIUM">MEDIUM</option>
                <option value="HIGH">HIGH</option>
                <option value="CRITICAL">CRITICAL</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Observed Date *</label>
              <input type="date" max={todayStr} value={form.reportedDate} onChange={(e) => setForm({ ...form, reportedDate: e.target.value })} className="saas-input" required />
            </div>
          </div>
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-600">Detailed Description *</label>
            <textarea rows={3} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder="Describe symptoms, error codes, or safety observations..." className="saas-input" minLength={5} required />
          </div>
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-600">Optional Evidence / Attachment URL</label>
            <input type="url" value={form.imageUrl} onChange={(e) => setForm({ ...form, imageUrl: e.target.value })} placeholder="https://..." className="saas-input" />
          </div>
          <div className="flex justify-end gap-2.5 pt-2">
            <button type="button" onClick={() => setModalOpen(false)} className="saas-btn-secondary">Cancel</button>
            <button type="submit" disabled={submitting} className="saas-btn-primary">
              <AlertTriangle className="h-4 w-4" /> {submitting ? 'Submitting...' : 'Submit Fault Report'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
