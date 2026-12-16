import React, { useState } from 'react';
import { Upload, CheckCircle2, AlertTriangle } from 'lucide-react';
import toast from 'react-hot-toast';
import Modal from './Modal';
import { extractErrorMessage } from '../../services/api';

export default function CsvImportModal({ open, onClose, title, expectedColumns, onImport, onSuccess }) {
  const [file, setFile] = useState(null);
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState(null);

  const handleClose = () => {
    setFile(null);
    setResult(null);
    onClose();
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!file) {
      toast.error('Please select a CSV file');
      return;
    }
    const formData = new FormData();
    formData.append('file', file);
    setLoading(true);
    try {
      const res = await onImport(formData);
      setResult(res.data);
      toast.success(`Processed ${res.data.totalRows} row(s): ${res.data.successCount} imported`);
      if (res.data.successCount > 0) onSuccess?.();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'CSV import failed'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <Modal open={open} onClose={handleClose} title={title} subtitle={`Required/supported CSV columns: ${expectedColumns}`} maxWidth="max-w-xl">
      <form onSubmit={handleSubmit} className="space-y-4">
        <label className="flex cursor-pointer flex-col items-center justify-center rounded-2xl border-2 border-dashed border-slate-300 bg-slate-50 px-6 py-8 text-center transition hover:border-orange-400">
          <Upload className="h-8 w-8 text-orange-500" />
          <span className="mt-2 text-sm font-medium text-slate-700">
            {file ? file.name : 'Choose a .csv file to upload'}
          </span>
          <span className="mt-1 text-xs text-slate-500">UTF-8 CSV with header row</span>
          <input
            type="file"
            accept=".csv,text/csv"
            className="hidden"
            onChange={(e) => {
              setFile(e.target.files?.[0] || null);
              setResult(null);
            }}
          />
        </label>

        {result && (
          <div className="space-y-3 rounded-xl border border-slate-200 bg-slate-50 p-4">
            <div className="flex flex-wrap items-center gap-4 text-xs font-semibold">
              <span className="text-slate-700">Total Rows: {result.totalRows}</span>
              <span className="inline-flex items-center gap-1 text-emerald-700">
                <CheckCircle2 className="h-4 w-4" /> Imported: {result.successCount}
              </span>
              <span className="inline-flex items-center gap-1 text-rose-700">
                <AlertTriangle className="h-4 w-4" /> Failed: {result.failedCount}
              </span>
            </div>

            {result.errors?.length > 0 && (
              <div className="max-h-44 overflow-y-auto rounded-lg border border-rose-200 bg-white p-2.5 text-xs">
                <p className="mb-1.5 font-semibold text-rose-700">Row Validation Errors:</p>
                <ul className="space-y-1 text-rose-700">
                  {result.errors.map((err, idx) => (
                    <li key={idx}>
                      <strong>Row {err.rowNumber}</strong> ({err.identifier}): {err.errorMessage}
                    </li>
                  ))}
                </ul>
              </div>
            )}
          </div>
        )}

        <div className="flex justify-end gap-2.5 pt-2">
          <button type="button" onClick={handleClose} className="saas-btn-secondary">
            Close
          </button>
          <button type="submit" disabled={loading || !file} className="saas-btn-primary">
            {loading ? 'Importing...' : 'Upload & Import'}
          </button>
        </div>
      </form>
    </Modal>
  );
}
