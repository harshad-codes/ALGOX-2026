import { useCallback, useEffect, useState } from 'react';
import {
  Check,
  ClipboardList,
  ExternalLink,
  Loader2,
  RefreshCw,
  X,
} from 'lucide-react';
import { scholarshipApi } from '../services';
import { resolveDocumentUrl } from '../api/axiosClient';
import { extractErrorMessage } from '../utils/errorUtils';
import { StatusBadge } from '../components/StatusBadge';
import { StateBanner } from '../components/StateBanner';

export function AdminDashboardPage() {
  const [applications, setApplications] = useState([]);
  const [remarks, setRemarks] = useState({});
  const [loading, setLoading] = useState(true);
  const [updatingAction, setUpdatingAction] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadApplications = useCallback(async () => {
    setLoading(true);
    setError('');
    setSuccess('');
    try {
      const data = await scholarshipApi.getAdminApplications();
      setApplications(data);
      const initialRemarks = {};
      data.forEach((app) => {
        initialRemarks[app.id] = app.remark || '';
      });
      setRemarks(initialRemarks);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load applications for review.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadApplications();
  }, [loadApplications]);

  const handleRemarkChange = (id, value) => {
    setRemarks((prev) => ({ ...prev, [id]: value }));
  };

  const handleDecision = async (appId, status) => {
    setError('');
    setSuccess('');
    setUpdatingAction({ id: appId, status });

    const remarkText = (remarks[appId] ?? '').trim();
    try {
      const updated = await scholarshipApi.updateApplicationStatus(appId, {
        status,
        remark: remarkText,
      });

      const nextStatus = updated?.status || status;
      const nextRemark = updated?.remark ?? remarkText;

      setApplications((prev) =>
        prev.map((app) =>
          app.id === appId
            ? { ...app, status: nextStatus, remark: nextRemark }
            : app
        )
      );
      setRemarks((prev) => ({ ...prev, [appId]: nextRemark }));
      setSuccess(`Application #${appId} marked as ${nextStatus}.`);
    } catch (err) {
      setError(extractErrorMessage(err, `Failed to update application #${appId}.`));
    } finally {
      setUpdatingAction(null);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Admin Dashboard
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Review submitted student applications, inspect supporting documents, and approve or reject with remarks.
          </p>
        </div>

        <button
          type="button"
          onClick={loadApplications}
          disabled={loading}
          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 shadow-xs transition hover:bg-slate-50 disabled:opacity-60 cursor-pointer"
        >
          <RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />
          Refresh
        </button>
      </div>

      <StateBanner variant="error" message={error} onDismiss={() => setError('')} />
      <StateBanner variant="success" message={success} onDismiss={() => setSuccess('')} />

      <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
        {loading ? (
          <div className="flex items-center justify-center gap-2 py-16 text-sm text-slate-500">
            <Loader2 className="h-5 w-5 animate-spin text-indigo-600" />
            Loading all applications...
          </div>
        ) : error && applications.length === 0 ? (
          <div className="py-14 text-center space-y-3">
            <p className="text-sm font-medium text-slate-700">
              Unable to load submitted applications.
            </p>
            <button
              type="button"
              onClick={loadApplications}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-50 cursor-pointer"
            >
              <RefreshCw className="h-4 w-4" />
              Try Again
            </button>
          </div>
        ) : applications.length === 0 ? (
          <div className="py-16 text-center">
            <ClipboardList className="mx-auto h-10 w-10 text-slate-300" />
            <h2 className="mt-3 text-base font-semibold text-slate-900">
              No applications submitted yet
            </h2>
            <p className="mt-1 text-sm text-slate-500">
              Student scholarship applications will appear here once submitted.
            </p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
              <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wider text-slate-500">
                <tr>
                  <th className="px-4 py-3.5">ID</th>
                  <th className="px-4 py-3.5">Student Details</th>
                  <th className="px-4 py-3.5">Scholarship</th>
                  <th className="px-4 py-3.5">Document</th>
                  <th className="px-4 py-3.5">Status</th>
                  <th className="px-4 py-3.5">Remark &amp; Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 bg-white">
                {applications.map((app) => {
                  const isUpdating = updatingAction?.id === app.id;
                  const isApproving = isUpdating && updatingAction?.status === 'APPROVED';
                  const isRejecting = isUpdating && updatingAction?.status === 'REJECTED';
                  const studentMeta = [
                    app.marks !== null && app.marks !== undefined ? `${app.marks}%` : null,
                    app.category || null,
                    app.course || null,
                    app.state || null,
                  ]
                    .filter(Boolean)
                    .join(' · ');

                  return (
                    <tr key={app.id} className="align-top hover:bg-slate-50/60">
                      <td className="whitespace-nowrap px-4 py-4 font-medium text-slate-700">
                        #{app.id}
                      </td>

                      <td className="min-w-[180px] px-4 py-4">
                        <div className="font-semibold text-slate-900">
                          {app.studentName}
                        </div>
                        {app.studentEmail && (
                          <div className="text-xs text-slate-500">{app.studentEmail}</div>
                        )}
                        {studentMeta && (
                          <div className="mt-1 text-xs text-slate-600">{studentMeta}</div>
                        )}
                        {app.familyIncome !== null && app.familyIncome !== undefined && (
                          <div className="text-xs text-slate-500">
                            Income: ₹{Number(app.familyIncome).toLocaleString('en-IN')}
                          </div>
                        )}
                      </td>

                      <td className="min-w-[180px] px-4 py-4">
                        <div className="font-medium text-slate-900">
                          {app.scholarshipName}
                        </div>
                        {app.scholarshipProvider && (
                          <div className="text-xs text-slate-500">
                            {app.scholarshipProvider}
                          </div>
                        )}
                        {app.scholarshipAmount !== null &&
                          app.scholarshipAmount !== undefined && (
                            <div className="text-xs font-medium text-emerald-700">
                              ₹{Number(app.scholarshipAmount).toLocaleString('en-IN')}
                            </div>
                          )}
                      </td>

                      <td className="whitespace-nowrap px-4 py-4">
                        {app.documentUrl ? (
                          <a
                            href={resolveDocumentUrl(app.documentUrl)}
                            target="_blank"
                            rel="noreferrer"
                            className="inline-flex items-center gap-1 rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1 text-xs font-medium text-indigo-700 transition hover:bg-indigo-50"
                          >
                            Open Document
                            <ExternalLink className="h-3 w-3" />
                          </a>
                        ) : (
                          <span className="text-xs text-slate-400">No document</span>
                        )}
                      </td>

                      <td className="whitespace-nowrap px-4 py-4">
                        <StatusBadge status={app.status} />
                      </td>

                      <td className="min-w-[260px] px-4 py-4">
                        <div className="space-y-2">
                          <input
                            type="text"
                            aria-label={`Remark for application ${app.id}`}
                            value={remarks[app.id] ?? ''}
                            onChange={(e) => handleRemarkChange(app.id, e.target.value)}
                            disabled={isUpdating}
                            placeholder="Enter approval or rejection remark..."
                            className="w-full rounded-lg border border-slate-300 px-3 py-1.5 text-xs text-slate-900 outline-none transition focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20"
                          />

                          <div className="flex items-center gap-2">
                            <button
                              type="button"
                              onClick={() => handleDecision(app.id, 'APPROVED')}
                              disabled={isUpdating}
                              className="inline-flex flex-1 items-center justify-center gap-1 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white transition hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-60 cursor-pointer"
                            >
                              {isApproving ? (
                                <Loader2 className="h-3.5 w-3.5 animate-spin" />
                              ) : (
                                <Check className="h-3.5 w-3.5" />
                              )}
                              Approve
                            </button>

                            <button
                              type="button"
                              onClick={() => handleDecision(app.id, 'REJECTED')}
                              disabled={isUpdating}
                              className="inline-flex flex-1 items-center justify-center gap-1 rounded-lg bg-rose-600 px-3 py-1.5 text-xs font-semibold text-white transition hover:bg-rose-700 disabled:cursor-not-allowed disabled:opacity-60 cursor-pointer"
                            >
                              {isRejecting ? (
                                <Loader2 className="h-3.5 w-3.5 animate-spin" />
                              ) : (
                                <X className="h-3.5 w-3.5" />
                              )}
                              Reject
                            </button>
                          </div>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
