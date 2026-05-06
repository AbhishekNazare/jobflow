package com.jobflow.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RedisEventPublisher {

  private final StringRedisTemplate redis;
  private final JobflowProperties props;
  private final ObjectMapper om;

  public RedisEventPublisher(StringRedisTemplate redis, JobflowProperties props, ObjectMapper om) {
    this.redis = redis;
    this.props = props;
    this.om = om;
  }

  public void publish(JobEventPayload payload) {
    try {
      String json = om.writeValueAsString(payload);
      redis.convertAndSend(props.getEventsChannel(), json);
    } catch (Exception e) {
      e.printStackTrace(); // keep for now while validating
    }
  }
}
