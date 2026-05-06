package com.jobflow.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "jobflow")
public class JobflowProperties {
  private String streamKey;
  private String eventsChannel;
  private String consumerGroup;
  private int concurrency = 8;

  public String getStreamKey() { return streamKey; }
  public void setStreamKey(String streamKey) { this.streamKey = streamKey; }

  public String getEventsChannel() { return eventsChannel; }
  public void setEventsChannel(String eventsChannel) { this.eventsChannel = eventsChannel; }

  public String getConsumerGroup() { return consumerGroup; }
  public void setConsumerGroup(String consumerGroup) { this.consumerGroup = consumerGroup; }

  public int getConcurrency() { return concurrency; }
  public void setConcurrency(int concurrency) { this.concurrency = concurrency; }
}
