// Small fetch wrapper. Errors from the backend are RFC 7807 problem details.
async function request(path, options = {}) {
  const res = await fetch(path, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
  })
  const body = await res.json().catch(() => null)
  if (!res.ok) {
    const message = body?.detail || body?.title || `Request failed (${res.status})`
    const error = new Error(message)
    error.status = res.status
    throw error
  }
  return { body, headers: res.headers, status: res.status }
}

export const api = {
  airports: () => request('/api/airports').then((r) => r.body),
  search: (from, to, date) =>
    request(`/api/flights/search?from=${from}&to=${to}&date=${date}`).then((r) => r.body),
  seats: (flightId) => request(`/api/flights/${flightId}/seats`).then((r) => r.body),
  book: (idempotencyKey, payload) =>
    request('/api/bookings', {
      method: 'POST',
      headers: { 'Idempotency-Key': idempotencyKey },
      body: JSON.stringify(payload),
    }).then((r) => ({ booking: r.body, replayed: r.headers.get('Idempotent-Replayed') === 'true' })),
}
