// Clearly separated temporary mock service for offline UI testing
// when backend endpoints are not yet available.
// Enable via VITE_USE_MOCK=true in .env.

const MOCK_STORAGE_KEY = 'scholarflow_mock_state_v1';

const DEFAULT_MOCK_STATE = {
  users: [
    {
      userId: 1,
      name: 'Aarav Kumar',
      email: 'student@demo.com',
      password: 'password123',
      role: 'STUDENT',
    },
    {
      userId: 99,
      name: 'Portal Admin',
      email: 'admin@demo.com',
      password: 'password123',
      role: 'ADMIN',
    },
  ],
  profiles: {
    1: {
      marks: 88,
      familyIncome: 180000,
      category: 'GENERAL',
      course: 'CSE',
      state: 'Tamil Nadu',
    },
  },
  scholarships: [
    {
      id: 1,
      name: 'National Merit STEM Scholarship',
      provider: 'Ministry of Education',
      amount: 75000,
      deadline: '2026-12-31',
      minMarks: 80,
      maxIncome: 300000,
      allowedCategories: ['GENERAL', 'OBC', 'SC', 'ST', 'EWS'],
    },
    {
      id: 2,
      name: 'Tamil Nadu First Graduate Grant',
      provider: 'State Higher Education Board',
      amount: 50000,
      deadline: '2026-12-25',
      minMarks: 70,
      maxIncome: 250000,
      requiredState: 'Tamil Nadu',
    },
    {
      id: 3,
      name: 'Inclusivity Excellence Fellowship',
      provider: 'Future Tech Foundation',
      amount: 100000,
      deadline: '2027-01-15',
      minMarks: 75,
      maxIncome: 400000,
      allowedCategories: ['SC', 'ST', 'OBC'],
    },
  ],
  applications: [
    {
      id: 101,
      userId: 1,
      studentName: 'Aarav Kumar',
      studentEmail: 'student@demo.com',
      scholarshipId: 1,
      scholarshipName: 'National Merit STEM Scholarship',
      documentUrl: 'https://example.com/mock-docs/aarav-marksheet.pdf',
      status: 'PENDING',
      remark: '',
    },
  ],
  currentUserId: null,
};

function loadState() {
  try {
    const raw = localStorage.getItem(MOCK_STORAGE_KEY);
    if (!raw) return structuredClone(DEFAULT_MOCK_STATE);
    return JSON.parse(raw);
  } catch {
    return structuredClone(DEFAULT_MOCK_STATE);
  }
}

function saveState(state) {
  localStorage.setItem(MOCK_STORAGE_KEY, JSON.stringify(state));
}

function delay(ms = 200) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function getCurrentUser(state) {
  const storedId = Number(localStorage.getItem('userId')) || state.currentUserId;
  return state.users.find((u) => u.userId === storedId) || null;
}

export const mockService = {
  async login({ email, password }) {
    await delay();
    const state = loadState();
    const user = state.users.find(
      (u) => u.email.toLowerCase() === email.trim().toLowerCase() && u.password === password
    );
    if (!user) {
      throw { response: { status: 401, data: { message: 'Invalid email or password.' } } };
    }
    state.currentUserId = user.userId;
    saveState(state);
    return {
      token: `mock-jwt-${user.role.toLowerCase()}-${user.userId}`,
      role: user.role,
      name: user.name,
      userId: user.userId,
    };
  },

  async register({ name, email, password }) {
    await delay();
    const state = loadState();
    const exists = state.users.some(
      (u) => u.email.toLowerCase() === email.trim().toLowerCase()
    );
    if (exists) {
      throw { response: { status: 409, data: { message: 'Email is already registered.' } } };
    }

    const userId = Math.max(0, ...state.users.map((u) => u.userId)) + 1;
    const newUser = {
      userId,
      name: name.trim(),
      email: email.trim(),
      password,
      role: 'STUDENT',
    };
    state.users.push(newUser);
    state.currentUserId = userId;
    saveState(state);

    return {
      hasToken: true,
      token: `mock-jwt-student-${userId}`,
      role: 'STUDENT',
      name: newUser.name,
      userId,
    };
  },

  async getProfile() {
    await delay();
    const state = loadState();
    const user = getCurrentUser(state);
    if (!user) throw { response: { status: 401, data: { message: 'Unauthorized' } } };
    return state.profiles[user.userId] || null;
  },

  async updateProfile(profile) {
    await delay();
    const state = loadState();
    const user = getCurrentUser(state);
    if (!user) throw { response: { status: 401, data: { message: 'Unauthorized' } } };
    const updated = {
      marks: Number(profile.marks),
      familyIncome: Number(profile.familyIncome),
      category: String(profile.category),
      course: String(profile.course),
      state: String(profile.state),
    };
    state.profiles[user.userId] = updated;
    saveState(state);
    return updated;
  },

  async getScholarships() {
    await delay();
    const state = loadState();
    const user = getCurrentUser(state);
    const profile = user ? state.profiles[user.userId] : null;

    return state.scholarships.map((s) => {
      if (!profile) {
        return {
          id: s.id,
          name: s.name,
          provider: s.provider,
          amount: s.amount,
          deadline: s.deadline,
          eligible: false,
          reason: 'Complete your Student Profile to evaluate eligibility.',
        };
      }

      const reasons = [];
      if (profile.marks < s.minMarks) {
        reasons.push(`Minimum ${s.minMarks}% marks required`);
      }
      if (profile.familyIncome > s.maxIncome) {
        reasons.push(`Family income exceeds limit of ₹${s.maxIncome.toLocaleString('en-IN')}`);
      }
      if (s.requiredState && profile.state.toLowerCase() !== s.requiredState.toLowerCase()) {
        reasons.push(`Restricted to ${s.requiredState} residents`);
      }
      if (s.allowedCategories && !s.allowedCategories.includes(profile.category)) {
        reasons.push(`Eligible categories: ${s.allowedCategories.join(', ')}`);
      }

      return {
        id: s.id,
        name: s.name,
        provider: s.provider,
        amount: s.amount,
        deadline: s.deadline,
        eligible: reasons.length === 0,
        reason:
          reasons.length === 0
            ? 'Meets academic, income, and domicile criteria.'
            : reasons.join('; '),
      };
    });
  },

  async uploadDocument(file) {
    await delay(250);
    if (!file) throw new Error('No file selected.');
    return {
      documentUrl: `https://mock-storage.local/documents/${Date.now()}-${encodeURIComponent(
        file.name
      )}`,
    };
  },

  async submitApplication({ scholarshipId, documentUrl }) {
    await delay();
    const state = loadState();
    const user = getCurrentUser(state);
    if (!user) throw { response: { status: 401, data: { message: 'Unauthorized' } } };

    const scholarship = state.scholarships.find((s) => s.id === Number(scholarshipId));
    if (!scholarship) {
      throw { response: { status: 404, data: { message: 'Scholarship not found.' } } };
    }

    const id = Math.max(100, ...state.applications.map((a) => a.id)) + 1;
    const app = {
      id,
      userId: user.userId,
      studentName: user.name,
      studentEmail: user.email,
      scholarshipId: scholarship.id,
      scholarshipName: scholarship.name,
      documentUrl,
      status: 'PENDING',
      remark: '',
    };
    state.applications.unshift(app);
    saveState(state);
    return app;
  },

  async getMyApplications() {
    await delay();
    const state = loadState();
    const user = getCurrentUser(state);
    if (!user) throw { response: { status: 401, data: { message: 'Unauthorized' } } };

    return state.applications
      .filter((a) => a.userId === user.userId)
      .map((a) => ({
        id: a.id,
        scholarshipId: a.scholarshipId,
        scholarshipName: a.scholarshipName,
        status: a.status,
        remark: a.remark,
        documentUrl: a.documentUrl,
      }));
  },

  async getAdminApplications() {
    await delay();
    const state = loadState();
    return state.applications.map((a) => {
      const profile = state.profiles[a.userId] || {};
      const scholarship = state.scholarships.find((s) => s.id === a.scholarshipId) || {};
      return {
        id: a.id,
        studentId: a.userId,
        studentName: a.studentName,
        studentEmail: a.studentEmail,
        marks: profile.marks ?? null,
        familyIncome: profile.familyIncome ?? null,
        category: profile.category ?? '',
        course: profile.course ?? '',
        state: profile.state ?? '',
        scholarshipId: a.scholarshipId,
        scholarshipName: a.scholarshipName,
        scholarshipProvider: scholarship.provider ?? '',
        scholarshipAmount: scholarship.amount ?? null,
        documentUrl: a.documentUrl,
        status: a.status,
        remark: a.remark,
      };
    });
  },

  async updateApplicationStatus(id, { status, remark }) {
    await delay();
    const state = loadState();
    const idx = state.applications.findIndex((a) => a.id === Number(id));
    if (idx === -1) {
      throw { response: { status: 404, data: { message: 'Application not found.' } } };
    }
    state.applications[idx].status = status;
    state.applications[idx].remark = remark ?? '';
    saveState(state);
    return state.applications[idx];
  },
};
