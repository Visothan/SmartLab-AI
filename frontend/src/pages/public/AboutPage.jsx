import React from 'react';
import { Server, Shield, Database, Cpu } from 'lucide-react';

export default function AboutPage() {
  const tiers = [
    {
      icon: Cpu,
      title: 'Presentation Tier (React 19 + Vite)',
      desc: 'Role-tailored SPA with Tailwind CSS, Recharts analytics, Axios JWT interceptors, and protected routes.',
    },
    {
      icon: Server,
      title: 'Edge API Gateway (:8090)',
      desc: 'Spring Cloud Gateway reverse proxy handling CORS, JWT verification, and routing to /api/auth and /api/business.',
    },
    {
      icon: Shield,
      title: 'Microservices (:8081 & :8082)',
      desc: 'Dedicated Auth Service (BCrypt, JWT, OTP, refresh rotation) and SmartLab Business Service (bookings, faults, AI RAG).',
    },
    {
      icon: Database,
      title: 'MySQL 8.0 Dual-Database Persistence',
      desc: 'Normalized 3NF InnoDB schemas (auth_db and smartlab) managed with Flyway migrations and ACID transactions.',
    },
  ];

  return (
    <div className="mx-auto max-w-5xl px-4 py-14 sm:px-6 lg:px-8">
      <h1 className="text-3xl font-bold text-white">About SmartLab AI</h1>
      <p className="mt-3 text-sm leading-relaxed text-slate-300">
        SMARTLAB AI replaces fragmented paper logbooks and uncoordinated spreadsheets across engineering laboratories
        with a centralized, department-aware reservation and predictive maintenance platform.
      </p>

      <div className="mt-10 grid gap-5 sm:grid-cols-2">
        {tiers.map((t) => {
          const Icon = t.icon;
          return (
            <div key={t.title} className="rounded-2xl border border-slate-800 bg-slate-900/70 p-6">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-orange-500/15 text-orange-400">
                <Icon className="h-5 w-5" />
              </div>
              <h3 className="mt-4 text-base font-semibold text-white">{t.title}</h3>
              <p className="mt-2 text-xs leading-relaxed text-slate-400">{t.desc}</p>
            </div>
          );
        })}
      </div>
    </div>
  );
}
