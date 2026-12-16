import React, { useEffect, useState } from 'react';
import { FileSpreadsheet, Download, FileJson } from 'lucide-react';
import toast from 'react-hot-toast';
import { labService } from '../../services/labService';
import { analyticsService } from '../../services/analyticsService';
import { extractErrorMessage } from '../../services/api';
import { downloadBlob } from '../../utils/formatters';

export default function AdminReportsPage() {
  const [departments, setDepartments] = useState([]);
  const [deptId, setDeptId] = useState('');
  const [busy, setBusy] = useState('');

  useEffect(() => {
    labService.getAllDepartments({ page: 0, size: 50 }).then((r) => setDepartments(r.data?.content || [])).catch(() => {});
  }, []);

  const exportCsv = async (key, fn, filename) => {
    setBusy(key);
    try {
      const res = await fn({ departmentId: deptId || undefined });
      downloadBlob(res.data, filename);
      toast.success(`Exported ${filename}`);
    } catch (err) {
      toast.error(extractErrorMessage(err, `Failed to export ${filename}`));
    } finally {
      setBusy('');
    }
  };

  const exportTelemetryJson = async () => {
    setBusy('telemetry');
    try {
      const res = await analyticsService.getAdminAnalytics({ departmentId: deptId || undefined });
      const blob = new Blob([JSON.stringify(res.data, null, 2)], { type: 'application/json' });
      downloadBlob(blob, 'smartlab-predictive-telemetry-report.json');
      toast.success('Exported live telemetry JSON report.');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to export telemetry report.'));
    } finally {
      setBusy('');
    }
  };

  const reportCards = [
    {
      key: 'equipment',
      title: 'Equipment & Asset Inventory CSV',
      desc: 'Complete export of tracked hardware, asset codes, warranties, locations, and operational statuses.',
      action: () => exportCsv('equipment', labService.exportEquipmentCsv, 'smartlab-equipment-report.csv'),
    },
    {
      key: 'students',
      title: 'Student Directory CSV',
      desc: 'Institutional student roster filtered by optional department scope.',
      action: () => exportCsv('students', labService.exportStudentsCsv, 'smartlab-students-report.csv'),
    },
    {
      key: 'faculty',
      title: 'Faculty Roster CSV',
      desc: 'Department faculty supervisors, designations, employee codes, and assigned labs.',
      action: () => exportCsv('faculty', labService.exportFacultyCsv, 'smartlab-faculty-report.csv'),
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Institutional Reports & Exports</h1>
          <p className="mt-1 text-sm text-slate-500">Generate real-time CSV and JSON telemetry exports directly from MySQL tables.</p>
        </div>
        <select value={deptId} onChange={(e) => setDeptId(e.target.value)} className="saas-input w-56">
          <option value="">All Departments</option>
          {departments.map((d) => <option key={d.id} value={d.id}>{d.name} ({d.code})</option>)}
        </select>
      </div>

      <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
        {reportCards.map((c) => (
          <div key={c.key} className="saas-card flex flex-col justify-between p-5">
            <div className="flex items-start gap-3">
              <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-orange-50 text-orange-600">
                <FileSpreadsheet className="h-5 w-5" />
              </div>
              <div>
                <h3 className="text-base font-semibold text-slate-900">{c.title}</h3>
                <p className="mt-1 text-xs text-slate-500 leading-relaxed">{c.desc}</p>
              </div>
            </div>
            <div className="mt-5 flex justify-end">
              <button type="button" onClick={c.action} disabled={busy === c.key} className="saas-btn-primary">
                <Download className="h-4 w-4" /> {busy === c.key ? 'Exporting...' : 'Download CSV'}
              </button>
            </div>
          </div>
        ))}

        <div className="saas-card flex flex-col justify-between p-5">
          <div className="flex items-start gap-3">
            <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-sky-50 text-sky-600">
              <FileJson className="h-5 w-5" />
            </div>
            <div>
              <h3 className="text-base font-semibold text-slate-900">Predictive Telemetry & Demand Forecast Report</h3>
              <p className="mt-1 text-xs text-slate-500 leading-relaxed">
                Structured JSON snapshot covering Usage Rate, Health Index, Asset Utilization, Fault Severity, and Data-Density Confidence Score.
              </p>
            </div>
          </div>
          <div className="mt-5 flex justify-end">
            <button type="button" onClick={exportTelemetryJson} disabled={busy === 'telemetry'} className="saas-btn-secondary">
              <Download className="h-4 w-4" /> {busy === 'telemetry' ? 'Generating...' : 'Download JSON'}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
