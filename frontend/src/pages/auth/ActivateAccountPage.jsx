import React, { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { ShieldCheck, Send } from 'lucide-react';
import toast from 'react-hot-toast';
import { authService } from '../../services/authService';
import { extractErrorMessage } from '../../services/api';

export default function ActivateAccountPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const [email, setEmail] = useState(location.state?.email || '');
  const [otpCode, setOtpCode] = useState('');
  const [sending, setSending] = useState(false);
  const [verifying, setVerifying] = useState(false);

  const handleSendOtp = async () => {
    if (!email.trim()) {
      toast.error('Please enter your institutional email');
      return;
    }
    setSending(true);
    try {
      await authService.sendOtp({ email: email.trim(), purpose: 'ACTIVATION' });
      toast.success('Verification OTP sent to your email');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to send OTP'));
    } finally {
      setSending(false);
    }
  };

  const handleVerify = async (e) => {
    e.preventDefault();
    setVerifying(true);
    try {
      await authService.verifyOtp({ email: email.trim(), otpCode: otpCode.trim(), purpose: 'ACTIVATION' });
      toast.success('Account activated! You can now sign in.');
      navigate('/login');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'OTP verification failed'));
    } finally {
      setVerifying(false);
    }
  };

  return (
    <div className="mx-auto flex min-h-[80vh] max-w-md items-center px-4 py-12">
      <div className="w-full rounded-2xl border border-slate-800 bg-slate-900 p-7 shadow-2xl">
        <h1 className="text-2xl font-bold text-white">Activate Account (OTP)</h1>
        <p className="mt-1 text-xs text-slate-400">Enter the 6-digit verification code dispatched to your email.</p>

        <form onSubmit={handleVerify} className="mt-6 space-y-4">
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-300">Institutional Email</label>
            <div className="flex gap-2">
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="student@kce.ac.in"
                className="flex-1 rounded-xl border border-slate-700 bg-slate-950 px-3.5 py-2.5 text-sm text-white focus:border-orange-500 focus:outline-none"
              />
              <button
                type="button"
                onClick={handleSendOtp}
                disabled={sending}
                className="inline-flex items-center gap-1 rounded-xl border border-slate-700 bg-slate-800 px-3 py-2 text-xs font-semibold text-slate-200 hover:bg-slate-700 disabled:opacity-50"
              >
                <Send className="h-3.5 w-3.5" />
                {sending ? 'Sending...' : 'Send OTP'}
              </button>
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-slate-300">6-Digit OTP Code</label>
            <input
              type="text"
              required
              pattern="\d{6}"
              maxLength={6}
              value={otpCode}
              onChange={(e) => setOtpCode(e.target.value)}
              placeholder="123456"
              className="w-full rounded-xl border border-slate-700 bg-slate-950 px-3.5 py-2.5 text-center font-mono text-lg tracking-widest text-white focus:border-orange-500 focus:outline-none"
            />
          </div>

          <button type="submit" disabled={verifying} className="saas-btn-primary w-full py-3">
            <ShieldCheck className="h-4 w-4" />
            {verifying ? 'Verifying...' : 'Verify & Activate'}
          </button>
        </form>

        <p className="mt-5 text-center text-xs text-slate-400">
          Back to <Link to="/login" className="text-orange-400 hover:text-orange-300">Sign In</Link>
        </p>
      </div>
    </div>
  );
}
