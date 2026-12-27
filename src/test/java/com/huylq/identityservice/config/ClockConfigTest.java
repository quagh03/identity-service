package com.huylq.identityservice.config;

import com.huylq.identityservice.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ClockConfigTest {

  @Autowired
  private Clock clock;

  @Test
  void shouldRegisterClockBean() {
    assertThat(clock).isNotNull();
    assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);
  }

  @Test
  void shouldFreezeTimeUsingFixedClock() {
    Instant frozen = Instant.parse("2026-01-01T00:00:00Z");

    Clock fixedClock = Clock.fixed(frozen, ZoneOffset.UTC);

    assertThat(Instant.now(fixedClock)).isEqualTo(frozen);
    assertThat(Instant.now(fixedClock)).isEqualTo(frozen);
  }
}