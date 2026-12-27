package com.huylq.identityservice.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.huylq.identityservice.TestcontainersConfiguration;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ClockConfigTest {

  @Autowired
  private Clock clock;

  @Test
  void registersUtcClock() {
    assertThat(clock).isNotNull();
    assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);
  }
}
