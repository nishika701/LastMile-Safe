async function request(url, options = {}) {
  const res = await fetch(url, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers || {}),
    },
  });

  if (res.status === 204) {
    return null;
  }

  const text = await res.text();
  const data = text ? JSON.parse(text) : null;

  if (!res.ok) {
    const message = data?.message || data?.error || `Request failed (${res.status})`;
    const err = new Error(message);
    err.status = res.status;
    throw err;
  }

  return data;
}

export const api = {
  getContacts: () => request('/api/contacts'),
  addContact: (payload) =>
    request('/api/contacts', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  deleteContact: (id) =>
    request(`/api/contacts/${id}`, {
      method: 'DELETE',
    }),

  listSessions: () => request('/api/sessions'),
  getSession: (id) => request(`/api/sessions/${id}`),
  startWalk: (payload, idempotencyKey) =>
    request('/api/sessions', {
      method: 'POST',
      headers: idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : {},
      body: JSON.stringify(payload),
    }),

  addCheckpoint: (id, payload, idempotencyKey) =>
    request(`/api/sessions/${id}/checkpoints`, {
      method: 'POST',
      headers: idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : {},
      body: JSON.stringify(payload),
    }),

  presignUpload: (id, payload) =>
    request(`/api/sessions/${id}/presign`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  uploadToPresignedUrl: async (uploadUrl, file) => {
    const res = await fetch(uploadUrl, {
      method: 'PUT',
      headers: {
        'Content-Type': file.type || 'application/octet-stream',
      },
      body: file,
    });
    if (!res.ok) {
      throw new Error(`S3 upload failed (${res.status})`);
    }
  },

  markSafe: (id, idempotencyKey) =>
    request(`/api/sessions/${id}/safe`, {
      method: 'POST',
      headers: idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : {},
    }),

  extendWalk: (id, extraSeconds = 600, idempotencyKey) =>
    request(`/api/sessions/${id}/extend`, {
      method: 'POST',
      headers: idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : {},
      body: JSON.stringify({ extraSeconds }),
    }),

  triggerSos: (id, idempotencyKey) =>
    request(`/api/sessions/${id}/sos`, {
      method: 'POST',
      headers: idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : {},
    }),

  trackPublic: (shareToken) => request(`/api/public/track/${encodeURIComponent(shareToken)}`),
};
