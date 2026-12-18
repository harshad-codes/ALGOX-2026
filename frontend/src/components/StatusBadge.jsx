const STATUS_STYLES = {
  APPROVED: 'bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200',
  ELIGIBLE: 'bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200',
  REJECTED: 'bg-rose-50 text-rose-700 ring-1 ring-rose-200',
  NOT_ELIGIBLE: 'bg-rose-50 text-rose-700 ring-1 ring-rose-200',
  PENDING: 'bg-amber-50 text-amber-700 ring-1 ring-amber-200',
};

export function StatusBadge({ status, label }) {
  const normalized = String(status || 'PENDING').toUpperCase();
  const classes =
    STATUS_STYLES[normalized] ||
    'bg-slate-100 text-slate-700 ring-1 ring-slate-200';

  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ${classes}`}
    >
      {label || normalized}
    </span>
  );
}
