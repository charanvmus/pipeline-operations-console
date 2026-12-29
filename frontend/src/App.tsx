import { useCallback, useEffect, useRef, useState } from "react";
import { api, getToken, setToken, streamRuns } from "./api";
import type { AuditEntry, JobRun, Pipeline, Session, StatusSummary } from "./types";

type View = "pipelines" | "runs" | "audit";

const emptyForm = {
  name: "", description: "", sourceSystem: "", targetSystem: "",
  scheduleCron: "0 2 * * *", owner: "", enabled: true,
};

function fmt(iso: string | null) {
  return iso ? new Date(iso).toLocaleString() : "—";
}

export default function App() {
  const [session, setSession] = useState<Session | null>(() => {
    const raw = localStorage.getItem("poc-session");
    return raw && getToken() ? (JSON.parse(raw) as Session) : null;
  });
  const [view, setView] = useState<View>("pipelines");
  const [error, setError] = useState<string | null>(null);
  const [pipelines, setPipelines] = useState<Pipeline[]>([]);
  const [runs, setRuns] = useState<JobRun[]>([]);
  const [audit, setAudit] = useState<AuditEntry[]>([]);
  const [status, setStatus] = useState<StatusSummary | null>(null);
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [showForm, setShowForm] = useState(false);
  const [selectedRun, setSelectedRun] = useState<JobRun | null>(null);
  const [simulateFailure, setSimulateFailure] = useState(false);
  const [liveMode, setLiveMode] = useState<"sse" | "polling">("sse");
  const pollRef = useRef<number | null>(null);

  const canMutate = session?.role === "ADMIN" || session?.role === "OPERATOR";
  const canAudit = canMutate;

  const refresh = useCallback(async () => {
    try {
      const [p, r, s] = await Promise.all([api.pipelines(0, 50), api.runs(0, 50), api.status()]);
      setPipelines(p.content);
      setRuns(r.content);
      setStatus(s);
      if (canAudit) setAudit((await api.audit(0, 50)).content);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Failed to load data");
    }
  }, [canAudit]);

  useEffect(() => {
    if (!session) return;
    void refresh();
    const stopStream = streamRuns(
      (run) => {
        setLiveMode("sse");
        setRuns((prev) => {
          const next = prev.filter((r) => r.id !== run.id);
          return [run, ...next].sort((a, b) => b.id - a.id);
        });
        setSelectedRun((prev) => (prev && prev.id === run.id ? run : prev));
        void api.status().then(setStatus).catch(() => undefined);
      },
      () => {
        // SSE unavailable: fall back to polling every 2 seconds.
        setLiveMode("polling");
        if (pollRef.current === null) {
          pollRef.current = window.setInterval(() => void refresh(), 2000);
        }
      },
    );
    return () => {
      stopStream();
      if (pollRef.current !== null) window.clearInterval(pollRef.current);
      pollRef.current = null;
    };
  }, [session, refresh]);

  async function handleLogin(username: string, password: string) {
    const res = await api.login(username, password);
    setToken(res.token);
    const s: Session = { token: res.token, username: res.username, role: res.role };
    localStorage.setItem("poc-session", JSON.stringify(s));
    setSession(s);
  }

  function logout() {
    setToken(null);
    localStorage.removeItem("poc-session");
    setSession(null);
  }

  async function submitForm(ev: React.FormEvent) {
    ev.preventDefault();
    setError(null);
    if (!form.name.trim() || !form.sourceSystem.trim() || !form.targetSystem.trim()
        || !form.scheduleCron.trim() || !form.owner.trim()) {
      setError("Name, source, target, schedule, and owner are required.");
      return;
    }
    try {
      if (editingId) await api.updatePipeline(editingId, form);
      else await api.createPipeline(form);
      setShowForm(false);
      setEditingId(null);
      setForm(emptyForm);
      await refresh();
    } catch (e) {
      setError(e instanceof Error ? e.message : "Save failed");
    }
  }

  async function trigger(pipeline: Pipeline) {
    setError(null);
    try {
      const run = await api.triggerRun(pipeline.id, simulateFailure);
      setRuns((prev) => [run, ...prev.filter((r) => r.id !== run.id)]);
      setSelectedRun(run);
      setView("runs");
    } catch (e) {
      setError(e instanceof Error ? e.message : "Trigger failed");
    }
  }

  async function remove(pipeline: Pipeline) {
    if (!window.confirm(`Delete pipeline ${pipeline.name}?`)) return;
    try {
      await api.deletePipeline(pipeline.id);
      await refresh();
    } catch (e) {
      setError(e instanceof Error ? e.message : "Delete failed");
    }
  }

  if (!session) return <Login onLogin={handleLogin} />;

  return (
    <>
      <header className="topbar">
        <h1>Pipeline Operations Console</h1>
        <nav>
          <button className={view === "pipelines" ? "active" : ""} onClick={() => setView("pipelines")}>Pipelines</button>
          <button className={view === "runs" ? "active" : ""} onClick={() => setView("runs")}>Job runs</button>
          {canAudit && (
            <button className={view === "audit" ? "active" : ""} onClick={() => setView("audit")}>Audit log</button>
          )}
        </nav>
        <div className="spacer" />
        <span className="muted" style={{ color: "#cfe0f5" }}>
          {session.username} ({session.role}) · live via {liveMode === "sse" ? "SSE" : "polling"}
        </span>
        <button onClick={logout}>Log out</button>
      </header>
      <main>
        {error && <div className="error">{error}</div>}
        {status && (
          <section className="stats">
            <div className="stat"><b>{status.totalPipelines}</b><span>Pipelines ({status.enabledPipelines} enabled)</span></div>
            <div className="stat"><b>{status.runningRuns + status.queuedRuns}</b><span>Queued / running</span></div>
            <div className="stat"><b>{status.succeededRuns}</b><span>Succeeded runs</span></div>
            <div className="stat"><b>{status.failedRuns}</b><span>Failed runs</span></div>
          </section>
        )}

        {view === "pipelines" && (
          <section className="card">
            <div className="row">
              <h2 style={{ margin: 0 }}>Pipelines</h2>
              <div style={{ flex: 1 }} />
              {canMutate && (
                <>
                  <label className="checkbox" style={{ margin: 0 }}>
                    <input type="checkbox" checked={simulateFailure}
                      onChange={(e) => setSimulateFailure(e.target.checked)} />
                    Simulate failure on trigger
                  </label>
                  <button className="primary" onClick={() => { setShowForm(!showForm); setEditingId(null); setForm(emptyForm); }}>
                    New pipeline
                  </button>
                </>
              )}
            </div>
            {!canMutate && <p className="muted">Your VIEWER role is read-only. Log in as operator or admin to create pipelines or trigger runs.</p>}
            {showForm && canMutate && (
              <form onSubmit={submitForm}>
                <div className="grid2">
                  <div><label>Name *</label><input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required /></div>
                  <div><label>Owner *</label><input value={form.owner} onChange={(e) => setForm({ ...form, owner: e.target.value })} required /></div>
                  <div><label>Source system *</label><input value={form.sourceSystem} onChange={(e) => setForm({ ...form, sourceSystem: e.target.value })} required /></div>
                  <div><label>Target system *</label><input value={form.targetSystem} onChange={(e) => setForm({ ...form, targetSystem: e.target.value })} required /></div>
                  <div><label>Schedule (cron) *</label><input value={form.scheduleCron} onChange={(e) => setForm({ ...form, scheduleCron: e.target.value })} required /></div>
                  <div>
                    <label>Enabled</label>
                    <select value={String(form.enabled)} onChange={(e) => setForm({ ...form, enabled: e.target.value === "true" })}>
                      <option value="true">Enabled</option><option value="false">Disabled</option>
                    </select>
                  </div>
                </div>
                <label>Description</label>
                <textarea value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} rows={2} />
                <div className="row" style={{ marginTop: ".8rem" }}>
                  <button className="primary" type="submit">{editingId ? "Save changes" : "Create pipeline"}</button>
                  <button type="button" onClick={() => setShowForm(false)}>Cancel</button>
                </div>
              </form>
            )}
            <table>
              <thead><tr><th>Name</th><th>Source → Target</th><th>Schedule</th><th>Owner</th><th>Status</th><th>Actions</th></tr></thead>
              <tbody>
                {pipelines.map((p) => (
                  <tr key={p.id}>
                    <td><strong>{p.name}</strong>{p.description && <div className="muted">{p.description}</div>}</td>
                    <td>{p.sourceSystem} → {p.targetSystem}</td>
                    <td><code>{p.scheduleCron}</code></td>
                    <td>{p.owner}</td>
                    <td><span className={`badge ${p.enabled ? "on" : "off"}`}>{p.enabled ? "Enabled" : "Disabled"}</span></td>
                    <td>
                      <div className="row">
                        {canMutate && <button className="primary" disabled={!p.enabled} onClick={() => void trigger(p)}>Trigger run</button>}
                        {canMutate && (
                          <button onClick={() => {
                            setEditingId(p.id); setShowForm(true);
                            setForm({ name: p.name, description: p.description ?? "", sourceSystem: p.sourceSystem,
                              targetSystem: p.targetSystem, scheduleCron: p.scheduleCron, owner: p.owner, enabled: p.enabled });
                          }}>Edit</button>
                        )}
                        {session.role === "ADMIN" && <button className="danger" onClick={() => void remove(p)}>Delete</button>}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </section>
        )}

        {view === "runs" && (
          <section className="card">
            <h2 style={{ marginTop: 0 }}>Job runs <span className="muted">(simulated executor, live status)</span></h2>
            <table>
              <thead><tr><th>Run</th><th>Pipeline</th><th>Status</th><th>Triggered by</th><th>Created</th><th>Finished</th><th /></tr></thead>
              <tbody>
                {runs.map((r) => (
                  <tr key={r.id}>
                    <td>#{r.id}</td><td>{r.pipelineName}</td>
                    <td><span className={`badge ${r.status}`}>{r.status}</span></td>
                    <td>{r.triggeredBy}</td><td>{fmt(r.createdAt)}</td><td>{fmt(r.finishedAt)}</td>
                    <td><button onClick={() => setSelectedRun(r)}>Logs</button></td>
                  </tr>
                ))}
                {runs.length === 0 && <tr><td colSpan={7} className="muted">No runs yet. Trigger one from the Pipelines tab.</td></tr>}
              </tbody>
            </table>
            {selectedRun && (
              <>
                <h3>Run #{selectedRun.id} — {selectedRun.pipelineName} ({selectedRun.status})</h3>
                <p className="muted">{selectedRun.message}</p>
                <pre className="log">{selectedRun.logText ?? "No logs yet."}</pre>
              </>
            )}
          </section>
        )}

        {view === "audit" && canAudit && (
          <section className="card">
            <h2 style={{ marginTop: 0 }}>Audit log</h2>
            <table>
              <thead><tr><th>When</th><th>Actor</th><th>Action</th><th>Entity</th><th>Details</th></tr></thead>
              <tbody>
                {audit.map((a) => (
                  <tr key={a.id}>
                    <td>{fmt(a.createdAt)}</td><td>{a.actor}</td><td><code>{a.action}</code></td>
                    <td>{a.entityType}{a.entityId ? ` #${a.entityId}` : ""}</td><td>{a.details}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </section>
        )}
      </main>
    </>
  );
}

function Login({ onLogin }: { onLogin: (u: string, p: string) => Promise<void> }) {
  const [username, setUsername] = useState("admin");
  const [password, setPassword] = useState("admin123");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  return (
    <div className="login-wrap">
      <section className="card">
        <h1 style={{ marginTop: 0 }}>Pipeline Operations Console</h1>
        <p className="muted">Manage data pipelines, trigger simulated job runs, watch live status, and review the audit log.</p>
        {error && <div className="error">{error}</div>}
        <form onSubmit={async (ev) => {
          ev.preventDefault(); setBusy(true); setError(null);
          try { await onLogin(username, password); }
          catch (e) { setError(e instanceof Error ? e.message : "Login failed"); }
          finally { setBusy(false); }
        }}>
          <label>Username</label>
          <input value={username} onChange={(e) => setUsername(e.target.value)} required autoComplete="username" />
          <label>Password</label>
          <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required autoComplete="current-password" />
          <button className="primary" type="submit" disabled={busy} style={{ marginTop: "1rem", width: "100%" }}>
            {busy ? "Signing in…" : "Sign in"}
          </button>
        </form>
        <p className="muted" style={{ fontSize: ".85rem" }}>
          Demo accounts (local demo only): admin/admin123, operator/operator123, viewer/viewer123.
        </p>
      </section>
    </div>
  );
}
