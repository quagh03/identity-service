package com.huylq.identityservice.correlation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CorrelationContextTest {

  @Test
  void currentIsNullWhenNoScopeIsBound() {
    assertThat(CorrelationContext.current()).isNull();
  }

  @Test
  void currentReturnsTheBoundId() throws Exception {
    String current = ScopedValue.where(CorrelationContext.ID, "req-7").call(CorrelationContext::current);

    assertThat(current).isEqualTo("req-7");
    assertThat(CorrelationContext.current()).isNull();
  }
}
