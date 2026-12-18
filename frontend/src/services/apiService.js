import axiosClient from '../api/axiosClient.js';

function assertSuccess(response, context) {
  if (!response || response.status < 200 || response.status >= 300) {
    throw new Error(`${context} failed with an unexpected response.`);
  }
}

function normalizeStudentApplication(item) {
  return {
    id: item.id ?? item.applicationId,
    scholarshipId: item.scholarshipId ?? item.scholarship?.id ?? null,
    scholarshipName: item.scholarshipName ?? item.scholarship?.name ?? 'Unnamed Scholarship',
    status: (item.status || 'PENDING').toUpperCase(),
    remark: item.remark ?? item.adminRemark ?? '',
    documentUrl: item.documentUrl ?? item.document?.documentUrl ?? '',
    submittedAt: item.submittedAt ?? item.createdAt ?? null,
  };
}

function normalizeAdminApplication(item) {
  const studentObj = item.student && typeof item.student === 'object' ? item.student : {};
  const scholarshipObj =
    item.scholarship && typeof item.scholarship === 'object' ? item.scholarship : {};

  return {
    id: item.id ?? item.applicationId,
    studentId: item.studentId ?? item.userId ?? studentObj.id ?? studentObj.userId ?? null,
    studentName: item.studentName ?? studentObj.name ?? item.applicantName ?? 'Unknown Student',
    studentEmail: item.studentEmail ?? studentObj.email ?? item.applicantEmail ?? '',
    marks: item.marks ?? studentObj.marks ?? item.profile?.marks ?? null,
    familyIncome: item.familyIncome ?? studentObj.familyIncome ?? item.profile?.familyIncome ?? null,
    category: item.category ?? studentObj.category ?? item.profile?.category ?? '',
    course: item.course ?? studentObj.course ?? item.profile?.course ?? '',
    state: item.state ?? studentObj.state ?? item.profile?.state ?? '',
    scholarshipId: item.scholarshipId ?? scholarshipObj.id ?? null,
    scholarshipName: item.scholarshipName ?? scholarshipObj.name ?? 'Unnamed Scholarship',
    scholarshipProvider: item.provider ?? item.scholarshipProvider ?? scholarshipObj.provider ?? '',
    scholarshipAmount: item.amount ?? item.scholarshipAmount ?? scholarshipObj.amount ?? null,
    documentUrl: item.documentUrl ?? item.document?.documentUrl ?? '',
    status: (item.status || 'PENDING').toUpperCase(),
    remark: item.remark ?? item.adminRemark ?? '',
    submittedAt: item.submittedAt ?? item.createdAt ?? null,
  };
}

export const apiService = {
  async login({ email, password }) {
    const response = await axiosClient.post('/api/auth/login', {
      email,
      password,
    });
    assertSuccess(response, 'Login');

    const data = response.data;
    if (!data || typeof data.token !== 'string' || !data.token || !data.role) {
      throw new Error('Login response is missing required authentication fields.');
    }

    return {
      token: data.token,
      role: String(data.role).toUpperCase(),
      name: data.name ?? '',
      userId: data.userId,
    };
  },

  async register({ name, email, password }) {
    const response = await axiosClient.post('/api/auth/register', {
      name,
      email,
      password,
    });
    assertSuccess(response, 'Registration');

    const data = response.data;
    if (data && typeof data.token === 'string' && data.token && data.role) {
      return {
        hasToken: true,
        token: data.token,
        role: String(data.role).toUpperCase(),
        name: data.name ?? name,
        userId: data.userId,
      };
    }

    return {
      hasToken: false,
      message:
        (typeof data?.message === 'string' && data.message) ||
        'Registration successful. Please sign in with your credentials.',
    };
  },

  async getProfile() {
    try {
      const response = await axiosClient.get('/api/profile');
      assertSuccess(response, 'Fetch profile');

      const data = response.data;
      if (!data || typeof data !== 'object') {
        return null;
      }
      const hasAnyValue =
        (data.marks !== undefined && data.marks !== null) ||
        (data.familyIncome !== undefined && data.familyIncome !== null) ||
        Boolean(data.course) ||
        Boolean(data.state);
      if (!hasAnyValue) {
        return null;
      }

      return {
        marks: data.marks ?? '',
        familyIncome: data.familyIncome ?? '',
        category: data.category ?? 'GENERAL',
        course: data.course ?? '',
        state: data.state ?? '',
      };
    } catch (error) {
      if (error?.response?.status === 404) {
        return null;
      }
      throw error;
    }
  },

  async updateProfile(profile) {
    const payload = {
      marks: Number(profile.marks),
      familyIncome: Number(profile.familyIncome),
      category: String(profile.category).trim(),
      course: String(profile.course).trim(),
      state: String(profile.state).trim(),
    };

    const response = await axiosClient.put('/api/profile', payload);
    assertSuccess(response, 'Update profile');

    const data = response.data;
    if (data && typeof data === 'object') {
      return {
        marks: data.marks ?? payload.marks,
        familyIncome: data.familyIncome ?? payload.familyIncome,
        category: data.category ?? payload.category,
        course: data.course ?? payload.course,
        state: data.state ?? payload.state,
      };
    }
    return payload;
  },

  async getScholarships() {
    const response = await axiosClient.get('/api/scholarships');
    assertSuccess(response, 'Fetch scholarships');

    if (!Array.isArray(response.data)) {
      throw new Error('Invalid scholarships response format.');
    }

    return response.data.map((item) => ({
      id: item.id,
      name: item.name,
      provider: item.provider,
      amount: item.amount,
      deadline: item.deadline,
      eligible: Boolean(item.eligible),
      reason: item.reason || '',
    }));
  },

  async uploadDocument(file) {
    const formData = new FormData();
    formData.append('file', file);

    const response = await axiosClient.post('/api/documents', formData);
    assertSuccess(response, 'Document upload');

    const documentUrl = response.data?.documentUrl;
    if (typeof documentUrl !== 'string' || !documentUrl.trim()) {
      throw new Error('Document upload did not return a valid documentUrl.');
    }

    return { documentUrl };
  },

  async submitApplication({ scholarshipId, documentUrl }) {
    const numericId = Number(scholarshipId);
    const normalizedId =
      scholarshipId !== '' && !Number.isNaN(numericId) ? numericId : scholarshipId;

    const response = await axiosClient.post('/api/applications', {
      scholarshipId: normalizedId,
      documentUrl,
    });
    assertSuccess(response, 'Application submission');
    return response.data;
  },

  async getMyApplications() {
    const response = await axiosClient.get('/api/applications');
    assertSuccess(response, 'Fetch my applications');

    if (!Array.isArray(response.data)) {
      throw new Error('Invalid applications response format.');
    }

    return response.data.map(normalizeStudentApplication);
  },

  async getAdminApplications() {
    const response = await axiosClient.get('/api/admin/applications');
    assertSuccess(response, 'Fetch admin applications');

    if (!Array.isArray(response.data)) {
      throw new Error('Invalid admin applications response format.');
    }

    return response.data.map(normalizeAdminApplication);
  },

  async updateApplicationStatus(id, { status, remark }) {
    const normalizedStatus = String(status).toUpperCase();
    if (normalizedStatus !== 'APPROVED' && normalizedStatus !== 'REJECTED') {
      throw new Error('Status must be APPROVED or REJECTED.');
    }

    const response = await axiosClient.patch(`/api/admin/applications/${id}/status`, {
      status: normalizedStatus,
      remark: remark ?? '',
    });
    assertSuccess(response, 'Update application status');
    const data = response.data && typeof response.data === 'object' ? response.data : {};
    return {
      ...data,
      status: (data.status || normalizedStatus).toUpperCase(),
      remark: data.remark ?? data.adminRemark ?? (remark ?? ''),
    };
  },
};
