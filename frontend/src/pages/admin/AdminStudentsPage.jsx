import React, { useEffect, useState, useCallback } from 'react';
import { Plus, Upload, Download, Power, Edit3 } from 'lucide-react';
import toast from 'react-hot-toast';
import { labService } from '../../services/labService';
import { extractErrorMessage } from '../../services/api';
import { useDebounce } from '../../hooks/useDebounce';
import { downloadBlob } from '../../utils/formatters';
import SearchFilterBar from '../../components/common/SearchFilterBar';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import Modal from '../../components/common/Modal';
import CsvImportModal from '../../components/common/CsvImportModal';

const EMPTY_FORM = { departmentId: '', name: '', email: '', registerNumber: '', yearOfStudy: 3, section: 'A', phone: '', status: 'ACTIVE' };

export default function AdminStudentsPage() {
  const [students, setStudents] = useState([]);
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
  const [csvOpen, setCsvOpen] = useState(false);

  useEffect(() => {
    labService.getAllDepartments({ page: 0, size: 50 }).then((r) => setDepartments(r.data?.content || [])).catch(() => {});
  }, []);

  const loadStudents = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await labService.getAllStudents({ search: debouncedSearch || undefined, page, size: 10 });
      setStudents(res.data?.content || []);
      setTotalPages(res.data?.totalPages || 1);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch student records.'));
    } finally {
      setLoading(false);
    }
  }, [debouncedSearch, page]);

  useEffect(() => {
    loadStudents();
  }, [loadStudents]);

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = { ...formModal.data, departmentId: Number(formModal.data.departmentId), yearOfStudy: Number(formModal.data.yearOfStudy) };
      if (formModal.editing) {
        await labService.updateStudent(formModal.editing.id, payload);
        toast.success('Student record updated.');
      } else {
        await labService.createStudent(payload);
        toast.success('Student provisioned.');
      }
      setFormModal({ open: false, editing: null, data: EMPTY_FORM });
      loadStudents();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to save student.'));
    } finally {
      setSaving(false);
    }
  };

  const columns = [
    {
      key: 'name',
      header: 'Student & Register No',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.name}</p>
          <p className="text-xs font-mono text-slate-500">{r.registerNumber}</p>
        </div>
      ),
    },
    { key: 'email', header: 'Email', render: (r) => <span className="text-xs text-slate-600">{r.email}</span> },
    { key: 'departmentCode', header: 'Dept / Year', render: (r) => <span className="text-xs font-medium">{r.departmentCode} • Year {r.yearOfStudy} ({r.section || '—'})</span> },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
    {
      key: 'actions',
      header: 'Actions',
      render: (r) => (
        <div className="flex items-center gap-1.5">
          <button
            type="button"
            onClick={() => setFormModal({ open: true, editing: r, data: { departmentId: String(r.departmentId), name: r.name, email: r.email, registerNumber: r.registerNumber, yearOfStudy: r.yearOfStudy, section: r.section || '', phone: r.phone || '', status: r.status } })}
            className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-50"
          >
            <Edit3 className="h-3.5 w-3.5" />
          </button>
          <button
            type="button"
            onClick={() => labService.toggleStudentStatus(r.id).then(loadStudents).catch((e) => toast.error(extractErrorMessage(e)))}
            className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-50"
            title="Activate / Deactivate"
          >
            <Power className="h-3.5 w-3.5" />
          </button>
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Student Directory</h1>
          <p className="mt-1 text-sm text-slate-500">Manage institutional student profiles, status activations, and bulk CSV imports/exports.</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button type="button" onClick={() => setCsvOpen(true)} className="saas-btn-secondary"><Upload className="h-4 w-4" /> Import CSV</button>
          <button type="button" onClick={() => labService.exportStudentsCsv().then((r) => downloadBlob(r.data, 'smartlab-students.csv')).catch((e) => toast.error(extractErrorMessage(e)))} className="saas-btn-secondary"><Download className="h-4 w-4" /> Export CSV</button>
          <button type="button" onClick={() => setFormModal({ open: true, editing: null, data: { ...EMPTY_FORM, departmentId: departments[0]?.id ? String(departments[0].id) : '' } })} className="saas-btn-primary"><Plus className="h-4 w-4" /> Add Student</button>
        </div>
      </div>

      <div className="saas-card p-5 space-y-4">
        <SearchFilterBar searchValue={search} onSearchChange={(v) => { setSearch(v); setPage(0); }} searchPlaceholder="Search student name, email, or register number..." />
        <DataTable columns={columns} data={students} loading={loading} error={error} onRetry={loadStudents} page={page} totalPages={totalPages} totalElements={totalElements} onPageChange={setPage} />
      </div>

      <Modal open={formModal.open} onClose={() => setFormModal({ open: false, editing: null, data: EMPTY_FORM })} title={formModal.editing ? 'Edit Student' : 'Add Student'}>
        <form onSubmit={handleSave} className="space-y-3">
          <div className="grid grid-cols-2 gap-3">
            <input type="text" placeholder="Full Name *" value={formModal.data.name} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, name: e.target.value } }))} className="saas-input" required />
            <input type="email" placeholder="Institutional Email *" value={formModal.data.email} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, email: e.target.value } }))} className="saas-input" required />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <input type="text" placeholder="Register Number *" value={formModal.data.registerNumber} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, registerNumber: e.target.value } }))} className="saas-input" required />
            <select value={formModal.data.departmentId} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, departmentId: e.target.value } }))} className="saas-input" required>
              <option value="">-- Department --</option>
              {departments.map((d) => <option key={d.id} value={d.id}>{d.name} ({d.code})</option>)}
            </select>
          </div>
          <div className="grid grid-cols-3 gap-3">
            <input type="number" min={1} max={6} placeholder="Year" value={formModal.data.yearOfStudy} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, yearOfStudy: e.target.value } }))} className="saas-input" required />
            <input type="text" placeholder="Section" value={formModal.data.section} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, section: e.target.value } }))} className="saas-input" />
            <input type="text" placeholder="Phone" value={formModal.data.phone} onChange={(e) => setFormModal((p) => ({ ...p, data: { ...p.data, phone: e.target.value } }))} className="saas-input" />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setFormModal({ open: false, editing: null, data: EMPTY_FORM })} className="saas-btn-secondary">Cancel</button>
            <button type="submit" disabled={saving} className="saas-btn-primary">{saving ? 'Saving...' : 'Save Student'}</button>
          </div>
        </form>
      </Modal>

      <CsvImportModal
        open={csvOpen}
        onClose={() => setCsvOpen(false)}
        title="Import Students CSV"
        expectedColumns="departmentCode,name,email,registerNumber,yearOfStudy,section,phone"
        onImport={(fd) => labService.importStudentsCsv(fd)}
        onSuccess={loadStudents}
      />
    </div>
  );
}
