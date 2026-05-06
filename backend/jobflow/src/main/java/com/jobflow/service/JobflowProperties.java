package com.jobflow.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "jobflow")
public class JobflowProperties {
  private String streamKey;
  private String eventsChannel;
  private String consumerGroup;

  public String getStreamKey() { return streamKey; }
  public void setStreamKey(String streamKey) { this.streamKey = streamKey; }

  public String getEventsChannel() { return eventsChannel; }
  public void setEventsChannel(String eventsChannel) { this.eventsChannel = eventsChannel; }

  public String getConsumerGroup() { return consumerGroup; }
  public void setConsumerGroup(String consumerGroup) { this.consumerGroup = consumerGroup; }
}
