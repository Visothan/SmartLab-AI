import React, { useEffect, useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { CalendarPlus, Eye, CheckCircle2, Ban } from 'lucide-react';
import { labService } from '../../services/labService';
import { extractErrorMessage } from '../../services/api';
import { useDebounce } from '../../hooks/useDebounce';
import SearchFilterBar from '../../components/common/SearchFilterBar';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import Modal from '../../components/common/Modal';
import { formatTime } from '../../utils/formatters';

export default function StudentEquipmentPage() {
  const navigate = useNavigate();
  const [items, setItems] = useState([]);
  const [labs, setLabs] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search, 300);
  const [labId, setLabId] = useState('');
  const [onlyAvailable, setOnlyAvailable] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [detailModal, setDetailModal] = useState({ open: false, equipment: null, tab: 'info', bookings: [], faults: [], maintenance: [], loadingHist: false });

  useEffect(() => {
    labService.getLabs({ page: 0, size: 50 }).then((res) => setLabs(res.data?.content || [])).catch(() => {});
  }, []);

  const loadEquipment = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await labService.getStudentEquipmentCatalog({
        onlyAvailable,
        labId: labId || undefined,
        search: debouncedSearch || undefined,
        page,
        size: 10,
      });
      setItems(res.data?.content || []);
      setTotalPages(res.data?.totalPages || 1);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load equipment catalog.'));
    } finally {
      setLoading(false);
    }
  }, [onlyAvailable, labId, debouncedSearch, page]);

  useEffect(() => {
    loadEquipment();
  }, [loadEquipment]);

  const openDetails = async (equipment) => {
    setDetailModal({ open: true, equipment, tab: 'info', bookings: [], faults: [], maintenance: [], loadingHist: true });
    try {
      const [bRes, fRes, mRes] = await Promise.all([
        labService.getEquipmentBookings(equipment.id, { page: 0, size: 5 }),
        labService.getEquipmentFaults(equipment.id, { page: 0, size: 5 }),
        labService.getEquipmentMaintenance(equipment.id, { page: 0, size: 5 }),
      ]);
      setDetailModal((prev) => ({
        ...prev,
        bookings: bRes.data?.content || [],
        faults: fRes.data?.content || [],
        maintenance: mRes.data?.content || [],
        loadingHist: false,
      }));
    } catch {
      setDetailModal((prev) => ({ ...prev, loadingHist: false }));
    }
  };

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
      header: 'Laboratory & Location',
      render: (r) => (
        <div>
          <p className="font-medium text-slate-800">{r.labName}</p>
          <p className="text-xs text-slate-500">{r.location || r.labLocation || 'Main Lab'}</p>
        </div>
      ),
    },
    {
      key: 'manufacturer',
      header: 'Specs / Model',
      render: (r) => (
        <span className="text-xs text-slate-600">{r.manufacturer || '—'} {r.modelNumber ? `• ${r.modelNumber}` : ''}</span>
      ),
    },
    {
      key: 'status',
      header: 'Availability',
      render: (r) => <StatusBadge status={r.status} />,
    },
    {
      key: 'actions',
      header: 'Actions',
      render: (r) => {
        const bookable = r.status === 'AVAILABLE';
        return (
          <div className="flex items-center gap-2">
            <button type="button" onClick={() => openDetails(r)} className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50">
              <Eye className="inline h-3.5 w-3.5 mr-1" /> Details
            </button>
            <button
              type="button"
              disabled={!bookable}
              onClick={() => navigate(`/student/book?equipmentId=${r.id}`)}
              title={bookable ? 'Reserve this equipment' : 'Equipment is currently unavailable for booking'}
              className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1.5 text-xs font-semibold transition ${
                bookable
                  ? 'bg-orange-500 text-white hover:bg-orange-600'
                  : 'cursor-not-allowed bg-slate-100 text-slate-400'
              }`}
            >
              {bookable ? <CalendarPlus className="h-3.5 w-3.5" /> : <Ban className="h-3.5 w-3.5" />}
              {bookable ? 'Book' : 'Blocked'}
            </button>
          </div>
        );
      },
    },
  ];

  const eq = detailModal.equipment;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Department Equipment Catalog</h1>
        <p className="mt-1 text-sm text-slate-500">
          Showing equipment strictly authorized for your department. Faulty or under-maintenance assets cannot be reserved.
        </p>
      </div>

      <div className="saas-card p-5 space-y-4">
        <SearchFilterBar
          searchValue={search}
          onSearchChange={(v) => { setSearch(v); setPage(0); }}
          searchPlaceholder="Search by equipment name or asset ID..."
        >
          <select
            value={labId}
            onChange={(e) => { setLabId(e.target.value); setPage(0); }}
            className="saas-input w-48"
          >
            <option value="">All Department Labs</option>
            {labs.map((l) => (
              <option key={l.id} value={l.id}>{l.name}</option>
            ))}
          </select>
          <label className="inline-flex cursor-pointer items-center gap-2 rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs font-semibold text-slate-700">
            <input
              type="checkbox"
              checked={onlyAvailable}
              onChange={(e) => { setOnlyAvailable(e.target.checked); setPage(0); }}
              className="rounded text-orange-500 focus:ring-orange-500"
            />
            <CheckCircle2 className="h-3.5 w-3.5 text-emerald-600" /> Available Only
          </label>
        </SearchFilterBar>

        <DataTable
          columns={columns}
          data={items}
          loading={loading}
          error={error}
          onRetry={loadEquipment}
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          onPageChange={setPage}
          emptyTitle="No matching equipment found"
          emptyDescription="Try clearing search filters or selecting a different laboratory."
        />
      </div>

      <Modal
        open={detailModal.open}
        onClose={() => setDetailModal((p) => ({ ...p, open: false }))}
        title={eq?.name || 'Equipment Details'}
        subtitle={eq ? `${eq.assetCode} • ${eq.labName} (${eq.departmentCode})` : ''}
        maxWidth="max-w-2xl"
      >
        {eq && (
          <div className="space-y-4">
            <div className="flex flex-wrap gap-2 border-b border-slate-200 pb-3">
              {['info', 'bookings', 'faults', 'maintenance'].map((t) => (
                <button
                  key={t}
                  type="button"
                  onClick={() => setDetailModal((p) => ({ ...p, tab: t }))}
                  className={`rounded-lg px-3 py-1.5 text-xs font-semibold capitalize ${
                    detailModal.tab === t ? 'bg-slate-900 text-white' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                  }`}
                >
                  {t}
                </button>
              ))}
            </div>

            {detailModal.tab === 'info' && (
              <div className="grid grid-cols-2 gap-3 text-sm">
                <div><span className="text-xs text-slate-500 block">Status</span><StatusBadge status={eq.status} /></div>
                <div><span className="text-xs text-slate-500 block">Category</span><span className="font-medium">{eq.category}</span></div>
                <div><span className="text-xs text-slate-500 block">Manufacturer</span><span className="font-medium">{eq.manufacturer || '—'}</span></div>
                <div><span className="text-xs text-slate-500 block">Model / Serial</span><span className="font-medium">{eq.modelNumber || '—'} / {eq.serialNumber || '—'}</span></div>
                <div><span className="text-xs text-slate-500 block">Location</span><span className="font-medium">{eq.location || eq.labLocation || '—'}</span></div>
                <div><span className="text-xs text-slate-500 block">Warranty</span><span className="font-medium">{eq.warrantyDetails || 'Standard'}</span></div>
                <div className="col-span-2"><span className="text-xs text-slate-500 block">Description</span><p className="mt-0.5 text-slate-700">{eq.description || 'No description provided.'}</p></div>
              </div>
            )}

            {detailModal.tab === 'bookings' && (
              <div className="space-y-2">
                {detailModal.bookings.length === 0 ? <p className="text-sm text-slate-500">No recent reservations.</p> : detailModal.bookings.map((b) => (
                  <div key={b.id} className="flex items-center justify-between rounded-xl border border-slate-200 p-3 text-xs">
                    <span>{b.bookingDate} • {formatTime(b.startTime)}–{formatTime(b.endTime)} ({b.studentName})</span>
                    <StatusBadge status={b.status} />
                  </div>
                ))}
              </div>
            )}

            {detailModal.tab === 'faults' && (
              <div className="space-y-2">
                {detailModal.faults.length === 0 ? <p className="text-sm text-slate-500">No fault reports recorded.</p> : detailModal.faults.map((f) => (
                  <div key={f.id} className="flex items-center justify-between rounded-xl border border-slate-200 p-3 text-xs">
                    <div>
                      <p className="font-semibold text-slate-900">{f.title}</p>
                      <p className="text-slate-500">{f.reportedDate} • {f.category}</p>
                    </div>
                    <StatusBadge status={f.status} />
                  </div>
                ))}
              </div>
            )}

            {detailModal.tab === 'maintenance' && (
              <div className="space-y-2">
                {detailModal.maintenance.length === 0 ? <p className="text-sm text-slate-500">No maintenance records.</p> : detailModal.maintenance.map((m) => (
                  <div key={m.id} className="flex items-center justify-between rounded-xl border border-slate-200 p-3 text-xs">
                    <div>
                      <p className="font-semibold text-slate-900">{m.maintenanceType} ({m.scheduledDate})</p>
                      <p className="text-slate-500">{m.description}</p>
                    </div>
                    <StatusBadge status={m.status} />
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </Modal>
    </div>
  );
}
