package com.jobflow.service;

import com.jobflow.model.Job;
import com.jobflow.model.JobEvent;
import com.jobflow.model.JobStatus;
import com.jobflow.repo.JobEventRepository;
import com.jobflow.repo.JobRepository;
import org.springframework.data.redis.connection.stream.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

@Component
public class WorkerEngine {

  private final StringRedisTemplate redis;
  private final JobflowProperties props;
  private final JobRepository jobs;
  private final JobEventRepository events;
  private final RedisEventPublisher publisher;

  private Executor executor;

  public WorkerEngine(StringRedisTemplate redis, JobflowProperties props, JobRepository jobs, JobEventRepository events, RedisEventPublisher publisher) {
    this.redis = redis;
    this.props = props;
    this.jobs = jobs;
    this.events = events;
    this.publisher = publisher;
  }

  @PostConstruct
  public void start() {
    // Ensure consumer group exists
    try {
      redis.opsForStream().createGroup(props.getStreamKey(), ReadOffset.latest(), props.getConsumerGroup());
    } catch (Exception ignored) {
      // group exists
    }

    ThreadPoolTaskExecutor t = new ThreadPoolTaskExecutor();
    t.setCorePoolSize(props.getConcurrency());
    t.setMaxPoolSize(props.getConcurrency());
    t.setQueueCapacity(props.getConcurrency() * 10);
    t.setThreadNamePrefix("jobflow-worker-");
    t.initialize();
    this.executor = t;

    // Start a simple polling loop (kept intentionally simple)
    Thread loop = new Thread(this::pollForever, "jobflow-poller");
    loop.setDaemon(true);
    loop.start();
  }

  private void pollForever() {
    String consumerName = "c-" + java.util.UUID.randomUUID().toString().substring(0, 8);

    while (true) {
      try {
        List<MapRecord<String, Object, Object>> records = redis.opsForStream().read(
            Consumer.from(props.getConsumerGroup(), consumerName),
            StreamReadOptions.empty().count(10).block(Duration.ofSeconds(2)),
            StreamOffset.create(props.getStreamKey(), ReadOffset.lastConsumed())
        );

        if (records == null || records.isEmpty()) continue;

        for (MapRecord<String, Object, Object> r : records) {
          String jobId = String.valueOf(r.getValue().get("jobId"));
          // Ack quickly after handing off (at-least-once semantics; idempotency handled in DB)
          redis.opsForStream().acknowledge(props.getStreamKey(), props.getConsumerGroup(), r.getId());
          executor.execute(() -> processJob(jobId));
        }
      } catch (Exception e) {
        try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
      }
    }
  }

  private void processJob(String jobId) {
    Job job = jobs.findById(jobId).orElse(null);
    if (job == null) return;

    // Idempotency guard: if already RUNNING/COMPLETED/CANCELED, skip.
    if (job.getStatus() == JobStatus.RUNNING || job.getStatus() == JobStatus.COMPLETED || job.getStatus() == JobStatus.CANCELED) {
      publisher.publish(JobEventPayload.of("LOG", jobId, job.getStatus().name(), job.getProgress(), "Duplicate delivery ignored (idempotent)"));
      return;
    }

    // Mark RUNNING
    job.setStatus(JobStatus.RUNNING);
    job.setProgress(0);
    jobs.save(job);
    events.save(new JobEvent(jobId, "RUNNING", "Worker started job"));
    setProgress(jobId, JobStatus.RUNNING, 0, "Started");

    // Pipeline steps
    try {
      step(jobId, 20, "Load data");
      step(jobId, 60, "Compute metrics (parallelizable in real systems)");
      if (job.isSimulateFailure()) {
        throw new RuntimeException("Simulated failure for demo");
      }
      step(jobId, 90, "Format output");
      step(jobId, 100, "Finalize");

      // Completed
      job.setStatus(JobStatus.COMPLETED);
      job.setProgress(100);
      jobs.save(job);
      events.save(new JobEvent(jobId, "COMPLETED", "Job completed successfully"));
      setProgress(jobId, JobStatus.COMPLETED, 100, "Completed");

    } catch (CanceledException ce) {
      job.setStatus(JobStatus.CANCELED);
      jobs.save(job);
      events.save(new JobEvent(jobId, "CANCELED", "Job canceled by user"));
      setProgress(jobId, JobStatus.CANCELED, job.getProgress(), "Canceled");

    } catch (Exception e) {
      job.setStatus(JobStatus.FAILED);
      jobs.save(job);
      events.save(new JobEvent(jobId, "FAILED", e.getMessage()));
      setProgress(jobId, JobStatus.FAILED, job.getProgress(), "Failed: " + e.getMessage());
    }
  }

  private void step(String jobId, int targetProgress, String msg) throws Exception {
    // Cooperative cancellation check
    String cancel = redis.opsForValue().get(RedisKeys.cancelKey(jobId));
    if ("true".equalsIgnoreCase(cancel)) throw new CanceledException();

    // Simulate work
    publisher.publish(JobEventPayload.of("LOG", jobId, null, -1, msg));
    Thread.sleep(700);

    // Update progress
    String currentStr = redis.opsForValue().get(RedisKeys.progressKey(jobId));
    int current = currentStr == null ? 0 : Integer.parseInt(currentStr);
    int next = Math.max(current, targetProgress);

    // Update DB job progress too (so list view stays accurate)
    Job j = jobs.findById(jobId).orElse(null);
    if (j != null) {
      j.setProgress(next);
      jobs.save(j);
    }
    setProgress(jobId, JobStatus.RUNNING, next, msg);
  }

  private void setProgress(String jobId, JobStatus status, int progress, String message) {
    if (progress >= 0) redis.opsForValue().set(RedisKeys.progressKey(jobId), String.valueOf(progress));
    if (status != null) redis.opsForValue().set(RedisKeys.statusKey(jobId), status.name());
    publisher.publish(JobEventPayload.of("STATUS", jobId, status == null ? null : status.name(), progress, message));
  }

  private static class CanceledException extends Exception {}
}
