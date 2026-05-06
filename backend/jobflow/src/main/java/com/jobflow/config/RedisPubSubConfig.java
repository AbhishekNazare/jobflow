package com.jobflow.config;

import com.jobflow.service.JobflowProperties;
import com.jobflow.ws.RedisEventSubscriber;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

@Configuration
@Profile("api")
public class RedisPubSubConfig {

  @Bean
  public ChannelTopic jobflowTopic(JobflowProperties props) {
    return new ChannelTopic(props.getEventsChannel());
  }

  @Bean
  public RedisMessageListenerContainer redisMessageListenerContainer(
      RedisConnectionFactory connectionFactory,
      RedisEventSubscriber subscriber,
      ChannelTopic topic
  ) {
    RedisMessageListenerContainer container = new RedisMessageListenerContainer();
    container.setConnectionFactory(connectionFactory);
    container.addMessageListener(subscriber, topic);
    return container;
  }
}
