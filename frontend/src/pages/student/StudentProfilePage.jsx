import React, { useEffect, useState, useCallback } from 'react';
import { UserCheck, Mail, Building2, BadgeCheck } from 'lucide-react';
import toast from 'react-hot-toast';
import { labService } from '../../services/labService';
import { extractErrorMessage } from '../../services/api';
import ErrorState from '../../components/common/ErrorState';
import { LoadingSkeleton } from '../../components/common/LoadingSkeleton';
import StatusBadge from '../../components/common/StatusBadge';

export default function StudentProfilePage() {
  const [profile, setProfile] = useState(null);
  const [phone, setPhone] = useState('');
  const [section, setSection] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);

  const loadProfile = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await labService.getMyStudentProfile();
      setProfile(res.data);
      setPhone(res.data?.phone || '');
      setSection(res.data?.section || '');
    } catch (err) {
      setError(extractErrorMessage(err, 'Unable to load student profile.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadProfile();
  }, [loadProfile]);

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const res = await labService.updateMyStudentProfile({ phone: phone.trim(), section: section.trim() });
      setProfile(res.data);
      toast.success('Profile updated successfully.');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to update profile.'));
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <LoadingSkeleton rows={5} />;
  if (error) return <ErrorState message={error} onRetry={loadProfile} />;

  return (
    <div className="max-w-3xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Student Profile</h1>
        <p className="mt-1 text-sm text-slate-500">Institutional identity and contact settings enforced by department policies.</p>
      </div>

      {profile && (
        <div className="saas-card p-6 space-y-6">
          <div className="flex flex-col gap-4 border-b border-slate-200 pb-5 sm:flex-row sm:items-center sm:justify-between">
            <div className="flex items-center gap-4">
              <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-orange-500 text-xl font-bold text-white">
                {profile.name?.slice(0, 1).toUpperCase()}
              </div>
              <div>
                <h2 className="text-lg font-bold text-slate-900">{profile.name}</h2>
                <p className="text-sm text-slate-500">Register No: <span className="font-mono font-semibold text-slate-700">{profile.registerNumber}</span></p>
              </div>
            </div>
            <StatusBadge status={profile.status} />
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3 text-sm">
            <div className="rounded-xl border border-slate-200 bg-slate-50 p-3.5">
              <span className="inline-flex items-center gap-1.5 text-xs text-slate-500"><Mail className="h-3.5 w-3.5" /> Email</span>
              <p className="mt-1 font-medium text-slate-900 truncate">{profile.email}</p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-slate-50 p-3.5">
              <span className="inline-flex items-center gap-1.5 text-xs text-slate-500"><Building2 className="h-3.5 w-3.5" /> Department</span>
              <p className="mt-1 font-medium text-slate-900">{profile.departmentName} ({profile.departmentCode})</p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-slate-50 p-3.5">
              <span className="inline-flex items-center gap-1.5 text-xs text-slate-500"><BadgeCheck className="h-3.5 w-3.5" /> Year of Study</span>
              <p className="mt-1 font-medium text-slate-900">Year {profile.yearOfStudy}</p>
            </div>
          </div>

          <form onSubmit={handleSave} className="space-y-4 border-t border-slate-200 pt-5">
            <h3 className="text-sm font-semibold text-slate-900">Editable Contact Details</h3>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-600">Phone Number</label>
                <input type="text" value={phone} onChange={(e) => setPhone(e.target.value)} maxLength={25} placeholder="+91 98765 43210" className="saas-input" />
              </div>
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-600">Section</label>
                <input type="text" value={section} onChange={(e) => setSection(e.target.value)} maxLength={10} placeholder="A" className="saas-input" />
              </div>
            </div>
            <div className="flex justify-end">
              <button type="submit" disabled={saving} className="saas-btn-primary">
                <UserCheck className="h-4 w-4" /> {saving ? 'Saving...' : 'Save Changes'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
