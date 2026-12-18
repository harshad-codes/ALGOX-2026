import axios from 'axios';
import { clearAuthSession } from '../utils/storage.js';

const API_BASE_URL =
  import.meta.env?.VITE_API_BASE_URL?.trim() || 'http://localhost:8080';

const PUBLIC_AUTH_PATHS = ['/api/auth/login', '/api/auth/register'];

const axiosClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15000,
});

axiosClient.interceptors.request.use(
  (config) => {
    const requestPath = config.url || '';
    const isPublicAuthRequest = PUBLIC_AUTH_PATHS.some((path) =>
      requestPath.startsWith(path)
    );

    if (isPublicAuthRequest) {
      if (config.headers) {
        delete config.headers.Authorization;
      }
    } else {
      const token = localStorage.getItem('token');
      if (token && config.headers) {
        config.headers.Authorization = `Bearer ${token}`;
      }
    }

    if (config.data instanceof FormData && config.headers) {
      delete config.headers['Content-Type'];
    }

    return config;
  },
  (error) => Promise.reject(error)
);

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status;
    const requestPath = error?.config?.url || '';
    const isPublicAuthRequest = PUBLIC_AUTH_PATHS.some((path) =>
      requestPath.startsWith(path)
    );

    if (status === 401 && !isPublicAuthRequest) {
      clearAuthSession();
      try {
        sessionStorage.setItem(
          'auth_expired_msg',
          'Your session expired. Please sign in again.'
        );
      } catch {
        // ignore storage errors
      }
      window.dispatchEvent(new CustomEvent('auth:unauthorized'));
    }

    return Promise.reject(error);
  }
);

export function resolveDocumentUrl(url) {
  if (!url || typeof url !== 'string') return '';
  if (/^(https?:|blob:|data:)/i.test(url)) {
    return url;
  }
  const base = API_BASE_URL.replace(/\/+$/, '');
  const path = url.startsWith('/') ? url : `/${url}`;
  return `${base}${path}`;
}

export { API_BASE_URL };
export default axiosClient;
