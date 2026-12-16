import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  CalendarCheck,
  ShieldCheck,
  Activity,
  Bot,
  Wrench,
  Mail,
  Building2,
  FlaskConical,
  Send,
} from 'lucide-react';
import toast from 'react-hot-toast';
import { analyticsService } from '../../services/analyticsService';
import { labService } from '../../services/labService';
import { extractErrorMessage } from '../../services/api';

export default function HomePage() {
  const [telemetry, setTelemetry] = useState(null);
  const [labs, setLabs] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [directoryLoading, setDirectoryLoading] = useState(true);
  const [directoryError, setDirectoryError] = useState(false);
  const [contact, setContact] = useState({ name: '', email: '', subject: '', message: '', category: 'General Inquiry' });
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    setDirectoryLoading(true);
    Promise.allSettled([
      analyticsService.getPublicTelemetry(),
      labService.getPublicLabs({ page: 0, size: 6 }),
      labService.getPublicDepartments({ page: 0, size: 12 }),
    ]).then(([tRes, lRes, dRes]) => {
      if (tRes.status === 'fulfilled') setTelemetry(tRes.value.data);
      if (lRes.status === 'fulfilled') setLabs(lRes.value.data?.content || []);
      if (dRes.status === 'fulfilled') {
        setDepartments(dRes.value.data?.content || []);
        setDirectoryError(false);
      } else {
        setDirectoryError(true);
      }
      setDirectoryLoading(false);
    });
  }, []);

  const handleContactSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await analyticsService.submitContact(contact);
      toast.success('Inquiry submitted to SmartLab Admin');
      setContact({ name: '', email: '', subject: '', message: '', category: 'General Inquiry' });
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Unable to send inquiry'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div>
      {/* Hero */}
      <section className="relative overflow-hidden border-b border-slate-800/80 bg-gradient-to-br from-slate-950 via-slate-900 to-slate-950 py-16 sm:py-24">
        <div className="mx-auto grid max-w-7xl items-center gap-12 px-4 sm:px-6 lg:grid-cols-2 lg:px-8">
          <div>
            <span className="inline-flex items-center gap-2 rounded-full border border-orange-500/30 bg-orange-500/10 px-3.5 py-1 text-xs font-semibold text-orange-400">
              AI-POWERED LABORATORY MANAGEMENT
            </span>
            <h1 className="mt-5 text-4xl font-extrabold tracking-tight text-white sm:text-5xl">
              SmartLab <span className="text-orange-400">Equipment Booking</span> &amp; Predictive Maintenance
            </h1>
            <p className="mt-4 max-w-xl text-base leading-relaxed text-slate-300">
              Centralized, department-isolated laboratory scheduling, fault ticketing, technician dispatch,
              real-time telemetry indicators, and Google Gemini 1.5 Flash RAG assistance.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link to="/login" className="saas-btn-primary px-6 py-3">
                Sign In to Portal <ArrowRight className="h-4 w-4" />
              </Link>
              <Link
                to="/features"
                className="inline-flex items-center gap-2 rounded-xl border border-slate-700 bg-slate-900 px-6 py-3 text-sm font-semibold text-slate-200 hover:bg-slate-800"
              >
                Explore Features
              </Link>
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            {[
              {
                icon: CalendarCheck,
                title: 'Conflict-Free Booking',
                desc: 'Pessimistic slot locking eliminates double bookings across shared hardware.',
                tone: 'text-orange-400 bg-orange-500/15',
              },
              {
                icon: ShieldCheck,
                title: 'Department Isolation',
                desc: 'JWT claims enforce strict server-side scoping for CSE, IT, ECE, EEE & MECH.',
                tone: 'text-emerald-400 bg-emerald-500/15',
              },
              {
                icon: Activity,
                title: 'Live Health Telemetry',
                desc: telemetry
                  ? `${telemetry.monitoredAssetsCount} monitored assets • ${telemetry.hardwareHealthIndex}% health index`
                  : 'Rule-based equipment health & demand indicators from live MySQL data.',
                tone: 'text-sky-400 bg-sky-500/15',
              },
              {
                icon: Bot,
                title: 'Gemini 1.5 Flash RAG',
                desc: 'Domain-guarded conversational assistant grounded in live MySQL records.',
                tone: 'text-amber-400 bg-amber-500/15',
              },
            ].map((item) => {
              const Icon = item.icon;
              return (
                <div key={item.title} className="rounded-2xl border border-slate-800 bg-slate-900/70 p-5 backdrop-blur">
                  <div className={`flex h-10 w-10 items-center justify-center rounded-xl ${item.tone}`}>
                    <Icon className="h-5 w-5" />
                  </div>
                  <h3 className="mt-4 text-sm font-semibold text-white">{item.title}</h3>
                  <p className="mt-1.5 text-xs leading-relaxed text-slate-400">{item.desc}</p>
                </div>
              );
            })}
          </div>
        </div>
      </section>

      {/* Live Departments & Laboratories */}
      <section className="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="flex flex-wrap items-end justify-between gap-4">
          <div>
            <h2 className="text-2xl font-bold text-white">Engineering Departments &amp; Laboratories</h2>
            <p className="mt-1 text-sm text-slate-400">Live directory fetched from SmartLab MySQL database</p>
          </div>
          <Link to="/register" className="text-xs font-semibold text-orange-400 hover:text-orange-300">
            Register Student / Faculty Account →
          </Link>
        </div>

        {directoryLoading ? (
          <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-5 animate-pulse">
            {Array.from({ length: 5 }).map((_, i) => (
              <div key={i} className="h-32 rounded-2xl border border-slate-800 bg-slate-900/50" />
            ))}
          </div>
        ) : directoryError ? (
          <div className="mt-6 rounded-2xl border border-amber-500/30 bg-amber-950/30 p-5 text-xs text-amber-200">
            Live department &amp; lab directory is currently unreachable from the API Gateway. Verify `api-gateway` (`:8090`), `business-service` (`:8082`), and MySQL 8.0 are running.
          </div>
        ) : (
          <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
            {departments.map((d) => (
              <div key={d.id} className="rounded-2xl border border-slate-800 bg-slate-900/70 p-4">
                <div className="flex items-center justify-between">
                  <span className="rounded-lg bg-orange-500/15 px-2.5 py-1 text-xs font-bold text-orange-400">{d.code}</span>
                  <Building2 className="h-4 w-4 text-slate-500" />
                </div>
                <h3 className="mt-3 text-sm font-semibold text-white">{d.name}</h3>
                <p className="mt-1 text-xs text-slate-400">HOD: {d.hodName || 'Assigned'}</p>
                <p className="mt-2 text-[11px] text-slate-500">{d.labCount} Labs • {d.equipmentCount} Assets</p>
              </div>
            ))}
          </div>
        )}

        {labs.length > 0 && (
          <div className="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {labs.map((lab) => (
              <div key={lab.id} className="rounded-2xl border border-slate-800 bg-slate-900/50 p-5">
                <div className="flex items-center gap-2 text-xs font-semibold text-sky-400">
                  <FlaskConical className="h-4 w-4" />
                  <span>{lab.departmentCode} • {lab.code}</span>
                </div>
                <h4 className="mt-2 text-base font-semibold text-white">{lab.name}</h4>
                <p className="mt-1 text-xs text-slate-400">{lab.location} • Capacity {lab.capacity}</p>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* Contact Section */}
      <section className="border-t border-slate-800/80 bg-slate-900/40 py-14">
        <div className="mx-auto grid max-w-5xl gap-8 px-4 sm:px-6 lg:grid-cols-2">
          <div>
            <h2 className="text-2xl font-bold text-white">Contact SmartLab Administration</h2>
            <p className="mt-2 text-sm text-slate-400">
              Need lab onboarding assistance, department provisioning, or maintenance escalation? Send an inquiry directly to the Admin portal.
            </p>
            <div className="mt-6 space-y-3 text-xs text-slate-300">
              <p className="flex items-center gap-2"><Mail className="h-4 w-4 text-orange-400" /> smartlab.support@kce.ac.in</p>
              <p className="flex items-center gap-2"><Wrench className="h-4 w-4 text-orange-400" /> Lab Hours: Mon–Sat, 08:30 AM – 06:00 PM</p>
            </div>
          </div>

          <form onSubmit={handleContactSubmit} className="space-y-3 rounded-2xl border border-slate-800 bg-slate-900 p-6">
            <div className="grid gap-3 sm:grid-cols-2">
              <input
                type="text"
                required
                placeholder="Your Name"
                value={contact.name}
                onChange={(e) => setContact({ ...contact, name: e.target.value })}
                className="w-full rounded-xl border border-slate-700 bg-slate-950 px-3.5 py-2.5 text-sm text-white placeholder-slate-500 focus:border-orange-500 focus:outline-none"
              />
              <input
                type="email"
                required
                placeholder="Institutional Email"
                value={contact.email}
                onChange={(e) => setContact({ ...contact, email: e.target.value })}
                className="w-full rounded-xl border border-slate-700 bg-slate-950 px-3.5 py-2.5 text-sm text-white placeholder-slate-500 focus:border-orange-500 focus:outline-none"
              />
            </div>
            <input
              type="text"
              required
              placeholder="Subject"
              value={contact.subject}
              onChange={(e) => setContact({ ...contact, subject: e.target.value })}
              className="w-full rounded-xl border border-slate-700 bg-slate-950 px-3.5 py-2.5 text-sm text-white placeholder-slate-500 focus:border-orange-500 focus:outline-none"
            />
            <textarea
              required
              rows={3}
              placeholder="Message details..."
              value={contact.message}
              onChange={(e) => setContact({ ...contact, message: e.target.value })}
              className="w-full rounded-xl border border-slate-700 bg-slate-950 px-3.5 py-2.5 text-sm text-white placeholder-slate-500 focus:border-orange-500 focus:outline-none"
            />
            <button type="submit" disabled={submitting} className="saas-btn-primary w-full">
              <Send className="h-4 w-4" />
              {submitting ? 'Sending...' : 'Send Inquiry'}
            </button>
          </form>
        </div>
      </section>
    </div>
  );
}
