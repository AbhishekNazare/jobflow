package com.jobflow.dto;

import com.jobflow.model.Job;
import com.jobflow.model.JobStatus;

import java.time.Instant;

public class JobResponse {
  public String id;
  public String type;
  public JobStatus status;
  public int progress;
  public int retryCount;
  public boolean simulateFailure;
  public Instant createdAt;
  public Instant updatedAt;

  public static JobResponse from(Job j) {
    JobResponse r = new JobResponse();
    r.id = j.getId();
    r.type = j.getType();
    r.status = j.getStatus();
    r.progress = j.getProgress();
    r.retryCount = j.getRetryCount();
    r.simulateFailure = j.isSimulateFailure();
    r.createdAt = j.getCreatedAt();
    r.updatedAt = j.getUpdatedAt();
    return r;
  }
}
