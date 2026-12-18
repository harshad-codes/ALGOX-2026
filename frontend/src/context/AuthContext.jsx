import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import {
  clearAuthSession,
  getAuthSession,
  saveAuthSession,
} from '../utils/storage';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => getAuthSession());
  const [redirectPath, setRedirectPath] = useState(null);

  const logout = useCallback(() => {
    clearAuthSession();
    setRedirectPath(null);
    setUser(null);
  }, []);

  const setAuthSession = useCallback((sessionData, preferredRedirect = null) => {
    const normalized = {
      token: sessionData.token,
      role: String(sessionData.role).toUpperCase(),
      name: sessionData.name || '',
      userId: sessionData.userId,
    };
    saveAuthSession(normalized);
    setRedirectPath(preferredRedirect);
    setUser(normalized);
  }, []);

  useEffect(() => {
    const handleUnauthorized = () => {
      logout();
    };
    window.addEventListener('auth:unauthorized', handleUnauthorized);
    return () => window.removeEventListener('auth:unauthorized', handleUnauthorized);
  }, [logout]);

  const value = useMemo(
    () => ({
      user,
      redirectPath,
      clearRedirectPath: () => setRedirectPath(null),
      isAuthenticated: Boolean(user?.token),
      isStudent: user?.role === 'STUDENT',
      isAdmin: user?.role === 'ADMIN',
      setAuthSession,
      logout,
    }),
    [user, redirectPath, setAuthSession, logout]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return ctx;
}
