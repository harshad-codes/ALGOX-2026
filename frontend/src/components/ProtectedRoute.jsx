import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export function ProtectedRoute({ allowedRoles }) {
  const { isAuthenticated, user } = useAuth();
  const location = useLocation();

  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }

  if (allowedRoles && !allowedRoles.includes(user.role)) {
    const fallbackRoute = user.role === 'ADMIN' ? '/admin' : '/scholarships';
    return <Navigate to={fallbackRoute} replace />;
  }

  return <Outlet />;
}

export function PublicOnlyRoute() {
  const { isAuthenticated, user, redirectPath } = useAuth();
  const location = useLocation();

  if (isAuthenticated) {
    if (user.role === 'ADMIN') {
      return <Navigate to="/admin" replace />;
    }
    const requestedPath = location.state?.from?.pathname;
    const validFrom =
      requestedPath &&
      requestedPath !== '/login' &&
      requestedPath !== '/register' &&
      requestedPath !== '/admin'
        ? requestedPath
        : null;
    const homeRoute = redirectPath || validFrom || '/scholarships';
    return <Navigate to={homeRoute} replace />;
  }

  return <Outlet />;
}
