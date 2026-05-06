package com.jobflow.dto;

import com.jobflow.model.JobEvent;

import java.util.List;

public class JobDetailResponse {
  public JobResponse job;
  public List<JobEvent> events;

  public JobDetailResponse(JobResponse job, List<JobEvent> events) {
    this.job = job;
    this.events = events;
  }
}
