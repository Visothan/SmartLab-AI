import React, { useEffect, useState, useCallback } from 'react';
import { labService } from '../../services/labService';
import { extractErrorMessage } from '../../services/api';
import { useDebounce } from '../../hooks/useDebounce';
import SearchFilterBar from '../../components/common/SearchFilterBar';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';

export default function FacultyEquipmentPage() {
  const [items, setItems] = useState([]);
  const [labs, setLabs] = useState([]);
  const [labId, setLabId] = useState('');
  const [status, setStatus] = useState('');
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search, 300);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    labService.getLabs({ page: 0, size: 50 }).then((r) => setLabs(r.data?.content || [])).catch(() => {});
  }, []);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await labService.getAllEquipment({
        labId: labId || undefined,
        status: status || undefined,
        search: debouncedSearch || undefined,
        page,
        size: 10,
      });
      setItems(res.data?.content || []);
      setTotalPages(res.data?.totalPages || 1);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch department equipment.'));
    } finally {
      setLoading(false);
    }
  }, [labId, status, debouncedSearch, page]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const columns = [
    {
      key: 'name',
      header: 'Equipment & Asset ID',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.name}</p>
          <p className="text-xs text-slate-500">{r.assetCode} • {r.category}</p>
        </div>
      ),
    },
    {
      key: 'labName',
      header: 'Laboratory',
      render: (r) => (
        <div>
          <p className="font-medium text-slate-800">{r.labName}</p>
          <p className="text-xs text-slate-500">{r.location || r.labLocation}</p>
        </div>
      ),
    },
    { key: 'manufacturer', header: 'Model / Serial', render: (r) => <span className="text-xs text-slate-600">{r.manufacturer || '—'} • {r.serialNumber || '—'}</span> },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
  ];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Department Equipment Inventory</h1>
        <p className="mt-1 text-sm text-slate-500">Live operational status of hardware assets assigned to your department laboratories.</p>
      </div>

      <div className="saas-card p-5 space-y-4">
        <SearchFilterBar searchValue={search} onSearchChange={(v) => { setSearch(v); setPage(0); }} searchPlaceholder="Search by name or asset ID...">
          <select value={labId} onChange={(e) => { setLabId(e.target.value); setPage(0); }} className="saas-input w-44">
            <option value="">All Labs</option>
            {labs.map((l) => <option key={l.id} value={l.id}>{l.name}</option>)}
          </select>
          <select value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }} className="saas-input w-44">
            <option value="">All Statuses</option>
            <option value="AVAILABLE">AVAILABLE</option>
            <option value="IN_USE">IN_USE</option>
            <option value="FAULTY">FAULTY</option>
            <option value="UNDER_MAINTENANCE">UNDER_MAINTENANCE</option>
          </select>
        </SearchFilterBar>

        <DataTable columns={columns} data={items} loading={loading} error={error} onRetry={loadData} page={page} totalPages={totalPages} totalElements={totalElements} onPageChange={setPage} />
      </div>
    </div>
  );
}
