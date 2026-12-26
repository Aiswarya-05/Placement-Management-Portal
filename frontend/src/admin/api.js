export const API_URL = (
  import.meta.env.VITE_API_BASE_URL ||
  import.meta.env.VITE_API_URL ||
  "http://localhost:8080"
).replace(/\/+$/, "");

export function handleUnauthorized() {
  localStorage.removeItem("token");
  sessionStorage.setItem("authNotice", "Your session has expired. Please login again.");
  window.location.reload();
}

export function authHeaders() {
  return {
    Authorization: `Bearer ${localStorage.getItem("token")}`,
    "Content-Type": "application/json"
  };
}

export async function readError(response, fallback) {
  const text = await response.text();
  try {
    const data = JSON.parse(text);
    return data.message || data.error || fallback;
  } catch {
    return text || fallback;
  }
}

export async function api(path, options = {}) {
  const response = await fetch(`${API_URL}${path}`, {
    ...options,
    headers: {
      ...authHeaders(),
      ...(options.headers || {})
    }
  });

  if (response.status === 401) {
    handleUnauthorized();
    throw new Error("Session expired. Please login again.");
  }

  if (!response.ok) {
    throw new Error(await readError(response, `Request failed (${response.status})`));
  }

  const text = await response.text();
  if (!text) {
    return null;
  }

  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}
