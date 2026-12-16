import React from 'react';
import { CalendarCheck, ShieldCheck, Wrench, BarChart3, Bot, Bell, FileSpreadsheet, QrCode } from 'lucide-react';

export default function FeaturesPage() {
  const features = [
    { icon: ShieldCheck, title: 'Strict Department Isolation', desc: 'Server-side JWT department scoping ensures students and faculty only access their assigned department resources.' },
    { icon: CalendarCheck, title: 'Concurrency-Safe Slot Booking', desc: 'Pessimistic row locking prevents overlapping active reservations across shared laboratory hardware.' },
    { icon: QrCode, title: 'Faculty Review & QR Check-In', desc: 'Pending -> Approved -> In Use -> Completed lifecycle with mandatory rejection remarks and QR pass verification.' },
    { icon: Wrench, title: 'Fault Triage & Preventive Maintenance', desc: 'Automatic keyword severity triage, technician task queues, repair verification, and overdue reminders.' },
    { icon: BarChart3, title: 'Live Rule-Based Analytics', desc: 'Real-time Usage Rate, Hardware Health Index, Asset Utilization Load, Weekly Demand, and Data-Density Confidence.' },
    { icon: Bot, title: 'Gemini 1.5 Flash RAG Chatbot', desc: 'Context-injected conversational guidance guarded by strict domain and department isolation filters.' },
    { icon: Bell, title: 'Multichannel Notifications', desc: 'Asynchronous Gmail SMTP HTML alerts, persistent in-app notification bell, and Twilio SMS simulator.' },
    { icon: FileSpreadsheet, title: 'Bulk CSV Import & Export', desc: 'Row-level validated CSV onboarding and export for Students, Faculty, and Equipment inventories.' },
  ];

  return (
    <div className="mx-auto max-w-6xl px-4 py-14 sm:px-6 lg:px-8">
      <h1 className="text-3xl font-bold text-white">Platform Features</h1>
      <p className="mt-2 text-sm text-slate-400">End-to-end laboratory asset governance and proactive maintenance capabilities.</p>

      <div className="mt-10 grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
        {features.map((f) => {
          const Icon = f.icon;
          return (
            <div key={f.title} className="rounded-2xl border border-slate-800 bg-slate-900/70 p-5">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-orange-500/15 text-orange-400">
                <Icon className="h-5 w-5" />
              </div>
              <h3 className="mt-4 text-sm font-semibold text-white">{f.title}</h3>
              <p className="mt-1.5 text-xs leading-relaxed text-slate-400">{f.desc}</p>
            </div>
          );
        })}
      </div>
    </div>
  );
}
