package com.huylq.identityservice.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

import com.huylq.identityservice.TestcontainersConfiguration;

@SpringBootTest
@Import({TestcontainersConfiguration.class, ClockFreezeTest.FixedClockConfiguration.class})
class ClockFreezeTest {

  private static final Instant FROZEN = Instant.parse("2026-01-01T00:00:00Z");

  @Autowired
  private Clock clock;

  @Test
  void freezesInstantNowOnTheInjectedClock() {
    assertThat(Instant.now(clock)).isEqualTo(FROZEN);
    assertThat(Instant.now(clock)).isEqualTo(FROZEN);
    assertThat(clock.instant()).isEqualTo(FROZEN);
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class FixedClockConfiguration {

    @Bean
    @Primary
    Clock fixedClock() {
      return Clock.fixed(FROZEN, ZoneOffset.UTC);
    }
  }
}
