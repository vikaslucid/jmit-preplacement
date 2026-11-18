// The only file that talks to the backend. Every screen calls these functions instead of using fetch directly.

const BASE = import.meta.env.VITE_API_URL ?? ''; // empty = same address as the page (the normal case)
const TOKEN_KEY = 'jmit-preplacement-token';

export const tokenStore = {
  get() {
    try { return localStorage.getItem(TOKEN_KEY); } catch { return null; }
  },
  set(token) {
    try {
      if (token) localStorage.setItem(TOKEN_KEY, token);
      else localStorage.removeItem(TOKEN_KEY);
    } catch { /* storage can be unavailable (private mode); the user just has to log in again */ }
  },
};

async function request(path, { method = 'GET', body } = {}) {
  const headers = {};
  const token = tokenStore.get();
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== undefined) headers['Content-Type'] = 'application/json';

  let res;
  try {
    res = await fetch(`${BASE}/api${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError('Cannot reach the server. Check your internet connection and try again.', 0);
  }

  let data = null;
  try { data = await res.json(); } catch { /* empty or non-JSON body */ }

  if (!res.ok) {
    // An expired or invalid token on a normal request means the user must log in again.
    if (res.status === 401 && token && !path.startsWith('/auth/')) {
      tokenStore.set(null);
      window.dispatchEvent(new Event('auth-expired'));
    }
    throw new ApiError(data?.detail || `Request failed (${res.status})`, res.status, data?.errors);
  }
  return data;
}

export class ApiError extends Error {
  constructor(message, status, fields) {
    super(message);
    this.status = status;
    this.fields = fields || {}; // per-field messages from validation errors
  }
}

export const api = {
  login: (email, password) => request('/auth/login', { method: 'POST', body: { email, password } }),
  pending: (dept) => request(dept ? '/hod/pending' : '/faculty/pending'),
  approveSignup: (id, dept) => request(dept ? `/hod/students/${id}/approve` : `/faculty/mentees/${id}/approve`, { method: 'PUT' }),
  rejectSignup: (id, dept) => request(dept ? `/hod/students/${id}/signup` : `/faculty/mentees/${id}/signup`, { method: 'DELETE' }),
  forgot: (email) => request('/auth/forgot', { method: 'POST', body: { email } }),
  reset: (token, newPassword) => request('/auth/reset', { method: 'POST', body: { token, newPassword } }),
  refresh: () => request('/auth/refresh', { method: 'POST' }),
  consent: () => request('/me/consent', { method: 'POST' }),
  // progress, notes, reports (v8)
  myProgress: () => request('/me/progress'),
  studentDetail: (id, admin) => request(admin ? `/hod/students/${id}/detail` : `/faculty/mentees/${id}/detail`),
  addNote: (id, admin, text, followUpOn) =>
    request(admin ? `/hod/students/${id}/notes` : `/faculty/mentees/${id}/notes`,
      { method: 'POST', body: { text, followUpOn: followUpOn || null } }),
  noteDone: (noteId, done) => request(`/faculty/notes/${noteId}/done`, { method: 'PUT', body: { done } }),
  followUps: () => request('/faculty/followups'),
  reportQuestion: (id) => request(`/questions/${id}/report`, { method: 'POST' }),
  reviewQuestion: (id, reviewed) => request(`/faculty/questions/${id}/reviewed`, { method: 'PUT', body: { reviewed } }),
  /** Downloads a CSV report. A plain link would not carry the login token, so fetch it and save the result. */
  downloadCsv: async (path, filename) => {
    let res;
    try {
      res = await fetch(`${BASE}/api${path}`, { headers: { Authorization: `Bearer ${tokenStore.get()}` } });
    } catch {
      throw new ApiError('Cannot reach the server. Check your internet connection and try again.', 0);
    }
    if (!res.ok) throw new ApiError(`Download failed (${res.status})`, res.status);
    const url = URL.createObjectURL(await res.blob());
    const a = document.createElement('a');
    a.href = url; a.download = filename; a.click();
    URL.revokeObjectURL(url);
  },
  contact: () => request('/me/contact'),
  saveContact: (phone, whatsappOptIn) => request('/me/contact', { method: 'PUT', body: { phone, whatsappOptIn } }),
  nudge: (id, dept) => request(dept ? `/hod/students/${id}/nudge` : `/faculty/mentees/${id}/nudge`, { method: 'POST' }),
  exportMyData: () => request('/me/export'),
  resetMenteePassword: (id) => request(`/faculty/mentees/${id}/password-reset`, { method: 'POST' }),
  hodResetPassword: (id) => request(`/hod/users/${id}/password-reset`, { method: 'POST' }),
  hodDeleteStudent: (id) => request(`/hod/students/${id}`, { method: 'DELETE' }),
  audit: ({ page = 0, size = 50, action } = {}) => {
    const q = new URLSearchParams({ page, size });
    if (action) q.set('action', action);
    return request(`/hod/audit?${q}`);
  },
  me: () => request('/auth/me'),

  topics: () => request('/topics'),
  topic: (id) => request(`/topics/${id}`),
  // level: BEGINNER | INTERMEDIATE | ADVANCED, section: a section name. Both optional (see the topic page).
  quiz: (id, { level, section } = {}) => {
    const q = new URLSearchParams();
    if (level) q.set('level', level);
    if (section) q.set('section', section);
    const s = q.toString();
    return request(`/topics/${id}/quiz${s ? `?${s}` : ''}`);
  },
  codingProblems: () => request('/coding/problems'),
  codingProblem: (id) => request(`/coding/problems/${id}`),
  codingSubmissions: (id) => request(`/coding/problems/${id}/submissions`),
  runCode: (id, language, code) => request(`/coding/problems/${id}/run`, { method: 'POST', body: { language, code } }),
  submitCode: (id, language, code) => request(`/coding/problems/${id}/submit`, { method: 'POST', body: { language, code } }),
  createCodingProblem: (body) => request('/faculty/coding/problems', { method: 'POST', body }),
  setCodingActive: (id, value) => request(`/faculty/coding/problems/${id}/active?value=${value}`, { method: 'PUT' }),
  deleteCodingProblem: (id) => request(`/faculty/coding/problems/${id}`, { method: 'DELETE' }),
  startMock: (topicId, level) => request(`/mock/start?topicId=${topicId}${level ? `&level=${level}` : ''}`, { method: 'POST' }),
  submitMock: (sessionId, answers) => request(`/mock/${sessionId}/submit`, { method: 'POST', body: { answers } }),
  submit: (id, answers, { level, section } = {}) =>
    request(`/topics/${id}/attempts`, {
      method: 'POST',
      body: { answers, level: level || null, section: section || null },
    }),

  // faculty question management
  manageList: (topicId, { section, level } = {}) => {
    const q = new URLSearchParams({ topicId });
    if (section) q.set('section', section);
    if (level) q.set('level', level);
    return request(`/faculty/questions?${q}`);
  },
  manageCreate: (body) => request('/faculty/questions', { method: 'POST', body }),
  manageUpdate: (id, body) => request(`/faculty/questions/${id}`, { method: 'PUT', body }),
  saveHandout: (topicId, handout) => request(`/faculty/questions/topics/${topicId}/handout`, { method: 'PUT', body: { handout } }),
  manageRemove: (id) => request(`/faculty/questions/${id}`, { method: 'DELETE' }),

  // video lessons (YouTube links; faculty add/remove)
  videos: () => request('/videos'),
  topicVideos: (id) => request(`/topics/${id}/videos`),
  videoAdd: (body) => request('/faculty/videos', { method: 'POST', body }),
  videoRemove: (id) => request(`/faculty/videos/${id}`, { method: 'DELETE' }),

  // mentors and the HOD
  addMentee: (body) => request('/faculty/mentees', { method: 'POST', body }),
  addMenteesBulk: (body) => request('/faculty/mentees/bulk', { method: 'POST', body }),
  removeMentee: (studentId) => request(`/faculty/mentees/${studentId}`, { method: 'DELETE' }),
  hodMentors: (departmentId) => request(`/hod/mentors${departmentId ? `?departmentId=${departmentId}` : ''}`),
  departments: () => request('/hod/departments'),
  createDepartment: (body) => request('/hod/departments', { method: 'POST', body }),
  updateDepartment: (id, body) => request(`/hod/departments/${id}`, { method: 'PUT', body }),
  deleteDepartment: (id) => request(`/hod/departments/${id}`, { method: 'DELETE' }),
  adminTopics: () => request('/hod/topics'),
  createTopic: (body) => request('/hod/topics', { method: 'POST', body }),
  placements: (departmentId) => request(`/placements${departmentId ? `?departmentId=${departmentId}` : ''}`),
  addPlacement: (body) => request('/placements', { method: 'POST', body }),
  deletePlacement: (id) => request(`/placements/${id}`, { method: 'DELETE' }),
  placementStats: () => request('/hod/placements/stats'),
  setDepartmentAdmin: (userId, admin) =>
    request(`/hod/users/${userId}/department-admin`, { method: 'PUT', body: { admin } }),
  moveDepartment: (userId, departmentId) =>
    request(`/hod/users/${userId}/department`, { method: 'PUT', body: { departmentId } }),
  hodCreateMentor: (body) => request('/hod/mentors', { method: 'POST', body }),
  hodCohort: ({ departmentId, mentorId, unassigned, band, batch, sort, search, inactive, page, size } = {}) => {
    const q = new URLSearchParams();
    if (search) q.set('q', search);
    if (inactive) q.set('inactive', inactive);
    if (size) { q.set('size', size); q.set('page', page || 0); }
    if (departmentId) q.set('departmentId', departmentId);
    if (mentorId) q.set('mentorId', mentorId);
    if (unassigned) q.set('unassigned', 'true');
    if (band) q.set('band', band);
    if (batch) q.set('batch', batch);
    if (sort) q.set('sort', sort);
    const s = q.toString();
    return request(`/hod/cohort${s ? `?${s}` : ''}`);
  },
  hodAssign: (studentId, mentorId) =>
    request(`/hod/students/${studentId}/mentor`, { method: 'PUT', body: { mentorId: mentorId || null } }),
  changePassword: (currentPassword, newPassword) =>
    request('/auth/password', { method: 'PUT', body: { currentPassword, newPassword } }),

  // edit and delete accounts
  hodEditUser: (id, body) => request(`/hod/users/${id}`, { method: 'PUT', body }),
  hodDeleteMentor: (id) => request(`/hod/mentors/${id}`, { method: 'DELETE' }),
  editMentee: (id, body) => request(`/faculty/mentees/${id}`, { method: 'PUT', body }),
  deleteMentee: (id) => request(`/faculty/mentees/${id}/account`, { method: 'DELETE' }),

  // placement notice board
  notices: () => request('/notices'),
  noticeCount: () => request('/notices/count'),
  noticesSeen: () => request('/notices/seen', { method: 'POST' }),
  postNotice: (body) => request('/notices', { method: 'POST', body }),
  updateNotice: (id, body) => request(`/notices/${id}`, { method: 'PUT', body }),
  closeNotice: (id, closed) => request(`/notices/${id}/closed`, { method: 'PUT', body: { closed } }),
  deleteNotice: (id) => request(`/notices/${id}`, { method: 'DELETE' }),

  // activity tracking
  ping: () => request('/me/ping', { method: 'POST' }),
  myActivity: () => request('/me/activity'),

  dashboard: () => request('/me/dashboard'),

  cohort: ({ band, batch, sort, search, inactive, page, size } = {}) => {
    const q = new URLSearchParams();
    if (search) q.set('q', search);
    if (inactive) q.set('inactive', inactive);
    if (size) { q.set('size', size); q.set('page', page || 0); }
    if (band) q.set('band', band);
    if (batch) q.set('batch', batch);
    if (sort) q.set('sort', sort);
    const s = q.toString();
    return request(`/faculty/cohort${s ? `?${s}` : ''}`);
  },
};
