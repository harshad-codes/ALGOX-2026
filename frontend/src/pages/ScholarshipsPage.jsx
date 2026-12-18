import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Award,
  Building2,
  Calendar,
  IndianRupee,
  Loader2,
  RefreshCw,
} from 'lucide-react';
import { scholarshipApi } from '../services';
import { extractErrorMessage } from '../utils/errorUtils';
import { StatusBadge } from '../components/StatusBadge';
import { StateBanner } from '../components/StateBanner';

function formatAmount(amount) {
  const num = Number(amount);
  if (Number.isNaN(num)) return String(amount ?? '—');
  return `₹${num.toLocaleString('en-IN')}`;
}

export function ScholarshipsPage() {
  const [scholarships, setScholarships] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const navigate = useNavigate();

  const loadScholarships = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await scholarshipApi.getScholarships();
      setScholarships(data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load scholarships.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadScholarships();
  }, [loadScholarships]);

  const handleApply = (scholarship) => {
    navigate(`/applications?scholarshipId=${scholarship.id}`, {
      state: { selectedScholarship: scholarship },
    });
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Scholarships
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Browse available scholarships and review your eligibility status based on your student profile.
          </p>
        </div>

        <button
          type="button"
          onClick={loadScholarships}
          disabled={loading}
          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 shadow-xs transition hover:bg-slate-50 disabled:opacity-60 cursor-pointer"
        >
          <RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />
          Refresh
        </button>
      </div>

      <StateBanner variant="error" message={error} onDismiss={() => setError('')} />

      {loading ? (
        <div className="flex items-center justify-center gap-2 rounded-2xl border border-slate-200 bg-white py-16 text-sm text-slate-500">
          <Loader2 className="h-5 w-5 animate-spin text-indigo-600" />
          Loading scholarships and checking eligibility...
        </div>
      ) : error && scholarships.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-rose-200 bg-white py-14 text-center">
          <p className="text-sm font-medium text-slate-700">
            Unable to load scholarships right now.
          </p>
          <button
            type="button"
            onClick={loadScholarships}
            className="mt-3 inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-50 cursor-pointer"
          >
            <RefreshCw className="h-4 w-4" />
            Try Again
          </button>
        </div>
      ) : scholarships.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white py-16 text-center">
          <Award className="mx-auto h-10 w-10 text-slate-300" />
          <h2 className="mt-3 text-base font-semibold text-slate-900">
            No scholarships available
          </h2>
          <p className="mt-1 text-sm text-slate-500">
            Check back later when new scholarships are published.
          </p>
        </div>
      ) : (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2 text-xs font-medium text-slate-500">
            <span>
              Showing {scholarships.length} scholarship{scholarships.length === 1 ? '' : 's'}
            </span>
            <span className="text-emerald-700">
              {scholarships.filter((s) => s.eligible).length} eligible for your profile
            </span>
          </div>

          <div className="grid grid-cols-1 gap-5 md:grid-cols-2 lg:grid-cols-3">
          {scholarships.map((item) => (
            <div
              key={item.id}
              className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-xs transition hover:border-slate-300 hover:shadow-sm"
            >
              <div className="space-y-4">
                <div className="flex items-start justify-between gap-3">
                  <h2 className="text-base font-bold leading-snug text-slate-900">
                    {item.name}
                  </h2>
                  <StatusBadge
                    status={item.eligible ? 'ELIGIBLE' : 'NOT_ELIGIBLE'}
                    label={item.eligible ? 'Eligible' : 'Not eligible'}
                  />
                </div>

                <div className="space-y-2 text-sm text-slate-600">
                  <div className="flex items-center gap-2">
                    <Building2 className="h-4 w-4 shrink-0 text-slate-400" />
                    <span>{item.provider || 'Provider not specified'}</span>
                  </div>
                  <div className="flex items-center gap-2 font-medium text-slate-800">
                    <IndianRupee className="h-4 w-4 shrink-0 text-emerald-600" />
                    <span>{formatAmount(item.amount)}</span>
                  </div>
                  <div className="flex items-center gap-2">
                    <Calendar className="h-4 w-4 shrink-0 text-slate-400" />
                    <span>Deadline: {item.deadline || 'Not specified'}</span>
                  </div>
                </div>

                <div
                  className={`rounded-xl px-3.5 py-2.5 text-xs leading-relaxed ${
                    item.eligible
                      ? 'bg-emerald-50/70 text-emerald-800'
                      : 'bg-rose-50/70 text-rose-800'
                  }`}
                >
                  <span className="font-semibold">Eligibility reason: </span>
                  {item.reason || (item.eligible ? 'All criteria satisfied.' : 'Criteria not met.')}
                </div>
              </div>

              {item.eligible && (
                <div className="mt-5 pt-2">
                  <button
                    type="button"
                    onClick={() => handleApply(item)}
                    className="w-full rounded-xl bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-xs transition hover:bg-indigo-700 cursor-pointer"
                  >
                    Apply Now
                  </button>
                </div>
              )}
            </div>
          ))}
          </div>
        </div>
      )}
    </div>
  );
}
