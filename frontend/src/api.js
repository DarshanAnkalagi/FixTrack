const API_ORIGIN = (import.meta.env.VITE_API_URL || '').replace(/\/+$/, '');
const BASE = `${API_ORIGIN}/api`;

export const PRODUCT_CATEGORIES = [
  { value: 'ELECTRONICS', label: 'Electronics' },
  { value: 'HOME_APPLIANCES', label: 'Home Appliances' },
  { value: 'GADGETS', label: 'Gadgets' },
  { value: 'FURNITURE', label: 'Furniture' },
  { value: 'OTHER', label: 'Other' },
];

export const REPAIR_STATUSES = [
  { value: 'REPORTED', label: 'Reported' },
  { value: 'IN_PROGRESS', label: 'In progress' },
  { value: 'COMPLETED', label: 'Completed' },
];

export const SECURITY_QUESTIONS = [
  { value: 'FIRST_SCHOOL', label: 'What was the name of your first school?' },
  { value: 'BIRTH_CITY', label: 'In which city were you born?' },
  { value: 'FIRST_PHONE', label: 'What was the model of your first mobile phone?' },
  { value: 'CHILDHOOD_NICKNAME', label: 'What was your childhood nickname?' },
  { value: 'FAVOURITE_TEACHER', label: 'What is the name of your favourite teacher?' },
];

export const getToken = () => localStorage.getItem('token');
export const getUser = () => JSON.parse(localStorage.getItem('user') || 'null');
export const saveSession = ({ token, name, email }) => {
  localStorage.setItem('token', token);
  localStorage.setItem('user', JSON.stringify({ name, email }));
};
export const logout = () => localStorage.clear();

async function request(path, { method = 'GET', body, form } = {}) {
  const headers = {};
  const token = getToken();
  if (token) headers.Authorization = `Bearer ${token}`;
  let payload;
  if (form) payload = form;
  else if (body) { headers['Content-Type'] = 'application/json'; payload = JSON.stringify(body); }

  const res = await fetch(BASE + path, { method, headers, body: payload });

  if (res.status === 401 && !path.startsWith('/auth')) {
    logout();
    window.location.href = '/login';
    throw new Error('Session expired. Please log in again.');
  }

  const isJson = (res.headers.get('content-type') || '').includes('json');
  if (!res.ok) {
    let msg = `Request failed (${res.status})`;
    if (isJson) {
      try { msg = (await res.json()).message || msg; } catch { /* ignore */ }
    }
    throw new Error(msg);
  }
  if (res.status === 204) return null;
  if (!isJson) return res;

  // Unwrap ApiResponse<T> ({ success, message, data })
  const json = await res.json();
  if (json && typeof json === 'object' && 'success' in json) {
    if (!json.success) throw new Error(json.message || 'Request failed');
    return json.data;
  }
  return json;
}

export const api = {
  register: (b) => request('/auth/register', { method: 'POST', body: b }),
  login: (b) => request('/auth/login', { method: 'POST', body: b }),
  securityQuestion: (b) => request('/auth/forgot-password/question', { method: 'POST', body: b }),
  verifySecurityAnswer: (b) => request('/auth/forgot-password/verify', { method: 'POST', body: b }),
  resetPassword: (b) => request('/auth/reset-password', { method: 'POST', body: b }),
  changePassword: (b) => request('/auth/change-password', { method: 'POST', body: b }),

  dashboard: () => request('/dashboard'),
  startExpenseReport: () => request('/reports/expenses'),
  getReport: (id) => request(`/reports/${id}`),
  runReminders: () => request('/reminders/run', { method: 'POST' }),

  products: ({ status, category, sort } = {}) => {
    const q = new URLSearchParams();
    if (status && status !== 'ALL') q.set('status', status);
    if (category && category !== 'ALL') q.set('category', category);
    if (sort) q.set('sort', sort);
    const qs = q.toString();
    return request(`/products${qs ? `?${qs}` : ''}`);
  },
  product: (id) => request(`/products/${id}`),
  extractReceipt: (file) => {
    const form = new FormData();
    form.append('file', file);
    return request('/products/extract-receipt', { method: 'POST', form });
  },
  createProduct: (b) => request('/products', { method: 'POST', body: b }),
  updateProduct: (id, b) => request(`/products/${id}`, { method: 'PUT', body: b }),
  deleteProduct: (id) => request(`/products/${id}`, { method: 'DELETE' }),

  repairs: (pid) => request(`/products/${pid}/repairs`),
  addRepair: (pid, b) => request(`/products/${pid}/repairs`, { method: 'POST', body: b }),
  updateRepair: (id, b) => request(`/repairs/${id}`, { method: 'PUT', body: b }),
  deleteRepair: (id) => request(`/repairs/${id}`, { method: 'DELETE' }),

  receipts: (pid) => request(`/products/${pid}/receipts`),
  storageUsage: () => request('/receipts/usage'),
  uploadReceipt: (pid, file) => {
    const form = new FormData();
    form.append('file', file);
    return request(`/products/${pid}/receipts`, { method: 'POST', form });
  },
  deleteReceipt: (id) => request(`/receipts/${id}`, { method: 'DELETE' }),
  // Auth header is required, so fetch as a blob and open it in a new tab synchronously.
  openReceipt: async (id) => {
    const tab = window.open('', '_blank');
    try {
      const res = await request(`/receipts/${id}/download`);
      const blob = await res.blob();
      const url = URL.createObjectURL(blob);
      if (tab) tab.location.href = url;
      else window.open(url, '_blank');
      setTimeout(() => URL.revokeObjectURL(url), 60000);
    } catch (err) {
      if (tab) tab.close();
      throw err;
    }
  },
};

export const money = (n) =>
  new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(n ?? 0);
