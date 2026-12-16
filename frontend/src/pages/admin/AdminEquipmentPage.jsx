import React, { useEffect, useState, useCallback } from 'react';
import { Plus, Upload, Download, Edit3, Trash2 } from 'lucide-react';
import toast from 'react-hot-toast';
import { labService } from '../../services/labService';
import { extractErrorMessage } from '../../services/api';
import { useDebounce } from '../../hooks/useDebounce';
import { downloadBlob } from '../../utils/formatters';
import SearchFilterBar from '../../components/common/SearchFilterBar';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import Modal from '../../components/common/Modal';
import ConfirmDialog from '../../components/common/ConfirmDialog';
import CsvImportModal from '../../components/common/CsvImportModal';

const EMPTY_FORM = { labId: '', name: '', assetCode: '', serialNumber: '', category: '', manufacturer: '', modelNumber: '', location: '', quantity: 1, purchaseDate: '', warrantyDetails: '', status: 'AVAILABLE' };

export default function AdminEquipmentPage() {
  const [items, setItems] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [labs, setLabs] = useState([]);
  const [deptFilter, setDeptFilter] = useState('');
  const [labFilter, setLabFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search, 300);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [formModal, setFormModal] = useState({ open: false, editing: null, data: EMPTY_FORM });
  const [saving, setSaving] = useState(false);
  const [csvOpen, setCsvOpen] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState(null);

  useEffect(() => {
    labService.getAllDepartments({ page: 0, size: 50 }).then((r) => setDepartments(r.data?.content || [])).catch(() => {});
    labService.getLabs({ page: 0, size: 100 }).then((r) => setLabs(r.data?.content || [])).catch(() => {});
  }, []);

  const loadEquipment = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await labService.getAllEquipment({
        departmentId: deptFilter || undefined,
        labId: labFilter || undefined,
        status: statusFilter || undefined,
        search: debouncedSearch || undefined,
        page,
        size: 10,
      });
      setItems(res.data?.content || []);
      setTotalPages(res.data?.totalPages || 1);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load equipment inventory.'));
    } finally {
      setLoading(false);
    }
  }, [deptFilter, labFilter, statusFilter, debouncedSearch, page]);

  useEffect(() => {
    loadEquipment();
  }, [loadEquipment]);

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        ...formModal.data,
        labId: Number(formModal.data.labId),
        quantity: Number(formModal.data.quantity) || 1,
        assetCode: formModal.data.assetCode?.trim() || undefined,
        purchaseDate: formModal.data.purchaseDate || undefined,
      };
      if (formModal.editing) {
        await labService.updateEquipment(formModal.editing.id, payload);
        toast.success('Equipment updated.');
      } else {
        await labService.createEquipment(payload);
        toast.success('Equipment created.');
      }
      setFormModal({ open: false, editing: null, data: EMPTY_FORM });
      loadEquipment();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to save equipment.'));
    } finally {
      setSaving(false);
    }
  };

  const handleStatusChange = async (id, newStatus) => {
    try {
      await labService.updateEquipmentStatus(id, newStatus);
      toast.success(`Operational status updated to ${newStatus}.`);
      loadEquipment();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to update status.'));
    }
  };

  const handleExport = async () => {
    try {
      const res = await labService.exportEquipmentCsv({ departmentId: deptFilter || undefined });
      downloadBlob(res.data, 'smartlab-equipment.csv');
      toast.success('Equipment CSV exported.');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Export failed.'));
    }
  };

  const columns = [
    {
      key: 'name',
      header: 'Equipment & Asset ID',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.name}</p>
          <p className="text-xs font-mono text-slate-500">{r.assetCode} • {r.category}</p>
        </div>
      ),
    },
    {
      key: 'labName',
      header: 'Dept / Lab',
      render: (r) => (
        <div>
          <p className="text-xs font-semibold text-orange-600">{r.departmentCode}</p>
          <p className="text-xs text-slate-600">{r.labName}</p>
        </div>
      ),
    },
    { key: 'manufacturer', header: 'Manufacturer / Model', render: (r) => <span className="text-xs text-slate-600">{r.manufacturer || '—'} • {r.modelNumber || '—'}</span> },
    {
      key: 'status',
      header: 'Operational Status',
      render: (r) => (
        <select value={r.status} onChange={(e) => handleStatusChange(r.id, e.target.value)} className="rounded-lg border border-slate-200 bg-white px-2 py-1 text-xs font-semibold text-slate-700">
          <option value="AVAILABLE">AVAILABLE</option>
          <option value="IN_USE">IN_USE</option>
          <option value="FAULTY">FAULTY</option>
          <option value="UNDER_MAINTENANCE">UNDER_MAINTENANCE</option>
        </select>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      render: (r) => (
        <div className="flex items-center gap-1.5">
          <button
            type="button"
            onClick={() => setFormModal({ open: true, editing: r, data: { labId: String(r.labId), name: r.name, assetCode: r.assetCode, serialNumber: r.serialNumber || '', category: r.category, manufacturer: r.manufacturer || '', modelNumber: r.modelNumber || '', location: r.location || '', quantity: r.quantity || 1, purchaseDate: r.purchaseDate || '', warrantyDetails: r.warrantyDetails || '', status: r.status } })}
            className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-50"
          >
            <Edit3 className="h-3.5 w-3.5" />
          </button>
          <button type="button" onClick={() => setDeleteTarget(r)} className="rounded-lg border border-rose-200 p-1.5 text-rose-600 hover:bg-rose-50">
            <Trash2 className="h-3.5 w-3.5" />
          </button>
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Equipment & Asset Registry</h1>
          <p className="mt-1 text-sm text-slate-500">Add assets, manage auto-generated asset codes, bulk import CSVs, and adjust operational states.</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button type="button" onClick={() => setCsvOpen(true)} className="saas-btn-secondary"><Upload className="h-4 w-4" /> Import CSV</button>
          <button type="button" onClick={handleExport} className="saas-btn-secondary"><Download className="h-4 w-4" /> Export CSV</button>
          <button type="button" onClick={() => setFormModal({ open: true, editing: null, data: { ...EMPTY_FORM, labId: labs[0]?.id ? String(labs[0].id) : '' } })} className="saas-btn-primary"><Plus className="h-4 w-4" /> Add Equipment</button>
        </div>
      </div>

      <div className="saas-card p-5 space-y-4">
        <SearchFilterBar searchValue={search} onSearchChange={(v) => { setSearch(v); setPage(0); }} searchPlaceholder="Search by name or asset ID...">
          <select value={deptFilter} onChange={(e) => { setDeptFilter(e.target.value); setPage(0); }} className="saas-input w-40">
            <option value="">All Depts</option>
            {departments.map((d) => <option key={d.id} value={d.id}>{d.code}</option>)}
          </select>
          <select value={labFilter} onChange={(e) => { setLabFilter(e.target.value); setPage(0); }} className="saas-input w-44">
            <option value="">All Labs</option>
            {labs.map((l) => <option key={l.id} value={l.id}>{l.name}</option>)}
          </select>
          <select value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setPage(0); }} className="saas-input w-44">
            <option value="">All Statuses</option>
            <option value="AVAILABLE">AVAILABLE</option>
            <option value="IN_USE">IN_USE</option>
            <option value="FAULTY">FAULTY</option>
            <option value="UNDER_MAINTENANCE">UNDER_MAINTENANCE</option>
          </select>
        </SearchFilterBar>
        <DataTable columns={columns} data={items} loading={loading} error={error} onRetry={loadEquipment} page={page} totalPages={totalPages} totalElements={totalElements} onPageChange={setPage} />
      </div>

      <Modal open={formModal.open} onClose={() => setFormModal({ open: false, editing: null, data: EMPTY_FORM })} title={formModal.editing ? 'Edit Equipment Asset' : 'Register New Equipment'} maxWidth="max-w-xl">
        <form onSubmit={handleSave} className="space-y-3">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Laboratory *</label>
              <select value={formModal.data.labId} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, labId: e.target.value } }))} className="saas-input" required>
                <option value="">-- Select Lab --</option>
                {labs.map((l) => <option key={l.id} value={l.id}>{l.name} ({l.departmentCode})</option>)}
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Category *</label>
              <input type="text" value={formModal.data.category} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, category: e.target.value } }))} placeholder="e.g., COMPUTING, EMBEDDED" className="saas-input" required />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Equipment Name *</label>
              <input type="text" value={formModal.data.name} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, name: e.target.value } }))} className="saas-input" required />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Asset ID (Auto if blank)</label>
              <input type="text" value={formModal.data.assetCode} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, assetCode: e.target.value } }))} className="saas-input" />
            </div>
          </div>
          <div className="grid grid-cols-3 gap-3">
            <input type="text" placeholder="Manufacturer" value={formModal.data.manufacturer} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, manufacturer: e.target.value } }))} className="saas-input" />
            <input type="text" placeholder="Model Number" value={formModal.data.modelNumber} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, modelNumber: e.target.value } }))} className="saas-input" />
            <input type="text" placeholder="Serial Number" value={formModal.data.serialNumber} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, serialNumber: e.target.value } }))} className="saas-input" />
          </div>
          <div className="grid grid-cols-3 gap-3">
            <input type="text" placeholder="Location / Rack" value={formModal.data.location} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, location: e.target.value } }))} className="saas-input" />
            <input type="date" value={formModal.data.purchaseDate} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, purchaseDate: e.target.value } }))} className="saas-input" />
            <input type="text" placeholder="Warranty details" value={formModal.data.warrantyDetails} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, warrantyDetails: e.target.value } }))} className="saas-input" />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setFormModal({ open: false, editing: null, data: EMPTY_FORM })} className="saas-btn-secondary">Cancel</button>
            <button type="submit" disabled={saving} className="saas-btn-primary">{saving ? 'Saving...' : 'Save Equipment'}</button>
          </div>
        </form>
      </Modal>

      <CsvImportModal
        open={csvOpen}
        onClose={() => setCsvOpen(false)}
        title="Import Equipment CSV"
        expectedColumns="labCode,name,assetCode,category,manufacturer,modelNumber,serialNumber,location,quantity,status"
        onImport={(fd) => labService.importEquipmentCsv(fd)}
        onSuccess={loadEquipment}
      />

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={() => labService.deleteEquipment(deleteTarget.id).then(() => { toast.success('Equipment deleted.'); setDeleteTarget(null); loadEquipment(); }).catch((e) => toast.error(extractErrorMessage(e)))}
        danger
        title="Delete Equipment Asset"
        message={`Delete ${deleteTarget?.name} (${deleteTarget?.assetCode})?`}
        confirmLabel="Delete"
      />
    </div>
  );
}
