const API_BASE = (import.meta.env.VITE_API_BASE_URL || "/api/v1").replace(/\/$/, "");
const ACCESS_TOKEN_KEY = "opm.access";
const REFRESH_TOKEN_KEY = "opm.refresh";

export class ApiError extends Error {
  constructor(
    message: string,
    public readonly status: number,
  ) {
    super(message);
    this.name = "ApiError";
  }
}

export function saveTokens(accessToken: string, refreshToken: string) {
  sessionStorage.setItem(ACCESS_TOKEN_KEY, accessToken);
  sessionStorage.setItem(REFRESH_TOKEN_KEY, refreshToken);
}

export function clearTokens() {
  sessionStorage.removeItem(ACCESS_TOKEN_KEY);
  sessionStorage.removeItem(REFRESH_TOKEN_KEY);
}

export function hasAccessToken() {
  return Boolean(sessionStorage.getItem(ACCESS_TOKEN_KEY));
}

let refreshRequest: Promise<boolean> | null = null;

function expireSession() {
  clearTokens();
  window.dispatchEvent(new Event("opm:session-expired"));
}

async function refreshAccessToken(): Promise<boolean> {
  const refreshToken = sessionStorage.getItem(REFRESH_TOKEN_KEY);
  if (!refreshToken) return false;
  if (!refreshRequest) {
    refreshRequest = fetch(`${API_BASE}/auth/refresh`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ refreshToken }),
    })
      .then(async (response) => {
        if (!response.ok) return false;
        const tokens = (await response.json()) as {
          accessToken: string;
          refreshToken: string;
        };
        saveTokens(tokens.accessToken, tokens.refreshToken);
        return true;
      })
      .catch(() => false)
      .finally(() => {
        refreshRequest = null;
      });
  }
  return refreshRequest;
}

async function performRequest<T>(
  path: string,
  options: RequestInit,
  retry: boolean,
): Promise<T> {
  const headers = new Headers(options.headers);
  if (options.body && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }
  const accessToken = sessionStorage.getItem(ACCESS_TOKEN_KEY);
  if (accessToken) headers.set("Authorization", `Bearer ${accessToken}`);

  const response = await fetch(`${API_BASE}${path}`, { ...options, headers });
  const isPublicAuthEndpoint = [
    "/auth/login",
    "/auth/register",
    "/auth/refresh",
    "/auth/forgot-password",
    "/auth/reset-password",
    "/auth/email-verification/confirm",
  ].includes(path);
  if (response.status === 401 && retry && !isPublicAuthEndpoint) {
    if (await refreshAccessToken()) {
      return performRequest<T>(path, options, false);
    }
  }
  if (!response.ok) {
    let message = `Não foi possível concluir a solicitação (${response.status}).`;
    try {
      const body = (await response.json()) as { message?: string; detail?: string };
      message = body.message || body.detail || message;
    } catch {
      // Error responses without a JSON body keep the generic message.
    }
    if (response.status === 401 && !isPublicAuthEndpoint) expireSession();
    throw new ApiError(message, response.status);
  }
  if (response.status === 204) return undefined as T;
  return (await response.json()) as T;
}

export const api = {
  get: <T>(path: string) => performRequest<T>(path, { method: "GET" }, true),
  post: <T>(path: string, body?: unknown) =>
    performRequest<T>(
      path,
      { method: "POST", body: body === undefined ? undefined : JSON.stringify(body) },
      true,
    ),
  put: <T>(path: string, body: unknown) =>
    performRequest<T>(path, { method: "PUT", body: JSON.stringify(body) }, true),
  patch: <T>(path: string, body: unknown) =>
    performRequest<T>(path, { method: "PATCH", body: JSON.stringify(body) }, true),
  delete: <T>(path: string) => performRequest<T>(path, { method: "DELETE" }, true),
};

export function queryString(values: Record<string, string | number | undefined>) {
  const params = new URLSearchParams();
  Object.entries(values).forEach(([key, value]) => {
    if (value !== undefined && String(value).trim() !== "") params.set(key, String(value));
  });
  return params.toString();
}

export function formatCurrency(amount: number, currency = "BRL") {
  return new Intl.NumberFormat("pt-BR", { style: "currency", currency }).format(amount);
}
