package com.jobflow.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "jobs")
public class Job {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private String id;

  @Column(nullable = false)
  private String type;

  @Column(nullable = false)
  @Enumerated(EnumType.STRING)
  private JobStatus status = JobStatus.QUEUED;

  @Column(nullable = false)
  private int progress = 0;

  @Column(nullable = false)
  private int retryCount = 0;

  @Column(nullable = false)
  private boolean simulateFailure = false;

  @Column(nullable = false)
  private Instant createdAt = Instant.now();

  @Column(nullable = false)
  private Instant updatedAt = Instant.now();

  @Column(nullable = false, unique = true)
  private String idempotencyKey;

  public Job() {}

  public Job(String type, boolean simulateFailure, String idempotencyKey) {
    this.type = type;
    this.simulateFailure = simulateFailure;
    this.idempotencyKey = idempotencyKey;
  }

  @PreUpdate
  public void preUpdate() {
    this.updatedAt = Instant.now();
  }

  // Getters/setters
  public String getId() { return id; }
  public String getType() { return type; }
  public void setType(String type) { this.type = type; }

  public JobStatus getStatus() { return status; }
  public void setStatus(JobStatus status) { this.status = status; }

  public int getProgress() { return progress; }
  public void setProgress(int progress) { this.progress = progress; }

  public int getRetryCount() { return retryCount; }
  public void setRetryCount(int retryCount) { this.retryCount = retryCount; }

  public boolean isSimulateFailure() { return simulateFailure; }
  public void setSimulateFailure(boolean simulateFailure) { this.simulateFailure = simulateFailure; }

  public Instant getCreatedAt() { return createdAt; }
  public Instant getUpdatedAt() { return updatedAt; }

  public String getIdempotencyKey() { return idempotencyKey; }
  public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
}
