import React, { useEffect, useState, useCallback } from 'react';
import { Link } from 'react-router-dom';
import { QrCode, XCircle, History, CalendarPlus } from 'lucide-react';
import toast from 'react-hot-toast';
import { bookingService } from '../../services/bookingService';
import { extractErrorMessage } from '../../services/api';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import ConfirmDialog from '../../components/common/ConfirmDialog';
import Modal from '../../components/common/Modal';
import { formatTime, formatDateTime } from '../../utils/formatters';

export default function StudentBookingsPage() {
  const [bookings, setBookings] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [cancelTarget, setCancelTarget] = useState(null);
  const [cancelling, setCancelling] = useState(false);

  const [detailModal, setDetailModal] = useState({ open: false, booking: null, audit: [], loadingAudit: false });

  const loadBookings = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await bookingService.getMyBookings({
        status: statusFilter || undefined,
        page,
        size: 10,
      });
      setBookings(res.data?.content || []);
      setTotalPages(res.data?.totalPages || 1);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch bookings.'));
    } finally {
      setLoading(false);
    }
  }, [statusFilter, page]);

  useEffect(() => {
    loadBookings();
  }, [loadBookings]);

  const handleConfirmCancel = async () => {
    if (!cancelTarget) return;
    setCancelling(true);
    try {
      await bookingService.cancel(cancelTarget.id);
      toast.success('Pending booking cancelled.');
      setCancelTarget(null);
      loadBookings();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to cancel booking.'));
    } finally {
      setCancelling(false);
    }
  };

  const openDetails = async (booking) => {
    setDetailModal({ open: true, booking, audit: [], loadingAudit: true });
    try {
      const res = await bookingService.getAuditHistory(booking.id);
      setDetailModal((p) => ({ ...p, audit: res.data || [], loadingAudit: false }));
    } catch {
      setDetailModal((p) => ({ ...p, loadingAudit: false }));
    }
  };

  const columns = [
    {
      key: 'equipmentName',
      header: 'Equipment & Lab',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.equipmentName}</p>
          <p className="text-xs text-slate-500">{r.equipmentAssetCode} • {r.labName}</p>
        </div>
      ),
    },
    {
      key: 'bookingDate',
      header: 'Schedule',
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
        <div>
          <StatusBadge status={r.status} />
          {r.rejectionReason && <p className="mt-1 text-[11px] text-rose-600">Reason: {r.rejectionReason}</p>}
        </div>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      render: (r) => (
        <div className="flex items-center gap-2">
          <button type="button" onClick={() => openDetails(r)} className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50">
            <History className="inline h-3.5 w-3.5 mr-1" /> Track
          </button>
          {r.status === 'PENDING' && (
            <button
              type="button"
              onClick={() => setCancelTarget(r)}
              className="rounded-lg border border-rose-200 bg-rose-50 px-2.5 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-100"
            >
              <XCircle className="inline h-3.5 w-3.5 mr-1" /> Cancel
            </button>
          )}
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">My Reservations</h1>
          <p className="mt-1 text-sm text-slate-500">Track approval status, faculty remarks, QR gate passes, and session completion.</p>
        </div>
        <Link to="/student/book" className="saas-btn-primary">
          <CalendarPlus className="h-4 w-4" /> New Booking
        </Link>
      </div>

      <div className="saas-card p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex flex-wrap gap-2">
            {['', 'PENDING', 'APPROVED', 'IN_USE', 'COMPLETED', 'REJECTED', 'CANCELLED'].map((st) => (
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
        </div>

        <DataTable
          columns={columns}
          data={bookings}
          loading={loading}
          error={error}
          onRetry={loadBookings}
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          onPageChange={setPage}
          emptyTitle="No bookings found"
          emptyDescription="You have no reservations matching the selected status."
        />
      </div>

      <ConfirmDialog
        open={Boolean(cancelTarget)}
        onClose={() => setCancelTarget(null)}
        onConfirm={handleConfirmCancel}
        danger
        loading={cancelling}
        title="Cancel Pending Booking"
        message={cancelTarget ? `Cancel reservation #${cancelTarget.id} for ${cancelTarget.equipmentName} on ${cancelTarget.bookingDate}?` : ''}
        confirmLabel="Yes, Cancel Booking"
      />

      <Modal
        open={detailModal.open}
        onClose={() => setDetailModal((p) => ({ ...p, open: false }))}
        title="Booking Tracking & Audit Trail"
        subtitle={detailModal.booking ? `${detailModal.booking.equipmentName} • ${detailModal.booking.bookingDate}` : ''}
        maxWidth="max-w-xl"
      >
        {detailModal.booking && (
          <div className="space-y-4 text-sm">
            <div className="flex items-center justify-between rounded-xl bg-slate-50 p-3.5 border border-slate-200">
              <div>
                <p className="text-xs text-slate-500">Current Status</p>
                <div className="mt-1"><StatusBadge status={detailModal.booking.status} /></div>
              </div>
              {detailModal.booking.qrPassCode && (
                <div className="text-right">
                  <p className="text-xs text-slate-500 inline-flex items-center gap-1"><QrCode className="h-3.5 w-3.5" /> Lab Gate Pass</p>
                  <p className="font-mono text-xs font-bold text-slate-900 mt-1">{detailModal.booking.qrPassCode}</p>
                </div>
              )}
            </div>

            {detailModal.booking.facultyRemarks && (
              <div className="rounded-xl border border-sky-200 bg-sky-50 p-3 text-xs text-sky-900">
                <strong>Faculty Remarks:</strong> {detailModal.booking.facultyRemarks}
              </div>
            )}
            {detailModal.booking.rejectionReason && (
              <div className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-xs text-rose-800">
                <strong>Rejection Reason:</strong> {detailModal.booking.rejectionReason}
              </div>
            )}

            <div>
              <h4 className="text-xs font-semibold uppercase tracking-wider text-slate-500 mb-2">Audit History</h4>
              {detailModal.loadingAudit ? (
                <p className="text-xs text-slate-500">Loading audit events...</p>
              ) : detailModal.audit.length === 0 ? (
                <p className="text-xs text-slate-500">No audit trail entries found.</p>
              ) : (
                <div className="space-y-2">
                  {detailModal.audit.map((a) => (
                    <div key={a.id} className="rounded-xl border border-slate-200 p-2.5 text-xs">
                      <div className="flex justify-between font-semibold text-slate-800">
                        <span>{a.action}</span>
                        <span className="text-slate-400">{formatDateTime(a.createdAt)}</span>
                      </div>
                      <p className="mt-0.5 text-slate-600">{a.details}</p>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
