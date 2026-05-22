/** Shared Vite env helpers for API + WebSocket clients. */

const DEV_API_BASE = "http://localhost:8000/api/v1";
const DEV_WS_URL = "ws://localhost:8000/ws";

/** REST prefix including `/api/v1` (used as Axios baseURL). */
export function getApiBaseUrl(): string {
  const fromEnv = import.meta.env.VITE_API_BASE_URL?.trim();
  if (fromEnv) return fromEnv.replace(/\/$/, "");
  return import.meta.env.DEV ? DEV_API_BASE : "/api/v1";
}

/** Backend origin without `/api/v1` — for health/docs links in the UI. */
export function getApiOrigin(): string {
  return getApiBaseUrl().replace(/\/api\/v1\/?$/, "");
}

/** Full WebSocket URL with JWT query param for raw `/ws` protocol. */
export function buildWebSocketUrl(token: string): string {
  const fromEnv = import.meta.env.VITE_WS_URL?.trim();
  const base = fromEnv
    ? fromEnv.replace(/\/$/, "")
    : import.meta.env.DEV
      ? DEV_WS_URL
      : `${window.location.protocol === "https:" ? "wss" : "ws"}://${window.location.host}/ws`;

  const separator = base.includes("?") ? "&" : "?";
  return `${base}${separator}token=${encodeURIComponent(token)}`;
}
