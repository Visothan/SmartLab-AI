import React, { useEffect, useState, useCallback } from 'react';
import { Plus, Upload, Download, FlaskConical } from 'lucide-react';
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

const EMPTY_FORM = { departmentId: '', assignedLabId: '', name: '', email: '', employeeCode: '', designation: 'Assistant Professor', phone: '', status: 'ACTIVE' };

export default function AdminFacultyPage() {
  const [facultyList, setFacultyList] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [labs, setLabs] = useState([]);
  const [deptFilter, setDeptFilter] = useState('');
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search, 300);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [createModal, setCreateModal] = useState({ open: false, data: EMPTY_FORM });
  const [labModal, setLabModal] = useState({ open: false, faculty: null, labId: '' });
  const [saving, setSaving] = useState(false);
  const [csvOpen, setCsvOpen] = useState(false);

  useEffect(() => {
    labService.getAllDepartments({ page: 0, size: 50 }).then((r) => setDepartments(r.data?.content || [])).catch(() => {});
    labService.getLabs({ page: 0, size: 100 }).then((r) => setLabs(r.data?.content || [])).catch(() => {});
  }, []);

  const loadFaculty = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await labService.getAllFaculty({ departmentId: deptFilter || undefined, search: debouncedSearch || undefined, page, size: 10 });
      setFacultyList(res.data?.content || []);
      setTotalPages(res.data?.totalPages || 1);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch faculty records.'));
    } finally {
      setLoading(false);
    }
  }, [deptFilter, debouncedSearch, page]);

  useEffect(() => {
    loadFaculty();
  }, [loadFaculty]);

  const handleCreate = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await labService.createFaculty({
        ...createModal.data,
        departmentId: Number(createModal.data.departmentId),
        assignedLabId: createModal.data.assignedLabId ? Number(createModal.data.assignedLabId) : undefined,
      });
      toast.success('Faculty profile created.');
      setCreateModal({ open: false, data: EMPTY_FORM });
      loadFaculty();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to create faculty.'));
    } finally {
      setSaving(false);
    }
  };

  const handleAssignLab = async (e) => {
    e.preventDefault();
    try {
      await labService.assignFacultyLab(labModal.faculty.id, Number(labModal.labId));
      toast.success('Assigned laboratory updated.');
      setLabModal({ open: false, faculty: null, labId: '' });
      loadFaculty();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to assign laboratory.'));
    }
  };

  const columns = [
    {
      key: 'name',
      header: 'Faculty & Code',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.name}</p>
          <p className="text-xs font-mono text-slate-500">{r.employeeCode} • {r.designation}</p>
        </div>
      ),
    },
    { key: 'email', header: 'Email', render: (r) => <span className="text-xs text-slate-600">{r.email}</span> },
    {
      key: 'departmentCode',
      header: 'Dept / Assigned Lab',
      render: (r) => (
        <div>
          <span className="text-xs font-semibold text-orange-600">{r.departmentCode}</span>
          <p className="text-xs text-slate-500">{r.assignedLabName || 'General Dept Supervision'}</p>
        </div>
      ),
    },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
    {
      key: 'actions',
      header: 'Actions',
      render: (r) => (
        <button
          type="button"
          onClick={() => setLabModal({ open: true, faculty: r, labId: r.assignedLabId ? String(r.assignedLabId) : '' })}
          className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
        >
          <FlaskConical className="h-3.5 w-3.5" /> Assign Lab
        </button>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Faculty Roster</h1>
          <p className="mt-1 text-sm text-slate-500">Manage department faculty approvers, assign laboratories, and import/export rosters.</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button type="button" onClick={() => setCsvOpen(true)} className="saas-btn-secondary"><Upload className="h-4 w-4" /> Import CSV</button>
          <button type="button" onClick={() => labService.exportFacultyCsv({ departmentId: deptFilter || undefined }).then((r) => downloadBlob(r.data, 'smartlab-faculty.csv')).catch((e) => toast.error(extractErrorMessage(e)))} className="saas-btn-secondary"><Download className="h-4 w-4" /> Export CSV</button>
          <button type="button" onClick={() => setCreateModal({ open: true, data: { ...EMPTY_FORM, departmentId: departments[0]?.id ? String(departments[0].id) : '' } })} className="saas-btn-primary"><Plus className="h-4 w-4" /> Add Faculty</button>
        </div>
      </div>

      <div className="saas-card p-5 space-y-4">
        <SearchFilterBar searchValue={search} onSearchChange={(v) => { setSearch(v); setPage(0); }} searchPlaceholder="Search faculty name, code, or email...">
          <select value={deptFilter} onChange={(e) => { setDeptFilter(e.target.value); setPage(0); }} className="saas-input w-44">
            <option value="">All Departments</option>
            {departments.map((d) => <option key={d.id} value={d.id}>{d.code}</option>)}
          </select>
        </SearchFilterBar>
        <DataTable columns={columns} data={facultyList} loading={loading} error={error} onRetry={loadFaculty} page={page} totalPages={totalPages} totalElements={totalElements} onPageChange={setPage} />
      </div>

      <Modal open={createModal.open} onClose={() => setCreateModal({ open: false, data: EMPTY_FORM })} title="Add Faculty Member">
        <form onSubmit={handleCreate} className="space-y-3">
          <div className="grid grid-cols-2 gap-3">
            <input type="text" placeholder="Full Name *" value={createModal.data.name} onChange={(e) => setCreateModal((p) => ({ ...p, data: { ...p.data, name: e.target.value } }))} className="saas-input" required />
            <input type="email" placeholder="Institutional Email *" value={createModal.data.email} onChange={(e) => setCreateModal((p) => ({ ...p, data: { ...p.data, email: e.target.value } }))} className="saas-input" required />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <input type="text" placeholder="Employee Code *" value={createModal.data.employeeCode} onChange={(e) => setCreateModal((p) => ({ ...p, data: { ...p.data, employeeCode: e.target.value } }))} className="saas-input" required />
            <input type="text" placeholder="Designation *" value={createModal.data.designation} onChange={(e) => setCreateModal((p) => ({ ...p, data: { ...p.data, designation: e.target.value } }))} className="saas-input" required />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <select value={createModal.data.departmentId} onChange={(e) => setCreateModal((p) => ({ ...p, data: { ...p.data, departmentId: e.target.value } }))} className="saas-input" required>
              <option value="">-- Department --</option>
              {departments.map((d) => <option key={d.id} value={d.id}>{d.name} ({d.code})</option>)}
            </select>
            <select value={createModal.data.assignedLabId} onChange={(e) => setCreateModal((p) => ({ ...p, data: { ...p.data, assignedLabId: e.target.value } }))} className="saas-input">
              <option value="">Optional Assigned Lab</option>
              {labs.map((l) => <option key={l.id} value={l.id}>{l.name}</option>)}
            </select>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setCreateModal({ open: false, data: EMPTY_FORM })} className="saas-btn-secondary">Cancel</button>
            <button type="submit" disabled={saving} className="saas-btn-primary">{saving ? 'Creating...' : 'Create Faculty'}</button>
          </div>
        </form>
      </Modal>

      <Modal open={labModal.open} onClose={() => setLabModal({ open: false, faculty: null, labId: '' })} title={`Assign Laboratory — ${labModal.faculty?.name || ''}`} maxWidth="max-w-sm">
        <form onSubmit={handleAssignLab} className="space-y-4">
          <select value={labModal.labId} onChange={(e) => setLabModal((p) => ({ ...p, labId: e.target.value }))} className="saas-input" required>
            <option value="">-- Select Department Lab --</option>
            {labs.map((l) => <option key={l.id} value={l.id}>{l.name} ({l.departmentCode})</option>)}
          </select>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setLabModal({ open: false, faculty: null, labId: '' })} className="saas-btn-secondary">Cancel</button>
            <button type="submit" className="saas-btn-primary">Assign Lab</button>
          </div>
        </form>
      </Modal>

      <CsvImportModal
        open={csvOpen}
        onClose={() => setCsvOpen(false)}
        title="Import Faculty CSV"
        expectedColumns="departmentCode,name,email,employeeCode,designation,phone,assignedLabCode"
        onImport={(fd) => labService.importFacultyCsv(fd)}
        onSuccess={loadFaculty}
      />
    </div>
  );
}
