import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { KeyRound, Mail } from 'lucide-react';
import toast from 'react-hot-toast';
import { authService } from '../../services/authService';
import { extractErrorMessage } from '../../services/api';

export default function ForgotPasswordPage() {
  const navigate = useNavigate();
  const [step, setStep] = useState(1);
  const [email, setEmail] = useState('');
  const [otpCode, setOtpCode] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [loading, setLoading] = useState(false);

  const handleRequestOtp = async (e) => {
    e.preventDefault();
    setLoading(true);
    try {
      await authService.forgotPassword(email.trim());
      toast.success('If the account exists, a reset OTP has been sent to your email.');
      setStep(2);
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to request password reset'));
    } finally {
      setLoading(false);
    }
  };

  const handleReset = async (e) => {
    e.preventDefault();
    setLoading(true);
    try {
      await authService.resetPassword({
        email: email.trim(),
        otpCode: otpCode.trim(),
        newPassword,
      });
      toast.success('Password reset successful! Please sign in.');
      navigate('/login');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Password reset failed'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="mx-auto flex min-h-[80vh] max-w-md items-center px-4 py-12">
      <div className="w-full rounded-2xl border border-slate-800 bg-slate-900 p-7 shadow-2xl">
        <h1 className="text-2xl font-bold text-white">Reset Password</h1>
        <p className="mt-1 text-xs text-slate-400">
          {step === 1
            ? 'Enter your institutional email to receive a password reset OTP.'
            : 'Enter the 6-digit OTP from your email and choose a new password.'}
        </p>

        {step === 1 ? (
          <form onSubmit={handleRequestOtp} className="mt-6 space-y-4">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-300">Institutional Email</label>
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="user@smartlab.com"
                className="w-full rounded-xl border border-slate-700 bg-slate-950 px-3.5 py-2.5 text-sm text-white focus:border-orange-500 focus:outline-none"
              />
            </div>
            <button type="submit" disabled={loading} className="saas-btn-primary w-full py-3">
              <Mail className="h-4 w-4" />
              {loading ? 'Sending OTP...' : 'Send Reset OTP'}
            </button>
          </form>
        ) : (
          <form onSubmit={handleReset} className="mt-6 space-y-4">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-300">6-Digit OTP</label>
              <input
                type="text"
                required
                pattern="\d{6}"
                maxLength={6}
                value={otpCode}
                onChange={(e) => setOtpCode(e.target.value)}
                className="w-full rounded-xl border border-slate-700 bg-slate-950 px-3.5 py-2.5 text-center font-mono text-lg tracking-widest text-white focus:border-orange-500 focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-300">New Password</label>
              <input
                type="password"
                required
                minLength={6}
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                className="w-full rounded-xl border border-slate-700 bg-slate-950 px-3.5 py-2.5 text-sm text-white focus:border-orange-500 focus:outline-none"
              />
            </div>
            <button type="submit" disabled={loading} className="saas-btn-primary w-full py-3">
              <KeyRound className="h-4 w-4" />
              {loading ? 'Resetting...' : 'Reset Password'}
            </button>
          </form>
        )}

        <p className="mt-5 text-center text-xs text-slate-400">
          Remembered your password? <Link to="/login" className="text-orange-400 hover:text-orange-300">Sign In</Link>
        </p>
      </div>
    </div>
  );
}
