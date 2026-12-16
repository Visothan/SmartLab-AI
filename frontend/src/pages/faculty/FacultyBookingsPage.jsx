import React, { useEffect, useState, useCallback } from 'react';
import { History, Play, CheckCheck } from 'lucide-react';
import toast from 'react-hot-toast';
import { bookingService } from '../../services/bookingService';
import { extractErrorMessage } from '../../services/api';
import { useDebounce } from '../../hooks/useDebounce';
import SearchFilterBar from '../../components/common/SearchFilterBar';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import Modal from '../../components/common/Modal';
import { formatTime, formatDateTime } from '../../utils/formatters';

export default function FacultyBookingsPage() {
  const [items, setItems] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search, 300);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [auditModal, setAuditModal] = useState({ open: false, booking: null, logs: [] });

  const loadBookings = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await bookingService.getReviewQueue({
        status: statusFilter || undefined,
        search: debouncedSearch || undefined,
        page,
        size: 10,
      });
      setItems(res.data?.content || []);
      setTotalPages(res.data?.totalPages || 1);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch department bookings.'));
    } finally {
      setLoading(false);
    }
  }, [statusFilter, debouncedSearch, page]);

  useEffect(() => {
    loadBookings();
  }, [loadBookings]);

  const handleTransition = async (id, action) => {
    try {
      if (action === 'issue') await bookingService.issue(id);
      else await bookingService.complete(id);
      toast.success(action === 'issue' ? 'Equipment issued.' : 'Session completed.');
      loadBookings();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Action failed.'));
    }
  };

  const openAudit = async (b) => {
    setAuditModal({ open: true, booking: b, logs: [] });
    try {
      const res = await bookingService.getAuditHistory(b.id);
      setAuditModal({ open: true, booking: b, logs: res.data || [] });
    } catch {
      // handled silently
    }
  };

  const columns = [
    {
      key: 'studentName',
      header: 'Student',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.studentName}</p>
          <p className="text-xs text-slate-500">{r.studentRegisterNumber}</p>
        </div>
      ),
    },
    {
      key: 'equipmentName',
      header: 'Equipment & Lab',
      render: (r) => (
        <div>
          <p className="font-medium text-slate-800">{r.equipmentName}</p>
          <p className="text-xs text-slate-500">{r.equipmentAssetCode} • {r.labName}</p>
        </div>
      ),
    },
    {
      key: 'bookingDate',
      header: 'Date & Slot',
      render: (r) => (
        <span className="text-xs text-slate-700">{r.bookingDate} ({formatTime(r.startTime)}–{formatTime(r.endTime)})</span>
      ),
    },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
    {
      key: 'actions',
      header: 'Actions',
      render: (r) => (
        <div className="flex items-center gap-1.5">
          {r.status === 'APPROVED' && (
            <button type="button" onClick={() => handleTransition(r.id, 'issue')} className="rounded-lg bg-sky-600 px-2.5 py-1.5 text-xs font-semibold text-white hover:bg-sky-700">
              <Play className="inline h-3.5 w-3.5 mr-1" /> Issue
            </button>
          )}
          {r.status === 'IN_USE' && (
            <button type="button" onClick={() => handleTransition(r.id, 'complete')} className="rounded-lg bg-slate-900 px-2.5 py-1.5 text-xs font-semibold text-white hover:bg-slate-800">
              <CheckCheck className="inline h-3.5 w-3.5 mr-1" /> Complete
            </button>
          )}
          <button type="button" onClick={() => openAudit(r)} className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50">
            <History className="inline h-3.5 w-3.5 mr-1" /> Audit
          </button>
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Department Bookings Ledger</h1>
        <p className="mt-1 text-sm text-slate-500">Full historical and active bookings across your department.</p>
      </div>

      <div className="saas-card p-5 space-y-4">
        <SearchFilterBar searchValue={search} onSearchChange={(v) => { setSearch(v); setPage(0); }} searchPlaceholder="Search student or equipment...">
          <select value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setPage(0); }} className="saas-input w-44">
            <option value="">All Statuses</option>
            <option value="PENDING">PENDING</option>
            <option value="APPROVED">APPROVED</option>
            <option value="IN_USE">IN_USE</option>
            <option value="COMPLETED">COMPLETED</option>
            <option value="REJECTED">REJECTED</option>
            <option value="CANCELLED">CANCELLED</option>
          </select>
        </SearchFilterBar>

        <DataTable columns={columns} data={items} loading={loading} error={error} onRetry={loadBookings} page={page} totalPages={totalPages} totalElements={totalElements} onPageChange={setPage} />
      </div>

      <Modal open={auditModal.open} onClose={() => setAuditModal({ open: false, booking: null, logs: [] })} title="Booking Audit Trail" maxWidth="max-w-lg">
        <div className="space-y-2">
          {auditModal.logs.length === 0 ? <p className="text-sm text-slate-500">No audit logs recorded.</p> : auditModal.logs.map((l) => (
            <div key={l.id} className="rounded-xl border border-slate-200 p-3 text-xs">
              <div className="flex justify-between font-semibold text-slate-800">
                <span>{l.action}</span>
                <span className="text-slate-400">{formatDateTime(l.createdAt)}</span>
              </div>
              <p className="mt-1 text-slate-600">{l.details}</p>
            </div>
          ))}
        </div>
      </Modal>
    </div>
  );
}
