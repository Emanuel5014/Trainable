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

/** [raw]: a File or Blob sent as it is (uploads), with [headers] added. */
export async function api(path, { method = 'GET', body, raw, headers = {} } = {}) {
  let res;
  try {
    res = await fetch('/api/v2' + path, {
      method,
      credentials: 'same-origin',
      headers: { 'X-Trainable': '1', ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}), ...headers },
      body: raw !== undefined ? raw : body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError(0, 'offline', 'The phone does not answer');
  }
  let json = null;
  try { json = await res.json(); } catch { /* not JSON */ }
  if (!res.ok) {
    const e = (json && json.error) || {};
    const err = new ApiError(res.status, e.code || 'http_' + res.status, e.message || res.statusText, e.detail);
    // Some answers say what happened in data even when they are not 2xx (a save refused with 409 or 422)
    if (json && json.data !== undefined) err.data = json.data;
    if (res.status === 401 && err.code === 'not_paired') window.dispatchEvent(new CustomEvent('trainable:unpaired'));
    throw err;
  }
  return json ? json.data : null;
}

/**
 * Sends [file] with upload progress (fetch has none): [onProgress] gets 0..1. Resolves with the answer's data, rejects
 * with an ApiError like [api].
 */
export function upload(path, file, { onProgress, headers = {} } = {}) {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open('POST', '/api/v2' + path);
    xhr.withCredentials = true;
    xhr.setRequestHeader('X-Trainable', '1');
    for (const [k, v] of Object.entries(headers)) xhr.setRequestHeader(k, v);
    xhr.upload.onprogress = (e) => { if (e.lengthComputable && onProgress) onProgress(e.loaded / e.total); };
    xhr.onerror = () => reject(new ApiError(0, 'offline', 'The phone does not answer'));
    xhr.onload = () => {
      let json = null;
      try { json = JSON.parse(xhr.responseText); } catch { /* not JSON */ }
      if (xhr.status >= 200 && xhr.status < 300) return resolve(json ? json.data : null);
      const e = (json && json.error) || {};
      const err = new ApiError(xhr.status, e.code || 'http_' + xhr.status, e.message || xhr.statusText, e.detail);
      if (xhr.status === 401 && err.code === 'not_paired') window.dispatchEvent(new CustomEvent('trainable:unpaired'));
      reject(err);
    };
    xhr.send(file);
  });
}
