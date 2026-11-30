/**
 * Centralized API client
 * - Attaches Bearer token to all requests
 * - Handles JSON, plain-text and boolean responses
 * - Surfaces HTTP errors clearly
 */

const BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:9000';

// getToken is injected by AuthProvider via setApiTokenProvider()
let _getToken = null;

export function setApiTokenProvider(fn) {
  _getToken = fn;
}

async function request(method, path, body = undefined, options = {}) {
  const token = _getToken ? await _getToken() : null;

  const headers = {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  };

  const config = {
    method,
    headers,
    signal: options.signal,
  };

  if (body !== undefined) {
    config.body = JSON.stringify(body);
  }

  let response;
  try {
    response = await fetch(`${BASE_URL}${path}`, config);
  } catch (err) {
    if (err.name === 'AbortError') throw err;
    throw new Error('Network error — could not reach the API Gateway. Ensure it is running on ' + BASE_URL);
  }

  if (!response.ok) {
    let detail = `HTTP ${response.status}`;
    try {
      const text = await response.text();
      if (text) {
        try {
          const body = JSON.parse(text);
          detail = body.detail || body.message || body.error || text;
        } catch {
          detail = text;
        }
      }
    } catch {
      /* ignore */
    }

    if (response.status === 401) throw new Error('Unauthorized — your session may have expired. Please log in again.');
    if (response.status === 403) throw new Error('Forbidden — you do not have permission to perform this action.');
    if (response.status === 503) throw new Error('Service unavailable — the downstream microservice is temporarily unreachable.');
    throw new Error(detail);
  }

  // Determine response type from Content-Type
  const contentType = response.headers.get('Content-Type') || '';

  if (response.status === 204 || response.headers.get('Content-Length') === '0') {
    return null;
  }

  if (contentType.includes('application/json')) {
    return response.json();
  }

  // Plain text (e.g. "Order placed Successfully", boolean "true"/"false")
  const text = await response.text();

  if (text === 'true') return true;
  if (text === 'false') return false;

  return text;
}

const apiClient = {
  get: (path, options) => request('GET', path, undefined, options),
  post: (path, body, options) => request('POST', path, body, options),
  put: (path, body, options) => request('PUT', path, body, options),
};

export default apiClient;
