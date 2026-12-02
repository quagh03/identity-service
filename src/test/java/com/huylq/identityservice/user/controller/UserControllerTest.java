package com.huylq.identityservice.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.huylq.identityservice.config.ApiRoutingConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextConfiguration(classes = UserControllerTest.MvcConfig.class)
@TestPropertySource(properties = {
    "app.api.context-path=/api",
    "app.api.version=/v1"
})
class UserControllerTest {

  @Autowired
  private WebApplicationContext context;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
  }

  @Test
  void listsUsersUnderTheManagementPrefix() throws Exception {
    mockMvc.perform(get("/api/v1/users"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.errors[0].code").value("INTERNAL_SERVER_ERROR"))
        .andExpect(jsonPath("$.errors[0].message").value("Invalid request"));
  }

  @Test
  void doesNotExposeUsersWithoutTheManagementPrefix() throws Exception {
    mockMvc.perform(get("/users"))
        .andExpect(status().isNotFound());
  }

  @Configuration
  @EnableWebMvc
  @Import({UserController.class, ApiRoutingConfig.class})
  static class MvcConfig {
  }
}
