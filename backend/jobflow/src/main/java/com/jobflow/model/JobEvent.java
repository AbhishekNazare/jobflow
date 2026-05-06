package com.jobflow.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "job_events")
public class JobEvent {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String jobId;

  @Column(nullable = false)
  private String eventType;

  @Column(nullable = false, length = 2000)
  private String message;

  @Column(nullable = false)
  private Instant createdAt = Instant.now();

  public JobEvent() {}

  public JobEvent(String jobId, String eventType, String message) {
    this.jobId = jobId;
    this.eventType = eventType;
    this.message = message;
  }

  public Long getId() { return id; }
  public String getJobId() { return jobId; }
  public String getEventType() { return eventType; }
  public String getMessage() { return message; }
  public Instant getCreatedAt() { return createdAt; }
}
