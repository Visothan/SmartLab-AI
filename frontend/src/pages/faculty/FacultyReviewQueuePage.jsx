import React, { useEffect, useState, useCallback } from 'react';
import { Check, X, Play, CheckCheck, QrCode } from 'lucide-react';
import toast from 'react-hot-toast';
import { bookingService } from '../../services/bookingService';
import { extractErrorMessage } from '../../services/api';
import { useDebounce } from '../../hooks/useDebounce';
import SearchFilterBar from '../../components/common/SearchFilterBar';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import Modal from '../../components/common/Modal';
import { formatTime } from '../../utils/formatters';

export default function FacultyReviewQueuePage() {
  const [items, setItems] = useState([]);
  const [statusFilter, setStatusFilter] = useState('PENDING');
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search, 300);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [actionModal, setActionModal] = useState({ open: false, type: null, booking: null, text: '' });
  const [acting, setActing] = useState(false);

  const [qrInput, setQrInput] = useState('');
  const [qrResult, setQrResult] = useState(null);

  const loadQueue = useCallback(async () => {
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
      setError(extractErrorMessage(err, 'Failed to load department review queue.'));
    } finally {
      setLoading(false);
    }
  }, [statusFilter, debouncedSearch, page]);

  useEffect(() => {
    loadQueue();
  }, [loadQueue]);

  const handleSubmitDecision = async (e) => {
    e.preventDefault();
    const { type, booking, text } = actionModal;
    if (type === 'reject' && !text.trim()) {
      toast.error('A rejection reason is mandatory.');
      return;
    }
    setActing(true);
    try {
      if (type === 'approve') {
        await bookingService.approve(booking.id, text.trim() || undefined);
        toast.success('Booking approved and student notified.');
      } else {
        await bookingService.reject(booking.id, text.trim());
        toast.success('Booking rejected with remarks.');
      }
      setActionModal({ open: false, type: null, booking: null, text: '' });
      loadQueue();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Action failed.'));
    } finally {
      setActing(false);
    }
  };

  const handleTransition = async (id, kind) => {
    try {
      if (kind === 'issue') {
        await bookingService.issue(id);
        toast.success('Equipment issued — session marked IN_USE.');
      } else {
        await bookingService.complete(id);
        toast.success('Session marked COMPLETED and equipment released.');
      }
      loadQueue();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Unable to update session state.'));
    }
  };

  const handleVerifyQr = async (e) => {
    e.preventDefault();
    if (!qrInput.trim()) return;
    try {
      const res = await bookingService.verifyQrPass(qrInput.trim());
      setQrResult(res.data);
      toast.success('QR pass verified!');
    } catch (err) {
      setQrResult(null);
      toast.error(extractErrorMessage(err, 'Invalid QR pass code.'));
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
      header: 'Equipment',
      render: (r) => (
        <div>
          <p className="font-medium text-slate-800">{r.equipmentName}</p>
          <p className="text-xs text-slate-500">{r.equipmentAssetCode} • {r.labName}</p>
        </div>
      ),
    },
    {
      key: 'bookingDate',
      header: 'Time Slot',
      render: (r) => (
        <div>
          <p className="font-medium text-slate-800">{r.bookingDate}</p>
          <p className="text-xs text-slate-500">{formatTime(r.startTime)} – {formatTime(r.endTime)}</p>
        </div>
      ),
    },
    {
      key: 'purpose',
      header: 'Purpose',
      render: (r) => <span className="block max-w-xs truncate text-xs text-slate-600">{r.purpose}</span>,
    },
    {
      key: 'status',
      header: 'Status',
      render: (r) => (
        <div className="flex items-center gap-1.5">
          <StatusBadge status={r.status} />
          {r.urgent && <span className="rounded bg-rose-100 px-1.5 py-0.5 text-[10px] font-bold text-rose-700">URGENT</span>}
        </div>
      ),
    },
    {
      key: 'actions',
      header: 'Decision / Handover',
      render: (r) => (
        <div className="flex flex-wrap items-center gap-1.5">
          {r.status === 'PENDING' && (
            <>
              <button
                type="button"
                onClick={() => setActionModal({ open: true, type: 'approve', booking: r, text: '' })}
                className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-2.5 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700"
              >
                <Check className="h-3.5 w-3.5" /> Approve
              </button>
              <button
                type="button"
                onClick={() => setActionModal({ open: true, type: 'reject', booking: r, text: '' })}
                className="inline-flex items-center gap-1 rounded-lg bg-rose-600 px-2.5 py-1.5 text-xs font-semibold text-white hover:bg-rose-700"
              >
                <X className="h-3.5 w-3.5" /> Reject
              </button>
            </>
          )}
          {r.status === 'APPROVED' && (
            <button
              type="button"
              onClick={() => handleTransition(r.id, 'issue')}
              className="inline-flex items-center gap-1 rounded-lg bg-sky-600 px-2.5 py-1.5 text-xs font-semibold text-white hover:bg-sky-700"
            >
              <Play className="h-3.5 w-3.5" /> Issue Equipment
            </button>
          )}
          {r.status === 'IN_USE' && (
            <button
              type="button"
              onClick={() => handleTransition(r.id, 'complete')}
              className="inline-flex items-center gap-1 rounded-lg bg-slate-900 px-2.5 py-1.5 text-xs font-semibold text-white hover:bg-slate-800"
            >
              <CheckCheck className="h-3.5 w-3.5" /> Complete Session
            </button>
          )}
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Faculty Booking Review Queue</h1>
          <p className="mt-1 text-sm text-slate-500">Approve, reject (with mandatory remarks), issue, and complete department lab sessions.</p>
        </div>

        <form onSubmit={handleVerifyQr} className="flex items-center gap-2">
          <div className="relative">
            <QrCode className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="text"
              value={qrInput}
              onChange={(e) => setQrInput(e.target.value)}
              placeholder="Verify QR gate pass..."
              className="saas-input pl-9 w-52"
            />
          </div>
          <button type="submit" className="saas-btn-secondary">Verify</button>
        </form>
      </div>

      {qrResult && (
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-900">
          <div>
            <p className="font-semibold">Gate Pass Validated: {qrResult.qrPassCode}</p>
            <p className="text-xs">{qrResult.studentName} ({qrResult.studentRegisterNumber}) — {qrResult.equipmentName} ({qrResult.bookingDate}, {formatTime(qrResult.startTime)}–{formatTime(qrResult.endTime)})</p>
          </div>
          <StatusBadge status={qrResult.status} />
        </div>
      )}

      <div className="saas-card p-5 space-y-4">
        <SearchFilterBar
          searchValue={search}
          onSearchChange={(v) => { setSearch(v); setPage(0); }}
          searchPlaceholder="Search student, asset, or purpose..."
        >
          <div className="flex flex-wrap gap-1.5">
            {['PENDING', 'APPROVED', 'IN_USE', 'COMPLETED', 'REJECTED', ''].map((st) => (
              <button
                key={st || 'ALL'}
                type="button"
                onClick={() => { setStatusFilter(st); setPage(0); }}
                className={`rounded-xl px-3 py-1.5 text-xs font-semibold transition ${
                  statusFilter === st ? 'bg-slate-900 text-white' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                }`}
              >
                {st ? st.replace('_', ' ') : 'All'}
              </button>
            ))}
          </div>
        </SearchFilterBar>

        <DataTable
          columns={columns}
          data={items}
          loading={loading}
          error={error}
          onRetry={loadQueue}
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          onPageChange={setPage}
          emptyTitle="Review queue is clear"
          emptyDescription="No department reservations match the current filter."
        />
      </div>

      <Modal
        open={actionModal.open}
        onClose={() => setActionModal({ open: false, type: null, booking: null, text: '' })}
        title={actionModal.type === 'approve' ? 'Approve Reservation Request' : 'Reject Reservation Request'}
        subtitle={actionModal.booking ? `${actionModal.booking.studentName} — ${actionModal.booking.equipmentName}` : ''}
        maxWidth="max-w-md"
      >
        <form onSubmit={handleSubmitDecision} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-600">
              {actionModal.type === 'approve' ? 'Faculty Remarks (Optional)' : 'Rejection Reason (Mandatory) *'}
            </label>
            <textarea
              rows={3}
              value={actionModal.text}
              onChange={(e) => setActionModal((p) => ({ ...p, text: e.target.value }))}
              placeholder={actionModal.type === 'approve' ? 'Safety checklist or lab bench instructions...' : 'Specify why this request cannot be approved...'}
              className="saas-input"
              required={actionModal.type === 'reject'}
            />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setActionModal({ open: false, type: null, booking: null, text: '' })} className="saas-btn-secondary">
              Cancel
            </button>
            <button
              type="submit"
              disabled={acting}
              className={`rounded-xl px-4 py-2 text-sm font-semibold text-white transition ${
                actionModal.type === 'approve' ? 'bg-emerald-600 hover:bg-emerald-700' : 'bg-rose-600 hover:bg-rose-700'
              }`}
            >
              {acting ? 'Saving...' : actionModal.type === 'approve' ? 'Confirm Approval' : 'Confirm Rejection'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
