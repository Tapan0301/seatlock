// All calls go through the api-gateway (proxied by Vite to http://localhost:8080).

export class ApiError extends Error {
  constructor(status, body) {
    super(body?.detail || body?.title || `HTTP ${status}`)
    this.status = status
    this.code = body?.code
    this.body = body
  }
}

async function request(method, path, { userId, adminKey, idempotencyKey, body } = {}) {
  const headers = {}
  if (userId) headers['X-User-Id'] = userId
  if (adminKey) headers['X-Admin-Key'] = adminKey
  if (idempotencyKey) headers['Idempotency-Key'] = idempotencyKey
  if (body !== undefined) headers['Content-Type'] = 'application/json'

  const res = await fetch(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
  const text = await res.text()
  let data = null
  if (text) {
    try { data = JSON.parse(text) } catch { data = { detail: text } }
  }
  if (!res.ok) throw new ApiError(res.status, data)
  return { status: res.status, data, requestId: res.headers.get('X-Request-Id') }
}

export const api = {
  createEvent: (adminKey, event) =>
    request('POST', '/api/v1/admin/events', { adminKey, body: event }),

  seats: (userId, eventId) =>
    request('GET', `/api/v1/events/${eventId}/seats`, { userId }),

  hold: (userId, eventId, seatId) =>
    request('POST', `/api/v1/events/${eventId}/holds`, {
      userId, idempotencyKey: crypto.randomUUID(), body: { seatId },
    }),

  booking: (userId, id) => request('GET', `/api/v1/bookings/${id}`, { userId }),

  confirm: (userId, id) => request('POST', `/api/v1/bookings/${id}/confirm`, { userId }),

  cancel: (userId, id) => request('DELETE', `/api/v1/bookings/${id}`, { userId }),

  notifications: (userId) => request('GET', '/api/v1/notifications', { userId }),
}
