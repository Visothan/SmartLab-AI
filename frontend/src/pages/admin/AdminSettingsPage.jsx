import React, { useEffect, useState, useCallback } from 'react';
import { Save, MessageSquareReply, Smartphone } from 'lucide-react';
import toast from 'react-hot-toast';
import { analyticsService } from '../../services/analyticsService';
import { extractErrorMessage } from '../../services/api';
import Modal from '../../components/common/Modal';
import { formatDateTime } from '../../utils/formatters';

export default function AdminSettingsPage() {
  const [settings, setSettings] = useState({
    institutionName: '',
    operatingHoursStart: '08:00',
    operatingHoursEnd: '18:00',
    maxBookingHours: 4,
    emailAlertsEnabled: true,
    smsSimulatorEnabled: true,
  });
  const [messages, setMessages] = useState([]);
  const [smsLogs, setSmsLogs] = useState([]);
  const [saving, setSaving] = useState(false);
  const [replyModal, setReplyModal] = useState({ open: false, msg: null, text: '' });

  const loadAll = useCallback(async () => {
    try {
      const [setRes, msgRes, smsRes] = await Promise.all([
        analyticsService.getSettings(),
        analyticsService.getContactMessages({ page: 0, size: 10 }),
        analyticsService.getSmsSimulatorLogs(),
      ]);
      if (setRes.data) setSettings(setRes.data);
      setMessages(msgRes.data?.content || []);
      setSmsLogs(smsRes.data || []);
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to load system settings.'));
    }
  }, []);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleSaveSettings = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const res = await analyticsService.updateSettings({
        ...settings,
        maxBookingHours: Number(settings.maxBookingHours),
      });
      setSettings(res.data);
      toast.success('System settings saved to database.');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to update settings.'));
    } finally {
      setSaving(false);
    }
  };

  const handleSendReply = async (e) => {
    e.preventDefault();
    try {
      await analyticsService.replyContactMessage(replyModal.msg.id, replyModal.text.trim());
      toast.success('Reply saved and email notification dispatched.');
      setReplyModal({ open: false, msg: null, text: '' });
      loadAll();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to send reply.'));
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">System Settings & Communications</h1>
        <p className="mt-1 text-sm text-slate-500">Configure laboratory hours, alert channels, SMS test-simulator logs, and support inbox.</p>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <form onSubmit={handleSaveSettings} className="saas-card p-6 space-y-4">
          <h2 className="text-base font-semibold text-slate-900">Institutional Configuration</h2>
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-600">Institution Name *</label>
            <input type="text" value={settings.institutionName} onChange={(e) => setSettings({ ...settings, institutionName: e.target.value })} className="saas-input" required />
          </div>
          <div className="grid grid-cols-3 gap-3">
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Opens At</label>
              <input type="time" value={settings.operatingHoursStart} onChange={(e) => setSettings({ ...settings, operatingHoursStart: e.target.value })} className="saas-input" required />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Closes At</label>
              <input type="time" value={settings.operatingHoursEnd} onChange={(e) => setSettings({ ...settings, operatingHoursEnd: e.target.value })} className="saas-input" required />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-600">Max Booking (hrs)</label>
              <input type="number" min={1} max={12} value={settings.maxBookingHours} onChange={(e) => setSettings({ ...settings, maxBookingHours: e.target.value })} className="saas-input" required />
            </div>
          </div>
          <div className="space-y-2 pt-2 text-sm">
            <label className="flex items-center gap-2.5 cursor-pointer">
              <input type="checkbox" checked={settings.emailAlertsEnabled} onChange={(e) => setSettings({ ...settings, emailAlertsEnabled: e.target.checked })} className="rounded text-orange-500" />
              Enable Asynchronous Gmail SMTP Email Alerts
            </label>
            <label className="flex items-center gap-2.5 cursor-pointer">
              <input type="checkbox" checked={settings.smsSimulatorEnabled} onChange={(e) => setSettings({ ...settings, smsSimulatorEnabled: e.target.checked })} className="rounded text-orange-500" />
              Enable Twilio SMS Test-Simulator Logging
            </label>
          </div>
          <div className="flex justify-end pt-2">
            <button type="submit" disabled={saving} className="saas-btn-primary">
              <Save className="h-4 w-4" /> {saving ? 'Saving...' : 'Save Configuration'}
            </button>
          </div>
        </form>

        <div className="saas-card p-6 space-y-3">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-base font-semibold text-slate-900">Twilio SMS Test-Simulator Feed</h2>
              <p className="text-xs text-slate-500">Simulated SMS payloads (never claimed as physically delivered unless live Twilio is enabled)</p>
            </div>
            <Smartphone className="h-5 w-5 text-orange-500" />
          </div>
          <div className="space-y-2 max-h-64 overflow-y-auto">
            {smsLogs.length === 0 ? (
              <p className="text-sm text-slate-500">No simulated SMS messages captured in this session yet.</p>
            ) : (
              smsLogs.map((log, i) => (
                <div key={i} className="rounded-xl border border-slate-200 bg-slate-50 p-3 text-xs">
                  <div className="flex justify-between font-semibold text-slate-800">
                    <span>To: {log.recipient} ({log.status})</span>
                    <span className="text-slate-400">{formatDateTime(log.timestamp)}</span>
                  </div>
                  <p className="mt-1 text-slate-600">{log.body}</p>
                </div>
              ))
            )}
          </div>
        </div>
      </div>

      <div className="saas-card p-6 space-y-4">
        <h2 className="text-base font-semibold text-slate-900">Support & Contact Inbox</h2>
        {messages.length === 0 ? (
          <p className="text-sm text-slate-500">No contact inquiries submitted.</p>
        ) : (
          <div className="divide-y divide-slate-200">
            {messages.map((m) => (
              <div key={m.id} className="flex flex-col gap-2 py-3 sm:flex-row sm:items-center sm:justify-between">
                <div>
                  <p className="text-sm font-semibold text-slate-900">{m.subject} <span className="text-xs font-normal text-slate-500">— {m.name} ({m.email})</span></p>
                  <p className="text-xs text-slate-600 mt-0.5">{m.message}</p>
                  {m.replyMessage && <p className="mt-1 text-xs text-emerald-700">Replied: {m.replyMessage}</p>}
                </div>
                <button type="button" onClick={() => setReplyModal({ open: true, msg: m, text: m.replyMessage || '' })} className="saas-btn-secondary shrink-0">
                  <MessageSquareReply className="h-4 w-4" /> Reply
                </button>
              </div>
            ))}
          </div>
        )}
      </div>

      <Modal open={replyModal.open} onClose={() => setReplyModal({ open: false, msg: null, text: '' })} title={`Reply to ${replyModal.msg?.name || ''}`}>
        <form onSubmit={handleSendReply} className="space-y-4">
          <textarea rows={4} placeholder="Write response..." value={replyModal.text} onChange={(e) => setReplyModal((p) => ({ ...p, text: e.target.value }))} className="saas-input" required />
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setReplyModal({ open: false, msg: null, text: '' })} className="saas-btn-secondary">Cancel</button>
            <button type="submit" className="saas-btn-primary">Send Reply</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
