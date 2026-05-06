export const API_BASE = process.env.NEXT_PUBLIC_API_BASE || "http://localhost:8080";
export const WS_URL = process.env.NEXT_PUBLIC_WS_URL || "ws://localhost:8080/ws";

export type JobStatus = "QUEUED" | "RUNNING" | "COMPLETED" | "FAILED" | "CANCELED";

export type Job = {
  id: string;
  type: string;
  status: JobStatus;
  progress: number;
  retryCount: number;
  simulateFailure: boolean;
  createdAt: string;
  updatedAt: string;
};

export type JobEvent = {
  id: number;
  jobId: string;
  eventType: string;
  message: string;
  createdAt: string;
};

export async function fetchJobs(): Promise<Job[]> {
  const res = await fetch(`${API_BASE}/api/jobs`, { cache: "no-store" });
  if (!res.ok) throw new Error("Failed to fetch jobs");
  return res.json();
}

export async function fetchJob(id: string): Promise<{ job: Job; events: JobEvent[] }> {
  const res = await fetch(`${API_BASE}/api/jobs/${id}`, { cache: "no-store" });
  if (!res.ok) throw new Error("Failed to fetch job");
  return res.json();
}

export async function createJob(payload: { type: string; simulateFailure: boolean }): Promise<Job> {
  const res = await fetch(`${API_BASE}/api/jobs`, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify(payload),
  });
  if (!res.ok) throw new Error("Failed to create job");
  return res.json();
}

export async function retryJob(id: string): Promise<Job> {
  const res = await fetch(`${API_BASE}/api/jobs/${id}/retry`, { method: "POST" });
  if (!res.ok) throw new Error("Failed to retry job");
  return res.json();
}

export async function cancelJob(id: string): Promise<void> {
  const res = await fetch(`${API_BASE}/api/jobs/${id}/cancel`, { method: "POST" });
  if (!res.ok) throw new Error("Failed to cancel job");
}
