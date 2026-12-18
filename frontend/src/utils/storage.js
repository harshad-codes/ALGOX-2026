const AUTH_KEYS = ['token', 'role', 'name', 'userId'];

export function saveAuthSession({ token, role, name, userId }) {
  localStorage.setItem('token', token);
  localStorage.setItem('role', role);
  localStorage.setItem('name', name);
  localStorage.setItem('userId', String(userId));
}

export function getAuthSession() {
  const token = localStorage.getItem('token');
  const role = localStorage.getItem('role');
  const name = localStorage.getItem('name');
  const rawUserId = localStorage.getItem('userId');

  if (!token || !role) {
    return null;
  }

  const parsedId = rawUserId !== null ? Number(rawUserId) : null;
  return {
    token,
    role: role.toUpperCase(),
    name: name || '',
    userId: Number.isNaN(parsedId) ? rawUserId : parsedId,
  };
}

export function clearAuthSession() {
  AUTH_KEYS.forEach((key) => localStorage.removeItem(key));
}
