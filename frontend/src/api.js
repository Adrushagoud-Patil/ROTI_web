// Small wrapper around fetch. Throws an Error with the server's message so forms can show it.
async function request(method, path, body) {
  const res = await fetch(path, {
    method,
    headers: body ? { 'Content-Type': 'application/json' } : {},
    body: body ? JSON.stringify(body) : undefined,
  });
  if (res.status === 204) return null;
  const data = await res.json().catch(() => null);
  if (!res.ok) {
    const err = data?.error;
    const fields = err?.details ? Object.entries(err.details).map(([k, v]) => `${k.replaceAll('_', ' ')} ${v}`) : [];
    throw new Error([err?.message || `Request failed (${res.status})`, ...fields].join(' · '));
  }
  return data;
}

const byCustomer = (path, customerId) => request('GET', path + (customerId ? `?customer_id=${customerId}` : ''));

export const api = {
  dashboard: () => request('GET', '/api/dashboard'),
  settings: () => request('GET', '/api/settings'),
  saveSettings: (s) => request('PUT', '/api/settings', s),

  customers: () => request('GET', '/api/customers'),
  createCustomer: (c) => request('POST', '/api/customers', c),
  updateCustomer: (id, c) => request('PUT', `/api/customers/${id}`, c),
  deleteCustomer: (id) => request('DELETE', `/api/customers/${id}`),

  saveEntry: (e) => request('POST', '/api/entries', e),

  intakes: (customerId) => byCustomer('/api/intakes', customerId),
  addIntake: (i) => request('POST', '/api/intakes', i),
  deleteIntake: (id) => request('DELETE', `/api/intakes/${id}`),

  deliveries: (customerId) => byCustomer('/api/deliveries', customerId),
  addDelivery: (d) => request('POST', '/api/deliveries', d),
  deleteDelivery: (id) => request('DELETE', `/api/deliveries/${id}`),

  payments: (customerId) => byCustomer('/api/payments', customerId),
  addPayment: (p) => request('POST', '/api/payments', p),
  deletePayment: (id) => request('DELETE', `/api/payments/${id}`),
};

export const rupees = (n) =>
  '₹' + Number(n || 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

export const today = () => new Date().toLocaleDateString('en-CA'); // yyyy-mm-dd in local time

export const sum = (rows, key) => rows.reduce((t, r) => t + Number(r[key] || 0), 0);
