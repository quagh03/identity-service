package com.huylq.identityservice;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class IdentityServiceApplicationTests {

  @Autowired
  private Clock clock;

  @Autowired
  private DataSource dataSource;

  @Autowired
  private StringRedisTemplate stringRedisTemplate;

  @Test
  void contextLoads() {
    assertThat(clock).isNotNull();
    assertThat(dataSource).isNotNull();
    assertThat(stringRedisTemplate).isNotNull();
  }

  @Test
  void redisRespondsToPing() {
    RedisConnectionFactory connectionFactory = stringRedisTemplate.getConnectionFactory();
    assertThat(connectionFactory).isNotNull();

    try (RedisConnection connection = connectionFactory.getConnection()) {
      assertThat(connection.ping()).isEqualTo("PONG");
    }
  }

}
