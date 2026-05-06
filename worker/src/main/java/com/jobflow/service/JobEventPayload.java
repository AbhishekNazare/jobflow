package com.jobflow.service;

import java.time.Instant;

public class JobEventPayload {
  public String type;     // e.g., STATUS/LOG
  public String jobId;
  public String status;   // QUEUED/RUNNING/...
  public int progress;    // 0..100
  public String message;
  public Instant ts;

  public static JobEventPayload of(String type, String jobId, String status, int progress, String message) {
    JobEventPayload p = new JobEventPayload();
    p.type = type;
    p.jobId = jobId;
    p.status = status;
    p.progress = progress;
    p.message = message;
    p.ts = Instant.now();
    return p;
  }
}
