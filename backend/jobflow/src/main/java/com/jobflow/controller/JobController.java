package com.jobflow.controller;

import com.jobflow.dto.CreateJobRequest;
import com.jobflow.dto.JobDetailResponse;
import com.jobflow.dto.JobResponse;
import com.jobflow.model.Job;
import com.jobflow.service.JobService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

  private final JobService jobService;

  public JobController(JobService jobService) {
    this.jobService = jobService;
  }

  @PostMapping
  public JobResponse create(@Valid @RequestBody CreateJobRequest req) {
    Job job = jobService.createJob(req);
    return JobResponse.from(job);
  }

  @GetMapping
  public List<JobResponse> list() {
    return jobService.listJobs().stream().map(JobResponse::from).toList();
  }

  @GetMapping("/{id}")
  public JobDetailResponse get(@PathVariable String id) {
    Job job = jobService.getJobOrThrow(id);
    return new JobDetailResponse(JobResponse.from(job), jobService.getEvents(id));
  }

  @PostMapping("/{id}/retry")
  public JobResponse retry(@PathVariable String id) {
    return JobResponse.from(jobService.retryJob(id));
  }

  @PostMapping("/{id}/cancel")
  public void cancel(@PathVariable String id) {
    jobService.cancelJob(id);
  }
}
