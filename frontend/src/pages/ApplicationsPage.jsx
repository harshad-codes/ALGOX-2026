import { useCallback, useEffect, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  CheckCircle2,
  ExternalLink,
  FileText,
  Loader2,
  RefreshCw,
  Send,
  Upload,
} from 'lucide-react';
import { scholarshipApi } from '../services';
import { resolveDocumentUrl } from '../api/axiosClient';
import { extractErrorMessage } from '../utils/errorUtils';
import { StatusBadge } from '../components/StatusBadge';
import { StateBanner } from '../components/StateBanner';

const MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024;

function formatFileSize(bytes) {
  if (!bytes || bytes < 1024) return `${bytes || 0} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

export function ApplicationsPage() {
  const [searchParams] = useSearchParams();
  const initialScholarshipId = searchParams.get('scholarshipId') || '';

  const [eligibleScholarships, setEligibleScholarships] = useState([]);
  const [applications, setApplications] = useState([]);
  const [selectedScholarshipId, setSelectedScholarshipId] = useState(initialScholarshipId);
  const [selectedFile, setSelectedFile] = useState(null);
  const [uploadedDocUrl, setUploadedDocUrl] = useState('');

  const [loadingData, setLoadingData] = useState(true);
  const [scholarshipsError, setScholarshipsError] = useState('');
  const [applicationsError, setApplicationsError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [submitStep, setSubmitStep] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const fileInputRef = useRef(null);

  useEffect(() => {
    if (initialScholarshipId) {
      setSelectedScholarshipId(initialScholarshipId);
    }
  }, [initialScholarshipId]);

  const loadData = useCallback(async () => {
    setLoadingData(true);
    setError('');
    setScholarshipsError('');
    setApplicationsError('');

    const [scholarshipsResult, applicationsResult] = await Promise.allSettled([
      scholarshipApi.getScholarships(),
      scholarshipApi.getMyApplications(),
    ]);

    if (scholarshipsResult.status === 'fulfilled') {
      const eligible = scholarshipsResult.value.filter((s) => s.eligible);
      setEligibleScholarships(eligible);
      setSelectedScholarshipId((prev) => {
        if (prev && eligible.some((s) => String(s.id) === String(prev))) {
          return prev;
        }
        return eligible.length > 0 ? String(eligible[0].id) : '';
      });
    } else {
      setEligibleScholarships([]);
      setScholarshipsError(
        extractErrorMessage(
          scholarshipsResult.reason,
          'Failed to load eligible scholarships.'
        )
      );
    }

    if (applicationsResult.status === 'fulfilled') {
      setApplications(applicationsResult.value);
    } else {
      setApplications([]);
      setApplicationsError(
        extractErrorMessage(
          applicationsResult.reason,
          'Failed to load your applications.'
        )
      );
    }

    setLoadingData(false);
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleFileChange = (e) => {
    const file = e.target.files?.[0] || null;
    setSelectedFile(file);
    setUploadedDocUrl('');
    setError('');
    setSuccess('');
  };

  const handleClearFile = () => {
    setSelectedFile(null);
    setUploadedDocUrl('');
    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  };

  const handleSubmitApplication = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (!selectedScholarshipId) {
      setError('Please select an eligible scholarship.');
      return;
    }
    if (!selectedFile && !uploadedDocUrl) {
      setError('Please upload one supporting document before submitting.');
      return;
    }
    if (selectedFile && selectedFile.size === 0) {
      setError('The selected file is empty. Please choose a valid supporting document.');
      return;
    }
    if (selectedFile && selectedFile.size > MAX_FILE_SIZE_BYTES) {
      setError('The selected file exceeds the 10 MB limit. Please upload a smaller file.');
      return;
    }

    setSubmitting(true);
    try {
      let documentUrl = uploadedDocUrl;
      if (!documentUrl) {
        setSubmitStep('Uploading supporting document...');
        const uploadRes = await scholarshipApi.uploadDocument(selectedFile);
        documentUrl = uploadRes.documentUrl;
        setUploadedDocUrl(documentUrl);
      }

      setSubmitStep('Submitting application...');
      await scholarshipApi.submitApplication({
        scholarshipId: selectedScholarshipId,
        documentUrl,
      });

      setSelectedFile(null);
      setUploadedDocUrl('');
      if (fileInputRef.current) {
        fileInputRef.current.value = '';
      }

      setSuccess('Application submitted successfully.');
      try {
        const updatedApplications = await scholarshipApi.getMyApplications();
        setApplications(updatedApplications);
        setApplicationsError('');
      } catch (refreshErr) {
        setApplicationsError(
          extractErrorMessage(
            refreshErr,
            'Application submitted, but failed to refresh the list.'
          )
        );
      }
    } catch (err) {
      setSuccess('');
      setError(extractErrorMessage(err, 'Failed to submit application.'));
    } finally {
      setSubmitting(false);
      setSubmitStep('');
    }
  };

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">
          Apply &amp; My Applications
        </h1>
        <p className="mt-1 text-sm text-slate-500">
          Upload one supporting document, submit your scholarship application, and track admin review status.
        </p>
      </div>

      <StateBanner variant="error" message={error} onDismiss={() => setError('')} />
      <StateBanner variant="success" message={success} onDismiss={() => setSuccess('')} />

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        <section className="lg:col-span-5 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
          <h2 className="text-lg font-semibold text-slate-900">
            Submit New Application
          </h2>
          <p className="mt-1 text-xs text-slate-500">
            Only scholarships you are eligible for can be selected here.
          </p>

          {loadingData ? (
            <div className="flex items-center justify-center gap-2 py-12 text-sm text-slate-500">
              <Loader2 className="h-4 w-4 animate-spin text-indigo-600" />
              Loading eligible scholarships...
            </div>
          ) : scholarshipsError ? (
            <div className="mt-5 space-y-3 rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-800">
              <p>{scholarshipsError}</p>
              <button
                type="button"
                onClick={loadData}
                className="inline-flex items-center gap-1.5 rounded-lg border border-rose-200 bg-white px-3 py-1.5 text-xs font-medium text-rose-700 hover:bg-rose-50 cursor-pointer"
              >
                <RefreshCw className="h-3.5 w-3.5" />
                Retry
              </button>
            </div>
          ) : eligibleScholarships.length === 0 ? (
            <div className="mt-5 rounded-xl border border-dashed border-slate-300 bg-slate-50 p-5 text-center text-sm text-slate-600">
              No eligible scholarships found. Update your Student Profile to unlock scholarships.
            </div>
          ) : (
            <form onSubmit={handleSubmitApplication} noValidate className="mt-5 space-y-5">
              <div>
                <label
                  htmlFor="apply-scholarship"
                  className="mb-1.5 block text-sm font-medium text-slate-700"
                >
                  Eligible Scholarship
                </label>
                <select
                  id="apply-scholarship"
                  required
                  disabled={submitting}
                  value={selectedScholarshipId}
                  onChange={(e) => setSelectedScholarshipId(e.target.value)}
                  className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none transition focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20 disabled:bg-slate-50"
                >
                  {eligibleScholarships.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.name} ({s.provider})
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <span className="mb-1.5 block text-sm font-medium text-slate-700">
                  Supporting Document (1 file)
                </span>
                <label
                  htmlFor="apply-document"
                  className={`flex flex-col items-center justify-center rounded-xl border border-dashed border-slate-300 bg-slate-50/70 px-4 py-5 text-center transition ${
                    submitting
                      ? 'cursor-not-allowed opacity-60'
                      : 'cursor-pointer hover:border-indigo-400 hover:bg-indigo-50/30'
                  }`}
                >
                  <Upload className="mb-2 h-6 w-6 text-indigo-600" />
                  <span className="text-sm font-medium text-slate-700">
                    {selectedFile ? selectedFile.name : 'Choose PDF or image file'}
                  </span>
                  <span className="mt-1 text-xs text-slate-400">
                    {selectedFile
                      ? `${formatFileSize(selectedFile.size)} · Ready to upload via /api/documents`
                      : 'Max 10 MB · Uploaded via /api/documents before submission'}
                  </span>
                  <input
                    ref={fileInputRef}
                    id="apply-document"
                    type="file"
                    disabled={submitting}
                    accept=".pdf,.png,.jpg,.jpeg,.doc,.docx"
                    onChange={handleFileChange}
                    className="sr-only"
                  />
                </label>

                {selectedFile && !submitting && (
                  <div className="mt-2 flex items-center justify-between text-xs text-slate-600">
                    <span className="truncate">{selectedFile.name}</span>
                    <button
                      type="button"
                      onClick={handleClearFile}
                      className="font-medium text-rose-600 hover:underline cursor-pointer"
                    >
                      Clear file
                    </button>
                  </div>
                )}

                {uploadedDocUrl && (
                  <p className="mt-2 flex items-center gap-1.5 text-xs text-emerald-700">
                    <CheckCircle2 className="h-4 w-4 shrink-0" />
                    Document uploaded and ready for submission.
                  </p>
                )}
              </div>

              <button
                type="submit"
                disabled={submitting}
                className="flex w-full items-center justify-center gap-2 rounded-xl bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-60 cursor-pointer"
              >
                {submitting ? (
                  <>
                    <Loader2 className="h-4 w-4 animate-spin" />
                    {submitStep || 'Submitting...'}
                  </>
                ) : (
                  <>
                    <Send className="h-4 w-4" />
                    Upload &amp; Submit Application
                  </>
                )}
              </button>
            </form>
          )}
        </section>

        <section className="lg:col-span-7 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
          <div className="mb-4 flex items-center justify-between gap-3">
            <div>
              <h2 className="text-lg font-semibold text-slate-900">
                My Applications
              </h2>
              <p className="text-xs text-slate-500">
                Track submission status and reviewer remarks.
              </p>
            </div>
            <button
              type="button"
              onClick={loadData}
              disabled={loadingData}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 transition hover:bg-slate-50 cursor-pointer"
            >
              <RefreshCw className={`h-3.5 w-3.5 ${loadingData ? 'animate-spin' : ''}`} />
              Refresh
            </button>
          </div>

          {loadingData ? (
            <div className="flex items-center justify-center gap-2 py-12 text-sm text-slate-500">
              <Loader2 className="h-5 w-5 animate-spin text-indigo-600" />
              Loading your applications...
            </div>
          ) : applicationsError ? (
            <div className="space-y-3 rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-800">
              <p>{applicationsError}</p>
              <button
                type="button"
                onClick={loadData}
                className="inline-flex items-center gap-1.5 rounded-lg border border-rose-200 bg-white px-3 py-1.5 text-xs font-medium text-rose-700 hover:bg-rose-50 cursor-pointer"
              >
                <RefreshCw className="h-3.5 w-3.5" />
                Retry
              </button>
            </div>
          ) : applications.length === 0 ? (
            <div className="rounded-xl border border-dashed border-slate-300 py-12 text-center">
              <FileText className="mx-auto h-9 w-9 text-slate-300" />
              <p className="mt-2 text-sm font-medium text-slate-700">
                No applications submitted yet
              </p>
              <p className="mt-1 text-xs text-slate-500">
                Select an eligible scholarship on the left to submit your first application.
              </p>
            </div>
          ) : (
            <div className="space-y-3">
              {applications.map((app) => (
                <div
                  key={app.id}
                  className="rounded-xl border border-slate-200 p-4 transition hover:border-slate-300"
                >
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div>
                      <span className="text-xs font-medium text-slate-400">
                        Application #{app.id}
                      </span>
                      <h3 className="text-sm font-semibold text-slate-900">
                        {app.scholarshipName}
                      </h3>
                    </div>
                    <StatusBadge status={app.status} />
                  </div>

                  <div className="mt-3 rounded-lg bg-slate-50 px-3 py-2 text-xs text-slate-700">
                    <span className="font-semibold text-slate-600">Admin Remark: </span>
                    {app.remark
                      ? app.remark
                      : app.status === 'PENDING'
                        ? 'Pending review'
                        : 'No remark provided'}
                  </div>

                  {app.documentUrl && (
                    <div className="mt-2.5">
                      <a
                        href={resolveDocumentUrl(app.documentUrl)}
                        target="_blank"
                        rel="noreferrer"
                        className="inline-flex items-center gap-1 text-xs font-medium text-indigo-600 hover:underline"
                      >
                        View supporting document
                        <ExternalLink className="h-3 w-3" />
                      </a>
                    </div>
                  )}
                </div>
              ))}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
