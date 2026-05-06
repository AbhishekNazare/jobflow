"use client";

import React, { useEffect, useMemo, useState } from "react";
import { API_BASE, WS_URL, Job, fetchJobs, createJob } from "./lib/api";

type LiveEvent = {
  type: "STATUS" | "LOG";
  jobId: string;
  status?: string | null;
  progress?: number;
  message?: string;
  ts?: string;
};

function statusBadge(status: string) {
  const base = "rounded-full px-2.5 py-1 text-xs font-medium";
  switch (status) {
    case "COMPLETED":
      return `${base} bg-emerald-100 text-emerald-800`;
    case "FAILED":
      return `${base} bg-rose-100 text-rose-800`;
    case "RUNNING":
      return `${base} bg-blue-100 text-blue-800`;
    case "CANCELED":
      return `${base} bg-zinc-200 text-zinc-800`;
    default:
      return `${base} bg-amber-100 text-amber-800`;
  }
}

export default function Home() {
  const [jobs, setJobs] = useState<Job[]>([]);
  const [loading, setLoading] = useState(true);
  const [creating, setCreating] = useState(false);
  const [type, setType] = useState("Monthly Report");
  const [simulateFailure, setSimulateFailure] = useState(false);

  const kpis = useMemo(() => {
    const counts = { QUEUED: 0, RUNNING: 0, COMPLETED: 0, FAILED: 0, CANCELED: 0 };
    for (const j of jobs) (counts as any)[j.status] = ((counts as any)[j.status] || 0) + 1;
    return counts;
  }, [jobs]);

  async function refresh() {
    setLoading(true);
    try {
      const data = await fetchJobs();
      setJobs(data);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    refresh();
    const ws = new WebSocket(WS_URL);
    ws.onmessage = (evt) => {
      try {
        const e: LiveEvent = JSON.parse(evt.data);
        if (e.type === "STATUS" && e.jobId) {
          setJobs((prev) =>
            prev.map((j) =>
              j.id === e.jobId
                ? {
                    ...j,
                    status: (e.status as any) || j.status,
                    progress: typeof e.progress === "number" ? e.progress : j.progress,
                  }
                : j
            )
          );
        }
      } catch {}
    };
    return () => ws.close();
  }, []);

  async function onCreate() {
    setCreating(true);
    try {
      const job = await createJob({ type, simulateFailure });
      // optimistic insert
      setJobs((prev) => [job, ...prev]);
      setSimulateFailure(false);
    } finally {
      setCreating(false);
    }
  }

  return (
    <div className="grid gap-6">
      <section className="grid gap-4 md:grid-cols-5">
        <div className="rounded-2xl bg-white p-4 shadow-sm border">
          <div className="text-xs text-zinc-500">Queued</div>
          <div className="mt-1 text-2xl font-semibold">{kpis.QUEUED}</div>
        </div>
        <div className="rounded-2xl bg-white p-4 shadow-sm border">
          <div className="text-xs text-zinc-500">Running</div>
          <div className="mt-1 text-2xl font-semibold">{kpis.RUNNING}</div>
        </div>
        <div className="rounded-2xl bg-white p-4 shadow-sm border">
          <div className="text-xs text-zinc-500">Completed</div>
          <div className="mt-1 text-2xl font-semibold">{kpis.COMPLETED}</div>
        </div>
        <div className="rounded-2xl bg-white p-4 shadow-sm border">
          <div className="text-xs text-zinc-500">Failed</div>
          <div className="mt-1 text-2xl font-semibold">{kpis.FAILED}</div>
        </div>
        <div className="rounded-2xl bg-white p-4 shadow-sm border">
          <div className="text-xs text-zinc-500">Canceled</div>
          <div className="mt-1 text-2xl font-semibold">{kpis.CANCELED}</div>
        </div>
      </section>

      <section className="rounded-2xl bg-white p-5 shadow-sm border">
        <div className="flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
          <div>
            <div className="text-base font-semibold">Create job</div>
            <div className="text-sm text-zinc-600">
              Submits a background task into <span className="font-medium">Redis Streams</span> and streams progress to the UI via{" "}
              <span className="font-medium">WebSockets</span>.
            </div>
          </div>

          {/* FIXED LAYOUT: no overlap, responsive */}
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-[minmax(220px,1fr)_auto_auto] sm:items-end">
            <label className="grid gap-1 min-w-0">
              <span className="text-xs text-zinc-600">Type</span>
              <input
                value={type}
                onChange={(e) => setType(e.target.value)}
                className="h-10 w-full rounded-xl border px-3 text-sm outline-none focus:ring-2 focus:ring-zinc-900/10"
                placeholder="Monthly Report"
              />
            </label>

            <label className="flex items-center gap-2 h-10 rounded-xl border px-3 whitespace-nowrap">
              <input type="checkbox" checked={simulateFailure} onChange={(e) => setSimulateFailure(e.target.checked)} />
              <span className="text-sm text-zinc-700">simulateFailure</span>
            </label>

            <button
              onClick={onCreate}
              disabled={creating}
              className="h-10 w-full sm:w-auto rounded-xl bg-zinc-900 px-5 text-white text-sm font-medium hover:bg-zinc-800 disabled:opacity-60"
            >
              {creating ? "Submitting..." : "Submit job"}
            </button>
          </div>
        </div>
      </section>

      <section className="rounded-2xl bg-white shadow-sm border overflow-hidden">
        <div className="flex items-center justify-between px-5 py-4 border-b">
          <div>
            <div className="text-base font-semibold">Jobs</div>
            <div className="text-xs text-zinc-500">Click a job to see timeline events and live logs.</div>
          </div>
          <button onClick={refresh} className="text-sm text-zinc-700 hover:text-zinc-900">
            Refresh
          </button>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-zinc-50 text-zinc-600">
              <tr>
                <th className="text-left font-medium px-5 py-3">Job</th>
                <th className="text-left font-medium px-5 py-3">Type</th>
                <th className="text-left font-medium px-5 py-3">Status</th>
                <th className="text-left font-medium px-5 py-3">Progress</th>
                <th className="text-left font-medium px-5 py-3">Retries</th>
                <th className="text-left font-medium px-5 py-3">Created</th>
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr>
                  <td className="px-5 py-6 text-zinc-500" colSpan={6}>
                    Loading...
                  </td>
                </tr>
              ) : jobs.length === 0 ? (
                <tr>
                  <td className="px-5 py-6 text-zinc-500" colSpan={6}>
                    No jobs yet. Create one above.
                  </td>
                </tr>
              ) : (
                jobs.map((j) => (
                  <tr key={j.id} className="border-t hover:bg-zinc-50/50">
                    <td className="px-5 py-4">
                      <a className="font-medium text-zinc-900 hover:underline" href={`/jobs/${j.id}`}>
                        {j.id.slice(0, 8)}
                      </a>
                      <div className="text-xs text-zinc-500">{j.id}</div>
                    </td>
                    <td className="px-5 py-4">{j.type}</td>
                    <td className="px-5 py-4">
                      <span className={statusBadge(j.status)}>{j.status}</span>
                    </td>
                    <td className="px-5 py-4">
                      <div className="flex items-center gap-3">
                        <div className="h-2 w-32 rounded-full bg-zinc-200 overflow-hidden">
                          <div className="h-2 bg-zinc-900" style={{ width: `${Math.max(0, Math.min(100, j.progress))}%` }} />
                        </div>
                        <div className="text-xs text-zinc-600">{j.progress}%</div>
                      </div>
                    </td>
                    <td className="px-5 py-4">{j.retryCount}</td>
                    <td className="px-5 py-4 text-zinc-600">{new Date(j.createdAt).toLocaleString()}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        <div className="px-5 py-3 text-xs text-zinc-500 border-t">
          API: {API_BASE} • WS: {WS_URL}
        </div>
      </section>
    </div>
  );
}
