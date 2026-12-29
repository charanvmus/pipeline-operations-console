export interface Pipeline {
  id: number; name: string; description: string | null; sourceSystem: string;
  targetSystem: string; scheduleCron: string; owner: string; enabled: boolean;
  createdAt: string; updatedAt: string;
}
export interface JobRun {
  id: number; pipelineId: number; pipelineName: string; status: string;
  triggeredBy: string; simulateFailure: boolean; message: string | null;
  logText: string | null; startedAt: string | null; finishedAt: string | null; createdAt: string;
}
export interface AuditEntry {
  id: number; actor: string; action: string; entityType: string;
  entityId: string | null; details: string | null; createdAt: string;
}
export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number; }
export interface StatusSummary {
  totalPipelines: number; enabledPipelines: number; queuedRuns: number;
  runningRuns: number; succeededRuns: number; failedRuns: number;
}
export interface Session { token: string; username: string; role: string; }
