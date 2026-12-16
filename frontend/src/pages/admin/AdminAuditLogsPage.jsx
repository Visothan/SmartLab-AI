import React, { useEffect, useState, useCallback } from 'react';
import { ScrollText } from 'lucide-react';
import { analyticsService } from '../../services/analyticsService';
import { extractErrorMessage } from '../../services/api';
import DataTable from '../../components/common/DataTable';
import { formatDateTime } from '../../utils/formatters';

export default function AdminAuditLogsPage() {
  const [logs, setLogs] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const loadLogs = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await analyticsService.getAuditLogs({ page, size: 15 });
      setLogs(res.data?.content || []);
      setTotalPages(res.data?.totalPages || 1);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch system audit logs.'));
    } finally {
      setLoading(false);
    }
  }, [page]);

  useEffect(() => {
    loadLogs();
  }, [loadLogs]);

  const columns = [
    { key: 'createdAt', header: 'Timestamp', render: (r) => <span className="text-xs text-slate-500 whitespace-nowrap">{formatDateTime(r.createdAt)}</span> },
    {
      key: 'actorEmail',
      header: 'Actor',
      render: (r) => (
        <div>
          <p className="text-xs font-semibold text-slate-900">{r.actorEmail || 'System'}</p>
          <p className="text-[11px] text-slate-500">{r.actorRole}</p>
        </div>
      ),
    },
    { key: 'action', header: 'Action', render: (r) => <span className="rounded-md bg-slate-100 px-2 py-0.5 font-mono text-[11px] font-semibold text-slate-800">{r.action}</span> },
    { key: 'entityType', header: 'Target', render: (r) => <span className="text-xs text-slate-600">{r.entityType} #{r.entityId ?? '—'}</span> },
    { key: 'details', header: 'Details', render: (r) => <span className="block max-w-md truncate text-xs text-slate-600">{r.details}</span> },
  ];

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-3">
        <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-slate-900 text-white">
          <ScrollText className="h-5 w-5" />
        </div>
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Security & Operational Audit Logs</h1>
          <p className="mt-0.5 text-sm text-slate-500">Immutable record of equipment changes, booking approvals, fault triage, and settings updates.</p>
        </div>
      </div>

      <div className="saas-card p-5">
        <DataTable columns={columns} data={logs} loading={loading} error={error} onRetry={loadLogs} page={page} totalPages={totalPages} totalElements={totalElements} onPageChange={setPage} />
      </div>
    </div>
  );
}
