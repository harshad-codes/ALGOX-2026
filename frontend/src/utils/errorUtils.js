export function extractErrorMessage(error, fallback = 'Something went wrong. Please try again.') {
  if (!error) return fallback;

  if (error.code === 'ECONNABORTED') {
    return 'Request timed out. Please check your connection and try again.';
  }

  if (error.code === 'ERR_NETWORK' || error.message === 'Network Error') {
    return 'Unable to reach the server at http://localhost:8080. Please confirm the backend is running.';
  }

  const responseData = error?.response?.data;
  if (typeof responseData === 'string' && responseData.trim()) {
    return responseData;
  }

  if (responseData && typeof responseData === 'object') {
    if (Array.isArray(responseData.errors) && responseData.errors.length > 0) {
      const formatted = responseData.errors
        .map((item) => {
          if (typeof item === 'string') return item;
          const msg = item?.defaultMessage || item?.message;
          if (msg) return item?.field ? `${item.field}: ${msg}` : msg;
          return JSON.stringify(item);
        })
        .filter(Boolean);
      if (formatted.length > 0) return formatted.join(', ');
    }

    if (
      responseData.errors &&
      typeof responseData.errors === 'object' &&
      !Array.isArray(responseData.errors)
    ) {
      const entries = Object.entries(responseData.errors)
        .map(([field, msg]) => `${field}: ${msg}`)
        .filter(Boolean);
      if (entries.length > 0) return entries.join(', ');
    }

    if (typeof responseData.detail === 'string' && responseData.detail.trim()) {
      return responseData.detail;
    }
    if (typeof responseData.message === 'string' && responseData.message.trim()) {
      return responseData.message;
    }
    if (typeof responseData.error === 'string' && responseData.error.trim()) {
      return responseData.error;
    }
  }

  const status = error?.response?.status;
  if (status === 403) {
    return 'You do not have permission to perform this action.';
  }
  if (status === 404) {
    return 'Requested resource was not found.';
  }

  if (typeof error.message === 'string' && error.message.trim()) {
    return error.message;
  }

  return fallback;
}
