import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  Award,
  ClipboardCheck,
  FileText,
  GraduationCap,
  LogOut,
  ShieldCheck,
  UserCircle,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export function Layout() {
  const { user, isAdmin, isStudent, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  const navLinkClass = ({ isActive }) =>
    `inline-flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
      isActive
        ? 'bg-indigo-50 text-indigo-700 ring-1 ring-indigo-200'
        : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
    }`;

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col">
      <header className="sticky top-0 z-30 border-b border-slate-200 bg-white/95 backdrop-blur">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-4 px-4 py-3 sm:px-6 lg:px-8">
          <div className="flex items-center gap-3">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-indigo-600 text-white shadow-sm">
              <GraduationCap className="h-5 w-5" />
            </div>
            <div>
              <span className="text-base font-bold tracking-tight text-slate-900">
                ScholarFlow
              </span>
              <p className="text-xs text-slate-500">
                Eligibility &amp; Application Portal
              </p>
            </div>
          </div>

          <nav className="flex flex-wrap items-center gap-1.5">
            {isStudent && (
              <>
                <NavLink to="/profile" className={navLinkClass}>
                  <UserCircle className="h-4 w-4" />
                  Student Profile
                </NavLink>
                <NavLink to="/scholarships" className={navLinkClass}>
                  <Award className="h-4 w-4" />
                  Scholarships
                </NavLink>
                <NavLink to="/applications" className={navLinkClass}>
                  <FileText className="h-4 w-4" />
                  Apply &amp; My Applications
                </NavLink>
              </>
            )}
            {isAdmin && (
              <NavLink to="/admin" className={navLinkClass}>
                <ClipboardCheck className="h-4 w-4" />
                Admin Dashboard
              </NavLink>
            )}
          </nav>

          <div className="flex items-center gap-3">
            <div className="flex items-center gap-2 rounded-full border border-slate-200 bg-slate-50 px-3 py-1.5">
              {isAdmin ? (
                <ShieldCheck className="h-4 w-4 text-amber-600" />
              ) : (
                <UserCircle className="h-4 w-4 text-indigo-600" />
              )}
              <span className="text-sm font-medium text-slate-800">
                {user?.name || 'User'}
              </span>
              <span
                className={`rounded-full px-2 py-0.5 text-[11px] font-semibold uppercase tracking-wide ${
                  isAdmin
                    ? 'bg-amber-100 text-amber-800'
                    : 'bg-indigo-100 text-indigo-700'
                }`}
              >
                {user?.role}
              </span>
            </div>

            <button
              type="button"
              onClick={handleLogout}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 shadow-xs transition hover:bg-slate-100 hover:text-slate-900 cursor-pointer"
            >
              <LogOut className="h-4 w-4" />
              <span className="hidden sm:inline">Sign out</span>
            </button>
          </div>
        </div>
      </header>

      <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-6 sm:px-6 lg:px-8">
        <Outlet />
      </main>
    </div>
  );
}
