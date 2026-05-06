package com.jobflow.service;

import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class QueuePublisher {
  private final StringRedisTemplate redis;
  private final JobflowProperties props;

  public QueuePublisher(StringRedisTemplate redis, JobflowProperties props) {
    this.redis = redis;
    this.props = props;
  }

  public RecordId enqueueJob(String jobId) {
    MapRecord<String, String, String> record = MapRecord.create(props.getStreamKey(), Map.of("jobId", jobId));
    return redis.opsForStream().add(record);
  }
}
