import React, { useEffect, useState, useCallback } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Calendar, Clock, AlertCircle, CheckCircle2 } from 'lucide-react';
import toast from 'react-hot-toast';
import { labService } from '../../services/labService';
import { bookingService } from '../../services/bookingService';
import { extractErrorMessage } from '../../services/api';
import StatusBadge from '../../components/common/StatusBadge';
import { formatTime } from '../../utils/formatters';

export default function StudentBookEquipmentPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  const todayStr = new Date().toISOString().split('T')[0];
  const [equipmentList, setEquipmentList] = useState([]);
  const [bookedSlots, setBookedSlots] = useState([]);
  const [loadingSlots, setLoadingSlots] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState('');

  const [form, setForm] = useState({
    equipmentId: searchParams.get('equipmentId') || '',
    bookingDate: todayStr,
    startTime: '09:00',
    endTime: '11:00',
    purpose: '',
    urgent: false,
  });

  useEffect(() => {
    labService
      .getStudentEquipmentCatalog({ onlyAvailable: true, page: 0, size: 100 })
      .then((res) => {
        const list = res.data?.content || [];
        setEquipmentList(list);
        if (!form.equipmentId && list.length > 0) {
          setForm((prev) => ({ ...prev, equipmentId: String(list[0].id) }));
        }
      })
      .catch((err) => toast.error(extractErrorMessage(err, 'Failed to fetch available equipment.')));
  }, []);

  const loadBookedSlots = useCallback(async () => {
    if (!form.equipmentId || !form.bookingDate) {
      setBookedSlots([]);
      return;
    }
    setLoadingSlots(true);
    try {
      const res = await bookingService.getBookedSlots(form.equipmentId, form.bookingDate);
      setBookedSlots(res.data || []);
    } catch {
      setBookedSlots([]);
    } finally {
      setLoadingSlots(false);
    }
  }, [form.equipmentId, form.bookingDate]);

  useEffect(() => {
    loadBookedSlots();
  }, [loadBookedSlots]);

  const selectedEquipment = equipmentList.find((e) => String(e.id) === String(form.equipmentId));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFormError('');

    if (!form.equipmentId) {
      setFormError('Please select an available equipment item.');
      return;
    }
    if (form.startTime >= form.endTime) {
      setFormError('Start time must be strictly before end time.');
      return;
    }
    if (!form.purpose || form.purpose.trim().length < 5) {
      setFormError('Please enter a project or experiment purpose (minimum 5 characters).');
      return;
    }

    setSubmitting(true);
    try {
      await bookingService.create({
        equipmentId: Number(form.equipmentId),
        bookingDate: form.bookingDate,
        startTime: form.startTime,
        endTime: form.endTime,
        purpose: form.purpose.trim(),
        urgent: form.urgent,
      });
      toast.success('Booking request submitted to department faculty queue!');
      navigate('/student/bookings');
    } catch (err) {
      const msg = extractErrorMessage(err, 'Unable to submit booking.');
      setFormError(msg);
      toast.error(msg);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Reserve Laboratory Equipment</h1>
        <p className="mt-1 text-sm text-slate-500">
          Select an available asset, check real-time slot occupancy, and submit your reservation for faculty approval.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <form onSubmit={handleSubmit} className="saas-card space-y-5 p-6 lg:col-span-2">
          {formError && (
            <div className="flex items-start gap-2 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
              <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
              <span>{formError}</span>
            </div>
          )}

          <div>
            <label className="mb-1.5 block text-xs font-semibold uppercase tracking-wider text-slate-600">
              Authorized Available Equipment *
            </label>
            <select
              value={form.equipmentId}
              onChange={(e) => setForm({ ...form, equipmentId: e.target.value })}
              className="saas-input"
              required
            >
              <option value="">-- Select Available Equipment --</option>
              {equipmentList.map((eq) => (
                <option key={eq.id} value={eq.id}>
                  {eq.name} ({eq.assetCode}) — {eq.labName}
                </option>
              ))}
            </select>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <div>
              <label className="mb-1.5 block text-xs font-semibold uppercase tracking-wider text-slate-600">
                Booking Date *
              </label>
              <input
                type="date"
                min={todayStr}
                value={form.bookingDate}
                onChange={(e) => setForm({ ...form, bookingDate: e.target.value })}
                className="saas-input"
                required
              />
            </div>
            <div>
              <label className="mb-1.5 block text-xs font-semibold uppercase tracking-wider text-slate-600">
                Start Time *
              </label>
              <input
                type="time"
                value={form.startTime}
                onChange={(e) => setForm({ ...form, startTime: e.target.value })}
                className="saas-input"
                required
              />
            </div>
            <div>
              <label className="mb-1.5 block text-xs font-semibold uppercase tracking-wider text-slate-600">
                End Time *
              </label>
              <input
                type="time"
                value={form.endTime}
                onChange={(e) => setForm({ ...form, endTime: e.target.value })}
                className="saas-input"
                required
              />
            </div>
          </div>

          <div>
            <label className="mb-1.5 block text-xs font-semibold uppercase tracking-wider text-slate-600">
              Project / Experiment Purpose *
            </label>
            <textarea
              rows={4}
              value={form.purpose}
              onChange={(e) => setForm({ ...form, purpose: e.target.value })}
              placeholder="Describe the experiment, coursework, or research milestone..."
              className="saas-input"
              required
            />
          </div>

          <label className="flex items-center gap-2.5 text-sm text-slate-700 cursor-pointer">
            <input
              type="checkbox"
              checked={form.urgent}
              onChange={(e) => setForm({ ...form, urgent: e.target.checked })}
              className="rounded text-orange-500 focus:ring-orange-500"
            />
            Mark as Urgent Academic Deadline
          </label>

          <div className="flex justify-end gap-3 border-t border-slate-200 pt-4">
            <button type="button" onClick={() => navigate('/student/equipment')} className="saas-btn-secondary">
              Back to Catalog
            </button>
            <button type="submit" disabled={submitting} className="saas-btn-primary">
              {submitting ? 'Submitting Request...' : 'Submit Booking Request'}
            </button>
          </div>
        </form>

        <div className="space-y-4">
          {selectedEquipment && (
            <div className="saas-card p-5 space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold uppercase tracking-wider text-slate-500">Selected Asset</span>
                <StatusBadge status={selectedEquipment.status} />
              </div>
              <h3 className="text-base font-bold text-slate-900">{selectedEquipment.name}</h3>
              <p className="text-xs text-slate-500">
                {selectedEquipment.assetCode} • {selectedEquipment.labName}
              </p>
              <p className="text-xs text-slate-600">{selectedEquipment.location || selectedEquipment.labLocation}</p>
            </div>
          )}

          <div className="saas-card p-5 space-y-3">
            <div className="flex items-center gap-2">
              <Calendar className="h-4 w-4 text-orange-500" />
              <h3 className="text-sm font-semibold text-slate-900">Occupied Slots ({form.bookingDate})</h3>
            </div>
            <p className="text-xs text-slate-500">
              Concurrency-safe conflict detection blocks overlapping times against active slots below.
            </p>
            {loadingSlots ? (
              <p className="text-xs text-slate-500">Checking live schedule...</p>
            ) : bookedSlots.length === 0 ? (
              <div className="flex items-center gap-2 rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-xs font-medium text-emerald-700">
                <CheckCircle2 className="h-4 w-4" /> All time slots are open on this date.
              </div>
            ) : (
              <div className="space-y-2">
                {bookedSlots.map((slot) => (
                  <div key={slot.id} className="flex items-center justify-between rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs">
                    <span className="inline-flex items-center gap-1.5 font-semibold text-slate-800">
                      <Clock className="h-3.5 w-3.5 text-slate-400" />
                      {formatTime(slot.startTime)} – {formatTime(slot.endTime)}
                    </span>
                    <StatusBadge status={slot.status} />
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
