// Calls to the phone. Every call carries the header the server asks of writes; a 401 means this browser is no
// longer paired (revoked from the phone or expired), and the app goes back to the pairing page.

export class ApiError extends Error {
  constructor(status, code, message, detail) {
    super(message || code);
    this.status = status;
    this.code = code;
    this.detail = detail;
  }
}

export async function api(path, { method = 'GET', body } = {}) {
  let res;
  try {
    res = await fetch('/api/v2' + path, {
      method,
      credentials: 'same-origin',
      headers: { 'X-Trainable': '1', ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}) },
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError(0, 'offline', 'The phone does not answer');
  }
  let json = null;
  try { json = await res.json(); } catch { /* not JSON */ }
  if (!res.ok) {
    const e = (json && json.error) || {};
    const err = new ApiError(res.status, e.code || 'http_' + res.status, e.message || res.statusText, e.detail);
    if (res.status === 401 && err.code === 'not_paired') window.dispatchEvent(new CustomEvent('trainable:unpaired'));
    throw err;
  }
  return json ? json.data : null;
}
