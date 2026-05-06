package com.jobflow.service;

import com.jobflow.dto.CreateJobRequest;
import com.jobflow.model.Job;
import com.jobflow.model.JobEvent;
import com.jobflow.model.JobStatus;
import com.jobflow.repo.JobEventRepository;
import com.jobflow.repo.JobRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class JobService {

  private final JobRepository jobs;
  private final JobEventRepository events;
  private final QueuePublisher queue;
  private final StringRedisTemplate redis;

  public JobService(JobRepository jobs, JobEventRepository events, QueuePublisher queue, StringRedisTemplate redis) {
    this.jobs = jobs;
    this.events = events;
    this.queue = queue;
    this.redis = redis;
  }

  @Transactional
  public Job createJob(CreateJobRequest req) {
    String key = (req.getIdempotencyKey() == null || req.getIdempotencyKey().isBlank())
        ? UUID.randomUUID().toString()
        : req.getIdempotencyKey();

    Optional<Job> existing = jobs.findByIdempotencyKey(key);
    if (existing.isPresent()) return existing.get();

    Job job = new Job(req.getType(), req.isSimulateFailure(), key);
    job.setStatus(JobStatus.QUEUED);
    job.setProgress(0);

    Job saved = jobs.save(job);
    events.save(new JobEvent(saved.getId(), "QUEUED", "Job created and queued"));

    // initialize redis status/progress
    redis.opsForValue().set(RedisKeys.statusKey(saved.getId()), saved.getStatus().name());
    redis.opsForValue().set(RedisKeys.progressKey(saved.getId()), String.valueOf(saved.getProgress()));

    queue.enqueueJob(saved.getId());
    return saved;
  }

  public List<Job> listJobs() {
    return jobs.findAll().stream()
        .sorted((a,b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
        .toList();
  }

  public Job getJobOrThrow(String id) {
    return jobs.findById(id).orElseThrow(() -> new IllegalArgumentException("Job not found: " + id));
  }

  public List<JobEvent> getEvents(String jobId) {
    return events.findByJobIdOrderByCreatedAtAsc(jobId);
  }

  @Transactional
  public Job retryJob(String id) {
    Job job = getJobOrThrow(id);
    if (job.getStatus() != JobStatus.FAILED) {
      throw new IllegalStateException("Only FAILED jobs can be retried");
    }
    job.setRetryCount(job.getRetryCount() + 1);
    job.setStatus(JobStatus.QUEUED);
    job.setProgress(0);
    Job saved = jobs.save(job);
    events.save(new JobEvent(saved.getId(), "RETRY", "Job re-queued (retry #" + saved.getRetryCount() + ")"));

    redis.opsForValue().set(RedisKeys.statusKey(saved.getId()), saved.getStatus().name());
    redis.opsForValue().set(RedisKeys.progressKey(saved.getId()), "0");
    redis.delete(RedisKeys.cancelKey(saved.getId()));

    queue.enqueueJob(saved.getId());
    return saved;
  }

  public void cancelJob(String id) {
    Job job = getJobOrThrow(id);
    // Cancellation is cooperative; worker checks a redis flag
    redis.opsForValue().set(RedisKeys.cancelKey(id), "true");
    events.save(new JobEvent(id, "CANCEL_REQUESTED", "Cancellation requested"));
  }
}
