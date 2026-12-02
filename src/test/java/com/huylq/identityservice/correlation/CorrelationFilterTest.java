package com.huylq.identityservice.correlation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.ServletException;
import java.io.IOException;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class CorrelationFilterTest {

  private final CorrelationFilter filter = new CorrelationFilter();

  @AfterEach
  void clearDiagnosticContext() {
    MDC.clear();
  }

  @Test
  void generatesAnIdWhenTheHeaderIsMissing() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, (servletRequest, servletResponse) -> {
      String current = CorrelationContext.current();
      assertThat(current).isNotNull();
      assertThat(UUID.fromString(current)).isNotNull();
      assertThat(MDC.get(CorrelationContext.MDC_KEY)).isEqualTo(current);
      assertThat(response.getHeader(CorrelationContext.HEADER)).isEqualTo(current);
    });

    assertThat(MDC.get(CorrelationContext.MDC_KEY)).isNull();
    assertThat(CorrelationContext.current()).isNull();
  }

  @Test
  void keepsAValidHeaderAfterTrimming() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(CorrelationContext.HEADER, "  req-42  ");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, (servletRequest, servletResponse) -> {
      assertThat(CorrelationContext.current()).isEqualTo("req-42");
      assertThat(MDC.get(CorrelationContext.MDC_KEY)).isEqualTo("req-42");
    });

    assertThat(response.getHeader(CorrelationContext.HEADER)).isEqualTo("req-42");
    assertThat(MDC.get(CorrelationContext.MDC_KEY)).isNull();
  }

  @Test
  void acceptsAHeaderAtTheMaximumLength() throws Exception {
    String header = "a".repeat(128);
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(CorrelationContext.HEADER, " " + header);
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, (servletRequest, servletResponse) ->
        assertThat(CorrelationContext.current()).isEqualTo(header));

    assertThat(response.getHeader(CorrelationContext.HEADER)).isEqualTo(header);
  }

  @Test
  void replacesAHeaderThatIsTooLong() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(CorrelationContext.HEADER, "a".repeat(129));
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, (servletRequest, servletResponse) -> {
      String current = CorrelationContext.current();
      assertThat(current).hasSize(36);
      assertThat(UUID.fromString(current)).isNotNull();
    });
  }

  @Test
  void replacesABlankHeader() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(CorrelationContext.HEADER, "   ");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, (servletRequest, servletResponse) ->
        assertThat(UUID.fromString(CorrelationContext.current())).isNotNull());
  }

  @Test
  void replacesAHeaderThatContainsAControlCharacter() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(CorrelationContext.HEADER, "ab\tc");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, (servletRequest, servletResponse) -> {
      assertThat(CorrelationContext.current()).doesNotContain("\t");
      assertThat(UUID.fromString(CorrelationContext.current())).isNotNull();
    });
  }

  @Test
  void removesTheDiagnosticContextWhenTheChainThrows() {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(CorrelationContext.HEADER, "req-42");
    MockHttpServletResponse response = new MockHttpServletResponse();

    assertThatThrownBy(() -> filter.doFilter(request, response, (servletRequest, servletResponse) -> {
      throw new ServletException("downstream");
    }))
        .isInstanceOf(ServletException.class)
        .hasMessage("downstream");

    assertThat(response.getHeader(CorrelationContext.HEADER)).isEqualTo("req-42");
    assertThat(MDC.get(CorrelationContext.MDC_KEY)).isNull();
  }

  @Test
  void propagatesIoFailuresFromTheChain() {
    MockHttpServletRequest request = new MockHttpServletRequest();
    MockHttpServletResponse response = new MockHttpServletResponse();

    assertThatThrownBy(() -> filter.doFilter(request, response, (servletRequest, servletResponse) -> {
      throw new IOException("broken pipe");
    }))
        .isInstanceOf(IOException.class)
        .hasMessage("broken pipe");

    assertThat(MDC.get(CorrelationContext.MDC_KEY)).isNull();
  }

  @Test
  void propagatesRuntimeFailuresFromTheChain() {
    MockHttpServletRequest request = new MockHttpServletRequest();
    MockHttpServletResponse response = new MockHttpServletResponse();

    assertThatThrownBy(() -> filter.doFilter(request, response, (servletRequest, servletResponse) -> {
      throw new IllegalStateException("boom");
    }))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("boom");

    assertThat(MDC.get(CorrelationContext.MDC_KEY)).isNull();
  }
}
