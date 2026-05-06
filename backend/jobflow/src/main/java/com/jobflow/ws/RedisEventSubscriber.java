package com.jobflow.ws;

import com.jobflow.service.JobflowProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

@Component
@Profile("api")
public class RedisEventSubscriber implements MessageListener {

  private final JobflowWebSocketHandler ws;
  private final JobflowProperties props;

  public RedisEventSubscriber(JobflowWebSocketHandler ws, JobflowProperties props) {
    this.ws = ws;
    this.props = props;
  }

  @Override
  public void onMessage(Message message, byte[] pattern) {
    // Redis pubsub payload is JSON string
    String payload = new String(message.getBody());
    ws.broadcast(payload);
  }
}
