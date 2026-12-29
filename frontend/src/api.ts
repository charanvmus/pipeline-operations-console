import type { AuditEntry, JobRun, Page, Pipeline, Session, StatusSummary } from "./types";

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? "";
let token: string | null = localStorage.getItem("poc-token");

export function setToken(t: string | null) {
  token = t;
  if (t) localStorage.setItem("poc-token", t); else localStorage.removeItem("poc-token");
}
export function getToken() { return token; }

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const res = await fetch(`${API_BASE}${path}`, {
    ...init,
    headers: {
      "Content-Type": "application/json",
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...(init.headers ?? {}),
    },
  });
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const body = await res.json();
      if (body.message) message = body.message;
      if (body.fieldErrors && Object.keys(body.fieldErrors).length)
        message += ": " + Object.entries(body.fieldErrors).map(([k, v]) => `${k} ${v}`).join(", ");
    } catch { /* keep default */ }
    throw new Error(message);
  }
  if (res.status === 204) return undefined as T;
  return res.json() as Promise<T>;
}

export const api = {
  login: (username: string, password: string) =>
    request<Session & { expiresInMinutes: number }>("/api/auth/login", {
      method: "POST", body: JSON.stringify({ username, password }),
    }),
  pipelines: (page = 0, size = 20) => request<Page<Pipeline>>(`/api/pipelines?page=${page}&size=${size}`),
  status: () => request<StatusSummary>("/api/pipelines/status"),
  createPipeline: (body: unknown) => request<Pipeline>("/api/pipelines", { method: "POST", body: JSON.stringify(body) }),
  updatePipeline: (id: number, body: unknown) =>
    request<Pipeline>(`/api/pipelines/${id}`, { method: "PUT", body: JSON.stringify(body) }),
  deletePipeline: (id: number) => request<void>(`/api/pipelines/${id}`, { method: "DELETE" }),
  triggerRun: (pipelineId: number, simulateFailure: boolean) =>
    request<JobRun>(`/api/pipelines/${pipelineId}/runs`, { method: "POST", body: JSON.stringify({ simulateFailure }) }),
  runs: (page = 0, size = 20) => request<Page<JobRun>>(`/api/runs?page=${page}&size=${size}`),
  audit: (page = 0, size = 20) => request<Page<AuditEntry>>(`/api/audit?page=${page}&size=${size}`),
};

/** Streams run updates over SSE using fetch so the JWT header can be sent.
 *  Returns an abort function. Calls onError if the stream fails (caller can poll instead). */
export function streamRuns(onRun: (run: JobRun) => void, onError: () => void): () => void {
  const controller = new AbortController();
  (async () => {
    try {
      const res = await fetch(`${API_BASE}/api/runs/stream`, {
        headers: { ...(token ? { Authorization: `Bearer ${token}` } : {}) },
        signal: controller.signal,
      });
      if (!res.ok || !res.body) throw new Error("stream failed");
      const reader = res.body.getReader();
      const decoder = new TextDecoder();
      let buffer = "";
      for (;;) {
        const { done, value } = await reader.read();
        if (done) break;
        buffer += decoder.decode(value, { stream: true });
        const events = buffer.split("\n\n");
        buffer = events.pop() ?? "";
        for (const evt of events) {
          const dataLine = evt.split("\n").find((l) => l.startsWith("data:"));
          const eventLine = evt.split("\n").find((l) => l.startsWith("event:"));
          if (dataLine && eventLine?.includes("run")) {
            try { onRun(JSON.parse(dataLine.slice(5).trim()) as JobRun); } catch { /* ignore */ }
          }
        }
      }
      if (!controller.signal.aborted) onError();
    } catch {
      if (!controller.signal.aborted) onError();
    }
  })();
  return () => controller.abort();
}
