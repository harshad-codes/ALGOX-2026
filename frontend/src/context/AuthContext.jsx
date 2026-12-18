import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import {
  clearAuthSession,
  getAuthSession,
  saveAuthSession,
} from '../utils/storage';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => getAuthSession());

  const logout = useCallback(() => {
    clearAuthSession();
    setUser(null);
  }, []);

  const setAuthSession = useCallback((sessionData) => {
    const normalized = {
      token: sessionData.token,
      role: String(sessionData.role).toUpperCase(),
      name: sessionData.name || '',
      userId: sessionData.userId,
    };
    saveAuthSession(normalized);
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
      isAuthenticated: Boolean(user?.token),
      isStudent: user?.role === 'STUDENT',
      isAdmin: user?.role === 'ADMIN',
      setAuthSession,
      logout,
    }),
    [user, setAuthSession, logout]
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
