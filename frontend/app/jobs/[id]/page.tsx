"use client";

import React, { useEffect, useMemo, useState } from "react";
import { WS_URL, Job, JobEvent, fetchJob, retryJob, cancelJob } from "../../lib/api";

type LiveEvent = {
  type: "STATUS" | "LOG";
  jobId: string;
  status?: string | null;
  progress?: number;
  message?: string;
  ts?: string;
};

function badge(status: string) {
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

export default function JobDetail({ params }: { params: { id: string } }) {
  const id = params.id;
  const [job, setJob] = useState<Job | null>(null);
  const [events, setEvents] = useState<JobEvent[]>([]);
  const [liveLogs, setLiveLogs] = useState<LiveEvent[]>([]);
  const [loading, setLoading] = useState(true);

  async function load() {
    setLoading(true);
    try {
      const data = await fetchJob(id);
      setJob(data.job);
      setEvents(data.events);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
    const ws = new WebSocket(WS_URL);
    ws.onmessage = (evt) => {
      try {
        const e: LiveEvent = JSON.parse(evt.data);
        if (e.jobId !== id) return;
        if (e.type === "STATUS") {
          setJob((prev) =>
            prev
              ? {
                  ...prev,
                  status: (e.status as any) || prev.status,
                  progress: typeof e.progress === "number" ? e.progress : prev.progress,
                }
              : prev
          );
        } else if (e.type === "LOG") {
          setLiveLogs((prev) => [e, ...prev].slice(0, 50));
        }
      } catch {}
    };
    return () => ws.close();
  }, [id]);

  const timeline = useMemo(() => events.slice().reverse(), [events]);

  async function onRetry() {
    if (!job) return;
    const updated = await retryJob(job.id);
    setJob(updated);
    await load();
  }

  async function onCancel() {
    if (!job) return;
    await cancelJob(job.id);
  }

  return (
    <div className="grid gap-6">
      <div className="flex items-center justify-between">
        <div>
          <a className="text-sm text-zinc-600 hover:text-zinc-900" href="/">← Back</a>
          <div className="mt-2 text-xl font-semibold">Job {id.slice(0, 8)}</div>
          <div className="text-sm text-zinc-600">{id}</div>
        </div>
        <div className="flex items-center gap-2">
          <button
            onClick={onCancel}
            className="h-10 rounded-xl border px-4 text-sm font-medium hover:bg-zinc-50"
            disabled={!job || job.status !== "RUNNING"}
            title="Cooperative cancellation; worker checks a Redis flag."
          >
            Cancel
          </button>
          <button
            onClick={onRetry}
            className="h-10 rounded-xl bg-zinc-900 px-4 text-sm font-medium text-white hover:bg-zinc-800 disabled:opacity-60"
            disabled={!job || job.status !== "FAILED"}
          >
            Retry
          </button>
        </div>
      </div>

      <section className="rounded-2xl bg-white p-5 shadow-sm border">
        {loading || !job ? (
          <div className="text-sm text-zinc-500">Loading...</div>
        ) : (
          <div className="grid gap-4 md:grid-cols-3">
            <div className="md:col-span-2">
              <div className="flex items-center gap-3">
                <span className={badge(job.status)}>{job.status}</span>
                <div className="text-sm text-zinc-600">Type: <span className="text-zinc-900 font-medium">{job.type}</span></div>
              </div>

              <div className="mt-4">
                <div className="flex items-center justify-between text-xs text-zinc-600">
                  <span>Progress</span>
                  <span>{job.progress}%</span>
                </div>
                <div className="mt-2 h-2 w-full rounded-full bg-zinc-200 overflow-hidden">
                  <div className="h-2 bg-zinc-900" style={{ width: `${Math.max(0, Math.min(100, job.progress))}%` }} />
                </div>
              </div>

              <div className="mt-4 grid gap-2 text-sm text-zinc-600">
                <div>Retries: <span className="text-zinc-900 font-medium">{job.retryCount}</span></div>
                <div>simulateFailure: <span className="text-zinc-900 font-medium">{String(job.simulateFailure)}</span></div>
              </div>
            </div>

            <div className="rounded-2xl bg-zinc-50 border p-4">
              <div className="text-sm font-semibold">Live logs</div>
              <div className="mt-2 max-h-56 overflow-auto text-xs text-zinc-700">
                {liveLogs.length === 0 ? (
                  <div className="text-zinc-500">Waiting for log events…</div>
                ) : (
                  <ul className="grid gap-1">
                    {liveLogs.map((l, idx) => (
                      <li key={idx} className="rounded-lg bg-white border px-2 py-1">
                        <div className="text-zinc-500">{l.ts ? new Date(l.ts).toLocaleTimeString() : ""}</div>
                        <div className="font-medium">{l.message}</div>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </div>
          </div>
        )}
      </section>

      <section className="rounded-2xl bg-white shadow-sm border overflow-hidden">
        <div className="px-5 py-4 border-b">
          <div className="text-base font-semibold">Timeline events (durable)</div>
          <div className="text-xs text-zinc-500">Stored in Postgres for audit/debugging. Live logs above are streamed via WebSockets.</div>
        </div>
        <div className="p-5">
          {events.length === 0 ? (
            <div className="text-sm text-zinc-500">No events yet.</div>
          ) : (
            <ol className="grid gap-3">
              {timeline.map((e) => (
                <li key={e.id} className="rounded-2xl border p-4">
                  <div className="flex items-center justify-between">
                    <div className="text-sm font-semibold">{e.eventType}</div>
                    <div className="text-xs text-zinc-500">{new Date(e.createdAt).toLocaleString()}</div>
                  </div>
                  <div className="mt-1 text-sm text-zinc-700">{e.message}</div>
                </li>
              ))}
            </ol>
          )}
        </div>
      </section>
    </div>
  );
}
