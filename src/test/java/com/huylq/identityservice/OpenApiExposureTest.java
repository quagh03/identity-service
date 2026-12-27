package com.huylq.identityservice;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OpenApiExposureTest {

  @Autowired
  private MockMvc mockMvc;

  @Test
  void healthIsUp() throws Exception {
    mockMvc.perform(get("/actuator/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));
  }

  @Test
  void apiDocsAreNotExposed() throws Exception {
    mockMvc.perform(get("/v3/api-docs").with(user("reviewer")))
        .andExpect(status().isNotFound());
  }

  @Test
  void swaggerUiIsNotExposed() throws Exception {
    mockMvc.perform(get("/swagger-ui/index.html").with(user("reviewer")))
        .andExpect(status().isNotFound());
  }
}
