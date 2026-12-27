package com.huylq.identityservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.time.Clock;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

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
  void flywayShouldSeedFourUsers() throws Exception {
    try (Connection connection = dataSource.getConnection();
         Statement statement = connection.createStatement();
         var resultSet = statement.executeQuery(
             "SELECT COUNT(*) FROM users"
         );
    ) {

      assertThat(resultSet.next()).isTrue();
      assertThat(resultSet.getInt(1)).isGreaterThanOrEqualTo(4);
    }
  }

  @Test
  void redisShouldResponseToPing() {
    assert stringRedisTemplate.getConnectionFactory() != null;
    String pong = stringRedisTemplate.getConnectionFactory()
        .getConnection()
        .ping();

    assertThat(pong).isEqualTo("PONG");
  }

}
