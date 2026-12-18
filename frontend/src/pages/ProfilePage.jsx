import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Loader2, RefreshCw, Save, UserCheck } from 'lucide-react';
import { scholarshipApi } from '../services';
import { extractErrorMessage } from '../utils/errorUtils';
import { StateBanner } from '../components/StateBanner';

const CATEGORY_OPTIONS = ['GENERAL', 'OBC', 'SC', 'ST', 'EWS'];

const INITIAL_FORM = {
  marks: '',
  familyIncome: '',
  category: 'GENERAL',
  course: '',
  state: '',
};

export function ProfilePage() {
  const [form, setForm] = useState(INITIAL_FORM);
  const [loading, setLoading] = useState(true);
  const [loadFailed, setLoadFailed] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [info, setInfo] = useState('');
  const [success, setSuccess] = useState('');

  const loadProfile = useCallback(async () => {
    setLoading(true);
    setLoadFailed(false);
    setError('');
    setInfo('');
    setSuccess('');
    try {
      const data = await scholarshipApi.getProfile();
      if (!data) {
        setForm(INITIAL_FORM);
        setInfo(
          'No profile found yet. Fill in your academic and family details below to check scholarship eligibility.'
        );
      } else {
        setForm({
          marks: data.marks ?? '',
          familyIncome: data.familyIncome ?? '',
          category: data.category || 'GENERAL',
          course: data.course ?? '',
          state: data.state ?? '',
        });
      }
    } catch (err) {
      setLoadFailed(true);
      setError(extractErrorMessage(err, 'Failed to load student profile.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadProfile();
  }, [loadProfile]);

  const handleChange = (field) => (e) => {
    setForm((prev) => ({ ...prev, [field]: e.target.value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setInfo('');

    const rawMarks = String(form.marks).trim();
    const rawIncome = String(form.familyIncome).trim();
    const marksNum = Number(rawMarks);
    const incomeNum = Number(rawIncome);

    if (!rawMarks || Number.isNaN(marksNum) || marksNum < 0 || marksNum > 100) {
      setError('Marks must be a valid percentage between 0 and 100.');
      return;
    }
    if (!rawIncome || Number.isNaN(incomeNum) || incomeNum < 0) {
      setError('Family income must be a valid non-negative number.');
      return;
    }
    if (!form.category.trim() || !form.course.trim() || !form.state.trim()) {
      setError('Please complete all required profile fields.');
      return;
    }

    setSaving(true);
    try {
      const updated = await scholarshipApi.updateProfile(form);
      setForm({
        marks: updated.marks ?? form.marks,
        familyIncome: updated.familyIncome ?? form.familyIncome,
        category: updated.category ?? form.category,
        course: updated.course ?? form.course,
        state: updated.state ?? form.state,
      });
      setSuccess('Student profile saved successfully.');
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to save student profile.'));
    } finally {
      setSaving(false);
    }
  };

  const categoryChoices = CATEGORY_OPTIONS.includes(form.category)
    ? CATEGORY_OPTIONS
    : [form.category, ...CATEGORY_OPTIONS].filter(Boolean);

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div className="min-w-0">
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Student Profile
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Keep your academic and household details updated to evaluate scholarship eligibility.
          </p>
        </div>

        <Link
          to="/scholarships"
          className="inline-flex shrink-0 items-center justify-center gap-1.5 self-start rounded-xl border border-indigo-200 bg-indigo-50 px-3.5 py-2 text-sm font-semibold text-indigo-700 transition hover:bg-indigo-100 sm:self-auto"
        >
          Check Scholarships
          <ArrowRight className="h-4 w-4" />
        </Link>
      </div>

      <StateBanner variant="error" message={error} onDismiss={() => setError('')} />
      <StateBanner variant="info" message={info} onDismiss={() => setInfo('')} />
      <StateBanner variant="success" message={success} onDismiss={() => setSuccess('')} />

      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
        {loading ? (
          <div className="flex items-center justify-center gap-2 py-12 text-sm text-slate-500">
            <Loader2 className="h-5 w-5 animate-spin text-indigo-600" />
            Loading your profile...
          </div>
        ) : loadFailed ? (
          <div className="py-12 text-center space-y-3">
            <p className="text-sm text-slate-600">
              Could not load your existing profile. Please retry before making changes.
            </p>
            <button
              type="button"
              onClick={loadProfile}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-50 cursor-pointer"
            >
              <RefreshCw className="h-4 w-4" />
              Retry
            </button>
          </div>
        ) : (
          <form onSubmit={handleSubmit} noValidate className="space-y-5">
            <div className="flex items-center gap-2 border-b border-slate-100 pb-4">
              <UserCheck className="h-5 w-5 text-indigo-600" />
              <h2 className="text-base font-semibold text-slate-900">
                Eligibility Details
              </h2>
            </div>

            <div className="grid grid-cols-1 gap-5 sm:grid-cols-2">
              <div>
                <label
                  htmlFor="profile-marks"
                  className="mb-1.5 block text-sm font-medium text-slate-700"
                >
                  Marks (0–100%)
                </label>
                <input
                  id="profile-marks"
                  type="number"
                  step="0.01"
                  min="0"
                  max="100"
                  required
                  disabled={saving}
                  value={form.marks}
                  onChange={handleChange('marks')}
                  placeholder="e.g. 85"
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm text-slate-900 outline-none transition focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20 disabled:bg-slate-50"
                />
              </div>

              <div>
                <label
                  htmlFor="profile-income"
                  className="mb-1.5 block text-sm font-medium text-slate-700"
                >
                  Annual Family Income (₹)
                </label>
                <input
                  id="profile-income"
                  type="number"
                  min="0"
                  step="any"
                  required
                  disabled={saving}
                  value={form.familyIncome}
                  onChange={handleChange('familyIncome')}
                  placeholder="e.g. 200000"
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm text-slate-900 outline-none transition focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20 disabled:bg-slate-50"
                />
              </div>

              <div>
                <label
                  htmlFor="profile-category"
                  className="mb-1.5 block text-sm font-medium text-slate-700"
                >
                  Category
                </label>
                <select
                  id="profile-category"
                  required
                  disabled={saving}
                  value={form.category}
                  onChange={handleChange('category')}
                  className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none transition focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20 disabled:bg-slate-50"
                >
                  {categoryChoices.map((cat) => (
                    <option key={cat} value={cat}>
                      {cat}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label
                  htmlFor="profile-course"
                  className="mb-1.5 block text-sm font-medium text-slate-700"
                >
                  Course
                </label>
                <input
                  id="profile-course"
                  type="text"
                  required
                  disabled={saving}
                  value={form.course}
                  onChange={handleChange('course')}
                  placeholder="e.g. CSE"
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm text-slate-900 outline-none transition focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20 disabled:bg-slate-50"
                />
              </div>

              <div className="sm:col-span-2">
                <label
                  htmlFor="profile-state"
                  className="mb-1.5 block text-sm font-medium text-slate-700"
                >
                  State
                </label>
                <input
                  id="profile-state"
                  type="text"
                  required
                  disabled={saving}
                  value={form.state}
                  onChange={handleChange('state')}
                  placeholder="e.g. Tamil Nadu"
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm text-slate-900 outline-none transition focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20 disabled:bg-slate-50"
                />
              </div>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
              <button
                type="button"
                onClick={loadProfile}
                disabled={saving}
                className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 transition hover:bg-slate-50 cursor-pointer"
              >
                <RefreshCw className="h-4 w-4" />
                Reload
              </button>

              <button
                type="submit"
                disabled={saving}
                className="inline-flex items-center gap-2 rounded-xl bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-60 cursor-pointer"
              >
                {saving ? (
                  <Loader2 className="h-4 w-4 animate-spin" />
                ) : (
                  <Save className="h-4 w-4" />
                )}
                Save Profile
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}
