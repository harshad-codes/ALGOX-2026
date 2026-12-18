import { apiService } from './apiService';
import { mockService } from './mockService';

const USE_MOCK = import.meta.env?.VITE_USE_MOCK === 'true';

export const scholarshipApi = USE_MOCK ? mockService : apiService;
export { USE_MOCK };
